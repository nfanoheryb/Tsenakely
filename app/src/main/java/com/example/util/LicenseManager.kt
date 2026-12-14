package com.example.util

import java.security.MessageDigest
import java.util.Locale

enum class LicensePlan(
  val code: String,
  val labelMg: String,
  val durationDays: Int?, // null = lifetime
) {
  TRIAL("TRIAL", "Andrana 7 andro", 7),
  ONE_MONTH("1V", "1 Volana", 30),
  THREE_MONTHS("3V", "3 Volana", 90),
  ONE_YEAR("1T", "1 Taona", 365),
  LIFETIME("MK", "Mandrakizay", null),
  ;

  companion object {
    fun fromTierCode(code: String): LicensePlan? =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) && it != TRIAL }
  }
}

data class ParsedLicenseKey(
  val normalizedKey: String,
  val plan: LicensePlan,
  val maxUses: Int,
)

sealed interface LicenseActivationResult {
  data class Success(val parsed: ParsedLicenseKey, val expiresAtMillis: Long?) :
    LicenseActivationResult

  data object AlreadyUsed : LicenseActivationResult

  data object InvalidKey : LicenseActivationResult
}

/**
 * Offline license & 7-day trial manager for Tsenakely.
 *
 * Key format: TSN-<TIER><USES>-<NONCE4>-<SIG6>
 * Example:    TSN-1V3-A9K2-7F4B1C
 * - TIER: 1V (1 Volana), 3V (3 Volana), 1T (1 Taona), MK (Mandrakizay)
 * - USES: 1 (indray ampiasaina) or 3 (hatramin'ny 3 fitaovana/ampiasaina)
 * - NONCE4: 4 uppercase alphanumeric chars
 * - SIG6: first 6 hex chars of SHA-256("TSN-KEY-V2:<TIER><USES>:<NONCE4>:TSENAKELY2026")
 */
object LicenseManager {
  const val TRIAL_DURATION_MILLIS: Long = 7L * 24L * 60L * 60L * 1000L
  private const val MILLIS_PER_DAY: Long = 24L * 60L * 60L * 1000L
  private const val SECRET_SALT = "TSENAKELY2026"

  fun computeSignature(tierAndUses: String, nonce: String): String {
    val payload = "TSN-KEY-V2:${tierAndUses.uppercase(Locale.US)}:${nonce.uppercase(Locale.US)}:$SECRET_SALT"
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02X".format(it) }.take(6)
  }

  fun generateKey(plan: LicensePlan, maxUses: Int, nonce: String): String {
    require(plan != LicensePlan.TRIAL)
    val uses = if (maxUses >= 3) 3 else 1
    val cleanNonce = nonce.trim().uppercase(Locale.US)
    require(cleanNonce.length == 4 && cleanNonce.all { it.isLetterOrDigit() }) {
      "Nonce must be 4 alphanumeric characters"
    }
    val tierAndUses = "${plan.code}$uses"
    val sig = computeSignature(tierAndUses, cleanNonce)
    return "TSN-$tierAndUses-$cleanNonce-$sig"
  }

  fun parseAndVerify(rawKey: String): ParsedLicenseKey? {
    val clean = rawKey.trim().uppercase(Locale.US)
    val parts = clean.split("-")
    if (parts.size != 4 || parts[0] != "TSN") return null

    val tierAndUses = parts[1]
    if (tierAndUses.length != 3) return null
    val tierCode = tierAndUses.substring(0, 2)
    val usesChar = tierAndUses[2]
    val maxUses =
      when (usesChar) {
        '1' -> 1
        '3' -> 3
        else -> return null
      }
    val plan = LicensePlan.fromTierCode(tierCode) ?: return null

    val nonce = parts[2]
    if (nonce.length != 4 || !nonce.all { it.isLetterOrDigit() }) return null

    val sig = parts[3]
    val expectedSig = computeSignature(tierAndUses, nonce)
    if (sig != expectedSig) return null

    return ParsedLicenseKey(
      normalizedKey = clean,
      plan = plan,
      maxUses = maxUses,
    )
  }

  fun computeExpiryMillis(plan: LicensePlan, activatedAtMillis: Long): Long? {
    val days = plan.durationDays ?: return null
    return activatedAtMillis + (days.toLong() * MILLIS_PER_DAY)
  }

  fun remainingDays(expiresAtMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Int {
    if (expiresAtMillis == null) return Int.MAX_VALUE
    val diff = (expiresAtMillis - nowMillis).coerceAtLeast(0L)
    return ((diff + MILLIS_PER_DAY - 1L) / MILLIS_PER_DAY).toInt()
  }
}
