package com.example.data.licensing

import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Locale

enum class LicensePlan(
    val code: Int,
    val label: String,
    val durationDays: Int?
) {
    TRIAL(code = 0x00, label = "Andrana 7 andro", durationDays = 7),
    ONE_MONTH(code = 0x01, label = "1 Volana", durationDays = 30),
    THREE_MONTHS(code = 0x03, label = "3 Volana", durationDays = 90),
    SIX_MONTHS(code = 0x06, label = "6 Volana", durationDays = 180),
    ONE_YEAR(code = 0x0C, label = "1 Taona", durationDays = 365),
    PERMANENT(code = 0xFF, label = "Maharitra", durationDays = null);

    companion object {
        fun fromCode(code: Int): LicensePlan? = when (code) {
            0x01 -> ONE_MONTH
            0x03 -> THREE_MONTHS
            0x06 -> SIX_MONTHS
            0x0C -> ONE_YEAR
            0xFF -> PERMANENT
            else -> null
        }
    }
}

data class ParsedActivationToken(
    val version: Int,
    val plan: LicensePlan,
    val maxUses: Int,
    val nonceHex: String
)

sealed class TokenVerificationResult {
    data class Valid(val token: ParsedActivationToken) : TokenVerificationResult()
    data class Invalid(val message: String) : TokenVerificationResult()
}

object LicenseCrypto {
    const val TOKEN_PREFIX = "TSK1-"
    const val PAYLOAD_SIZE = 11
    const val RAW_SIG_SIZE = 64
    const val TOTAL_TOKEN_BYTES = PAYLOAD_SIZE + RAW_SIG_SIZE

    // ECDSA P-256 (secp256r1) X.509 SPKI public key only (safe to ship in APK; cannot sign codes).
    const val DEFAULT_PUBLIC_KEY_SPKI_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEYSbxyPgM6+aQyDOSWAWmqk+uRpBexkO1o0TBAZOIS9+BdSroeahPLD/2qNeCYc3HEjWDLbP77D6iMjafKPNsLw=="

    fun normalizeDeviceId(deviceId: String): String =
        deviceId.trim().uppercase(Locale.US)

