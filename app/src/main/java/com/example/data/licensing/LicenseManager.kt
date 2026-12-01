package com.example.data.licensing

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

enum class LicenseStatus {
    TRIAL_ACTIVE,
    PAID_ACTIVE,
    PERMANENT_ACTIVE,
    EXPIRED,
    CLOCK_TAMPERED
}

data class LicenseUiState(
    val deviceId: String = "",
    val shopName: String = DEFAULT_SHOP_NAME,
    val status: LicenseStatus = LicenseStatus.TRIAL_ACTIVE,
    val planLabel: String = "Andrana 7 andro",
    val daysRemaining: Int = 7,
    val expiresAtMs: Long = 0L,
    val trialWasUsed: Boolean = true,
    val isUnlocked: Boolean = true,
    val usedCodesTotal: Int = 0
) {
    companion object {
        const val DEFAULT_SHOP_NAME = "Tsenakely"
    }
}

data class ActivationResult(
    val success: Boolean,
    val message: String
)

class LicenseManager private constructor(
    private val prefs: SharedPreferences,
    private val deviceIdBackupFile: File?,
    private val resolvedDeviceId: String,
    private val publicKeySpkiB64: String,
    private val timeProvider: () -> Long
) {
    constructor(
        context: Context,
        publicKeySpkiB64: String = LicenseCrypto.DEFAULT_PUBLIC_KEY_SPKI_B64,
        timeProvider: () -> Long = { System.currentTimeMillis() }
    ) : this(
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        deviceIdBackupFile = File(context.filesDir, DEVICE_BACKUP_FILENAME),
        resolvedDeviceId = resolveOrCreateDeviceId(
            context = context,
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
            backupFile = File(context.filesDir, DEVICE_BACKUP_FILENAME)
        ),
        publicKeySpkiB64 = publicKeySpkiB64,
        timeProvider = timeProvider
    )

    private val _state = MutableStateFlow(LicenseUiState())
    val state: StateFlow<LicenseUiState> = _state.asStateFlow()

    init {
        refreshStatus()
    }

    fun refreshStatus(nowMs: Long = timeProvider()) {
        var trialStart = prefs.getLong(KEY_TRIAL_STARTED_AT, 0L)
        if (trialStart <= 0L) {
            trialStart = nowMs
            prefs.edit().putLong(KEY_TRIAL_STARTED_AT, trialStart).apply()
        }

        var maxClockSeen = prefs.getLong(KEY_MAX_CLOCK_SEEN, 0L)
        val clockTampered = maxClockSeen > 0L && (nowMs + CLOCK_ROLLBACK_TOLERANCE_MS < maxClockSeen)
        if (!clockTampered && nowMs > maxClockSeen) {
            maxClockSeen = nowMs
            prefs.edit().putLong(KEY_MAX_CLOCK_SEEN, maxClockSeen).apply()
        }

        val isPermanent = prefs.getBoolean(KEY_IS_PERMANENT, false)
        val paidExpiresAt = prefs.getLong(KEY_PAID_EXPIRES_AT, 0L)
        val activePlanCode = prefs.getInt(KEY_ACTIVE_PLAN_CODE, LicensePlan.TRIAL.code)
        val shopName = prefs.getString(KEY_SHOP_NAME, LicenseUiState.DEFAULT_SHOP_NAME)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: LicenseUiState.DEFAULT_SHOP_NAME
        val usedCounts = loadUsedCodeCounts()
        val trialExpiresAt = trialStart + TRIAL_DAYS * DAY_MS

        val uiState = when {
            isPermanent -> LicenseUiState(
                deviceId = resolvedDeviceId,
                shopName = shopName,
                status = LicenseStatus.PERMANENT_ACTIVE,
                planLabel = LicensePlan.PERMANENT.label,
                daysRemaining = Int.MAX_VALUE,
                expiresAtMs = 0L,
                trialWasUsed = true,
                isUnlocked = true,
                usedCodesTotal = usedCounts.values.sum()
            )
            clockTampered -> LicenseUiState(
                deviceId = resolvedDeviceId,
                shopName = shopName,
                status = LicenseStatus.CLOCK_TAMPERED,
                planLabel = "Diso ny daty/ora",
                daysRemaining = 0,
                expiresAtMs = 0L,
                trialWasUsed = paidExpiresAt > 0L,
                isUnlocked = false,
                usedCodesTotal = usedCounts.values.sum()
            )
            paidExpiresAt > nowMs -> {
                val plan = LicensePlan.fromCode(activePlanCode)
                LicenseUiState(
                    deviceId = resolvedDeviceId,
                    shopName = shopName,
                    status = LicenseStatus.PAID_ACTIVE,
                    planLabel = plan?.label ?: "Lisansa",
                    daysRemaining = ceilDaysRemaining(paidExpiresAt - nowMs),
                    expiresAtMs = paidExpiresAt,
                    trialWasUsed = true,
                    isUnlocked = true,
                    usedCodesTotal = usedCounts.values.sum()
                )
            }
            paidExpiresAt == 0L && trialExpiresAt > nowMs -> LicenseUiState(
                deviceId = resolvedDeviceId,
                shopName = shopName,
                status = LicenseStatus.TRIAL_ACTIVE,
                planLabel = LicensePlan.TRIAL.label,
                daysRemaining = ceilDaysRemaining(trialExpiresAt - nowMs),
                expiresAtMs = trialExpiresAt,
                trialWasUsed = false,
                isUnlocked = true,
                usedCodesTotal = usedCounts.values.sum()
            )
            else -> LicenseUiState(
                deviceId = resolvedDeviceId,
                shopName = shopName,
                status = LicenseStatus.EXPIRED,
                planLabel = if (paidExpiresAt > 0L) "Tapitra ny lisansa" else "Tapitra ny andrana 7 andro",
                daysRemaining = 0,
                expiresAtMs = maxOf(paidExpiresAt, trialExpiresAt),
                trialWasUsed = true,
                isUnlocked = false,
                usedCodesTotal = usedCounts.values.sum()
            )
        }

        _state.value = uiState
    }

    fun activateCode(rawInput: String, nowMs: Long = timeProvider()): ActivationResult {
        refreshStatus(nowMs)
        val currentState = _state.value

        if (currentState.status == LicenseStatus.CLOCK_TAMPERED) {
            return ActivationResult(
                success = false,
                message = "Ahitsio aloha ny daty sy ora ao amin'ny telefaoninao."
            )
        }

        val verification = LicenseCrypto.verifyToken(
            rawInput = rawInput,
            deviceId = resolvedDeviceId,
            publicKeySpkiB64 = publicKeySpkiB64
        )
        if (verification is TokenVerificationResult.Invalid) {
            return ActivationResult(success = false, message = verification.message)
        }

        val token = (verification as TokenVerificationResult.Valid).token
        if (currentState.status == LicenseStatus.PERMANENT_ACTIVE && token.plan != LicensePlan.PERMANENT) {
            return ActivationResult(
                success = false,
                message = "Efa lisansa maharitra ity telefaona ity, tsy mila kaody intsony."
            )
        }

        val usedCounts = loadUsedCodeCounts().toMutableMap()
        val previousUses = usedCounts[token.nonceHex] ?: 0
        if (previousUses >= token.maxUses) {
            return ActivationResult(
                success = false,
                message = "Maty ity kaody ity — efa nahatratra ny fetra ($previousUses/${token.maxUses} fampiasana)."
            )
        }

        val newUses = previousUses + 1
        usedCounts[token.nonceHex] = newUses
        saveUsedCodeCounts(usedCounts)

        val editor = prefs.edit()
        val message: String
        if (token.plan == LicensePlan.PERMANENT) {
            editor.putBoolean(KEY_IS_PERMANENT, true)
            editor.putInt(KEY_ACTIVE_PLAN_CODE, LicensePlan.PERMANENT.code)
            message = "Tafiditra soa aman-tsara ny lisansa MAHARITRA!"
        } else {
            val trialStart = prefs.getLong(KEY_TRIAL_STARTED_AT, nowMs)
            val trialExpiresAt = if (prefs.getLong(KEY_PAID_EXPIRES_AT, 0L) == 0L) {
                trialStart + TRIAL_DAYS * DAY_MS
            } else {
                0L
            }
            val currentPaidExpires = prefs.getLong(KEY_PAID_EXPIRES_AT, 0L)
            val baseTime = maxOf(nowMs, currentPaidExpires, trialExpiresAt)
            val durationDays = token.plan.durationDays ?: 30
            val newExpiresAt = baseTime + durationDays * DAY_MS
            editor.putLong(KEY_PAID_EXPIRES_AT, newExpiresAt)
            editor.putInt(KEY_ACTIVE_PLAN_CODE, token.plan.code)

            val deadNote = if (newUses >= token.maxUses) " — Maty ity kaody ity aorian'izao." else ""
            message = "Lisansa ${token.plan.label} voaray! (Fampiasana $newUses/${token.maxUses})$deadNote"
        }

        editor.putLong(KEY_LAST_ACTIVATED_AT, nowMs)
        if (nowMs > prefs.getLong(KEY_MAX_CLOCK_SEEN, 0L)) {
            editor.putLong(KEY_MAX_CLOCK_SEEN, nowMs)
        }
        editor.apply()

        refreshStatus(nowMs)
        return ActivationResult(success = true, message = message)
    }

    fun updateShopName(rawName: String) {
        val cleaned = rawName.trim().take(30).ifBlank { LicenseUiState.DEFAULT_SHOP_NAME }
        prefs.edit().putString(KEY_SHOP_NAME, cleaned).apply()
        refreshStatus()
    }

    private fun loadUsedCodeCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_USED_CODE_COUNTS, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optInt(k, 0)
                if (v > 0) out[k] = v
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveUsedCodeCounts(counts: Map<String, Int>) {
        val obj = JSONObject()
        counts.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_USED_CODE_COUNTS, obj.toString()).apply()
    }

    companion object {
        const val PREFS_NAME = "tsenakely_license_prefs"
        private const val DEVICE_BACKUP_FILENAME = ".tsenakely_dev"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_TRIAL_STARTED_AT = "trial_started_at_ms"
        private const val KEY_MAX_CLOCK_SEEN = "max_clock_seen_ms"
        private const val KEY_IS_PERMANENT = "is_permanent"
        private const val KEY_PAID_EXPIRES_AT = "paid_expires_at_ms"
        private const val KEY_ACTIVE_PLAN_CODE = "active_plan_code"
        private const val KEY_LAST_ACTIVATED_AT = "last_activated_at_ms"
        private const val KEY_USED_CODE_COUNTS = "used_code_counts_json"
        private const val KEY_SHOP_NAME = "shop_name"

        const val TRIAL_DAYS = 7L
        const val DAY_MS = 24L * 60L * 60L * 1000L
        const val CLOCK_ROLLBACK_TOLERANCE_MS = 10L * 60L * 1000L

        private const val DEVICE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        private val DEVICE_ID_REGEX = Regex("^TSK-[2-9A-HJ-NP-Z]{4}-[2-9A-HJ-NP-Z]{4}$")

        fun createForTesting(
            prefs: SharedPreferences,
            deviceId: String,
            publicKeySpkiB64: String,
            timeProvider: () -> Long
        ): LicenseManager {
            prefs.edit().putString(KEY_DEVICE_ID, deviceId).apply()
            return LicenseManager(
                prefs = prefs,
                deviceIdBackupFile = null,
                resolvedDeviceId = deviceId,
                publicKeySpkiB64 = publicKeySpkiB64,
                timeProvider = timeProvider
            )
        }

        private fun ceilDaysRemaining(millisLeft: Long): Int {
            if (millisLeft <= 0L) return 0
            return ((millisLeft + DAY_MS - 1L) / DAY_MS).toInt()
        }

        @SuppressLint("HardwareIds")
        private fun resolveOrCreateDeviceId(
            context: Context,
            prefs: SharedPreferences,
            backupFile: File
        ): String {
            val fromPrefs = prefs.getString(KEY_DEVICE_ID, null)?.trim()
            if (fromPrefs != null && DEVICE_ID_REGEX.matches(fromPrefs)) {
                persistDeviceIdBackup(backupFile, fromPrefs)
                return fromPrefs
            }

            val fromFile = runCatching {
                if (backupFile.exists()) backupFile.readText(Charsets.UTF_8).trim() else null
            }.getOrNull()
            if (fromFile != null && DEVICE_ID_REGEX.matches(fromFile)) {
                prefs.edit().putString(KEY_DEVICE_ID, fromFile).apply()
                return fromFile
            }

            val androidId = runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            }.getOrNull()?.trim().orEmpty()

            val seedBytes = if (androidId.isNotEmpty() && androidId != "9774d56d682e549c") {
                MessageDigest.getInstance("SHA-256")
                    .digest("tsenakely-device-v1:$androidId".toByteArray(Charsets.UTF_8))
            } else {
                ByteArray(16).also { SecureRandom().nextBytes(it) }
            }

            val generated = formatDeviceIdFromBytes(seedBytes)
            prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
            persistDeviceIdBackup(backupFile, generated)
            return generated
        }

        private fun persistDeviceIdBackup(backupFile: File, id: String) {
            runCatching {
                if (!backupFile.exists() || backupFile.readText(Charsets.UTF_8).trim() != id) {
                    backupFile.writeText(id, Charsets.UTF_8)
                }
            }
        }

        private fun formatDeviceIdFromBytes(bytes: ByteArray): String {
            val chars = CharArray(8)
            for (i in 0 until 8) {
                val idx = (bytes[i % bytes.size].toInt() and 0xFF) % DEVICE_ALPHABET.length
                chars[i] = DEVICE_ALPHABET[idx]
            }
            return "TSK-${String(chars, 0, 4)}-${String(chars, 4, 4)}"
        }
    }
}