    fun deviceHash4(deviceId: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalizeDeviceId(deviceId).toByteArray(Charsets.UTF_8))
        return digest.copyOfRange(0, 4)
    }

    fun verifyToken(
        rawInput: String,
        deviceId: String,
        publicKeySpkiB64: String = DEFAULT_PUBLIC_KEY_SPKI_B64
    ): TokenVerificationResult {
        val cleaned = rawInput.filterNot { it.isWhitespace() }
        if (!cleaned.startsWith(TOKEN_PREFIX, ignoreCase = true)) {
            return TokenVerificationResult.Invalid("Kaody tsy manan-kery (tokony hanomboka amin'ny $TOKEN_PREFIX).")
        }

        val encodedPart = cleaned.substring(TOKEN_PREFIX.length)
        val tokenBytes = decodeBase64Url(encodedPart)
            ?: return TokenVerificationResult.Invalid("Diso ny endriky ny kaody. Hamarino ary avereno.")

        if (tokenBytes.size != TOTAL_TOKEN_BYTES) {
            return TokenVerificationResult.Invalid("Tsy feno na diso ny kaody fidirana.")
        }

        val payload = tokenBytes.copyOfRange(0, PAYLOAD_SIZE)
        val rawSig = tokenBytes.copyOfRange(PAYLOAD_SIZE, TOTAL_TOKEN_BYTES)

        val version = payload[0].toInt() and 0xFF
        if (version != 0x01) {
            return TokenVerificationResult.Invalid("Karazana kaody tsy tohanan'ity kinova ity.")
        }

        val expectedHash = deviceHash4(deviceId)
        val tokenHash = payload.copyOfRange(1, 5)
        if (!expectedHash.contentEquals(tokenHash)) {
            return TokenVerificationResult.Invalid(
                "Tsy natao ho an'ity telefaona ity io kaody io (ID tsy mitovy)."
            )
        }

        val plan = LicensePlan.fromCode(payload[5].toInt() and 0xFF)
            ?: return TokenVerificationResult.Invalid("Karazana lisansa tsy fantatra ao anaty kaody.")

        val maxUses = payload[6].toInt() and 0xFF
        if (maxUses <= 0) {
            return TokenVerificationResult.Invalid("Fetra fampiasana tsy manan-kery.")
        }

        val sigOk = verifyEcdsaP256(payload, rawSig, publicKeySpkiB64)
        if (!sigOk) {
            return TokenVerificationResult.Invalid("Kaody tsy manan-kery na nisy fanovana.")
        }

        val nonceHex = bytesToHex(payload.copyOfRange(7, 11))
        return TokenVerificationResult.Valid(
            ParsedActivationToken(
                version = version,
                plan = plan,
                maxUses = maxUses,
                nonceHex = nonceHex
            )
        )
    }

    fun verifyEcdsaP256(
        message: ByteArray,
        rawSignature64: ByteArray,
        publicKeySpkiB64: String
    ): Boolean {
        if (rawSignature64.size != RAW_SIG_SIZE) return false
        return try {
            val spkiBytes = decodeBase64Standard(publicKeySpkiB64) ?: return false
            val publicKey: PublicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(spkiBytes))
            val derSig = rawEcdsaToDer(rawSignature64)
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(message)
            verifier.verify(derSig)
        } catch (_: Exception) {
            false
        }
    }

    internal fun rawEcdsaToDer(raw64: ByteArray): ByteArray {
        require(raw64.size == RAW_SIG_SIZE)
        val rDer = encodeAsn1Integer(raw64.copyOfRange(0, 32))
        val sDer = encodeAsn1Integer(raw64.copyOfRange(32, 64))
        val totalLen = rDer.size + sDer.size
        val out = ByteArray(2 + totalLen)
        out[0] = 0x30
        out[1] = totalLen.toByte()
        System.arraycopy(rDer, 0, out, 2, rDer.size)
        System.arraycopy(sDer, 0, out, 2 + rDer.size, sDer.size)
        return out
    }

    internal fun derEcdsaToRaw64(der: ByteArray): ByteArray {
        var idx = 0
        require(der[idx++].toInt() == 0x30)
        val seqLen = der[idx++].toInt() and 0xFF
        require(idx + seqLen == der.size)

        fun readInt32(): ByteArray {
            require(der[idx++].toInt() == 0x02)
            val len = der[idx++].toInt() and 0xFF
            val raw = der.copyOfRange(idx, idx + len)
            idx += len
            val out = ByteArray(32)
            val stripped = raw.dropWhile { it == 0.toByte() }.toByteArray()
            require(stripped.size <= 32)
            System.arraycopy(stripped, 0, out, 32 - stripped.size, stripped.size)
            return out
        }

        val r = readInt32()
        val s = readInt32()
        return r + s
    }

    private fun encodeAsn1Integer(unsignedBigEndian: ByteArray): ByteArray {
        var firstNonZero = 0
        while (firstNonZero < unsignedBigEndian.size - 1 && unsignedBigEndian[firstNonZero] == 0.toByte()) {
            firstNonZero++
        }
        val trimmedLen = unsignedBigEndian.size - firstNonZero
        val needsSignPad = (unsignedBigEndian[firstNonZero].toInt() and 0x80) != 0
        val valueLen = trimmedLen + if (needsSignPad) 1 else 0
        val out = ByteArray(2 + valueLen)
        out[0] = 0x02
        out[1] = valueLen.toByte()
        var dest = 2
        if (needsSignPad) {
            out[dest++] = 0x00
        }
        System.arraycopy(unsignedBigEndian, firstNonZero, out, dest, trimmedLen)
        return out
    }

    internal fun encodeBase64Url(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            sb.append(alphabet[b0 ushr 2])
            sb.append(alphabet[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) {
                sb.append(alphabet[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (hasB2) {
                sb.append(alphabet[b2 and 0x3F])
            }
            i += 3
        }
        return sb.toString()
    }

    internal fun decodeBase64Url(input: String): ByteArray? =
        decodeBase64Internal(input.trimEnd('='), urlSafe = true)

    internal fun decodeBase64Standard(input: String): ByteArray? =
        decodeBase64Internal(input.filterNot { it.isWhitespace() }.trimEnd('='), urlSafe = false)

    private fun decodeBase64Internal(str: String, urlSafe: Boolean): ByteArray? {
        if (str.isEmpty() || str.length % 4 == 1) return null
        val out = ArrayList<Byte>((str.length * 3) / 4)
        var buffer = 0
        var bits = 0
        for (ch in str) {
            val val6 = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '-' -> if (urlSafe) 62 else return null
                '_' -> if (urlSafe) 63 else return null
                '+' -> if (!urlSafe) 62 else return null
                '/' -> if (!urlSafe) 63 else return null
                else -> return null
            }
            buffer = (buffer shl 6) or val6
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer ushr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    internal fun bytesToHex(bytes: ByteArray): String {
        val hexChars = "0123456789ABCDEF"
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(hexChars[v ushr 4])
            sb.append(hexChars[v and 0x0F])
        }
        return sb.toString()
    }
}
