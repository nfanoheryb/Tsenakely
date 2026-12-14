package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.LicenseActivationResult
import com.example.util.LicenseManager
import com.example.util.LicensePlan
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopDataStore: DataStore<Preferences> by preferencesDataStore(name = "tsenakely_settings")

data class ShopSettings(
  val shopName: String = "Tsenakely",
  val shopPhone: String = "",
  val shopAddress: String = "",
  val printerName: String = "",
  val printerAddress: String = "",
  val deviceId: String = "",
  val licenseKey: String = "",
  val licensePlanCode: String = "",
  val licenseExpiresAtMillis: Long = 0L, // -1L = Mandrakizay (Lifetime)
  val licenseMaxUses: Int = 1,
  val trialStartMillis: Long = 0L,
) {
  val isLifetime: Boolean
    get() = licensePlanCode == LicensePlan.LIFETIME.code && licenseExpiresAtMillis == -1L

  fun isPaidLicenseActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (licensePlanCode.isBlank()) return false
    if (isLifetime) return true
    return licenseExpiresAtMillis > nowMillis
  }

  fun isTrialActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (trialStartMillis <= 0L) return true
    return (nowMillis - trialStartMillis) < LicenseManager.TRIAL_DURATION_MILLIS
  }

  fun isAccessActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return isPaidLicenseActive(nowMillis) || isTrialActive(nowMillis)
  }

  fun currentPlan(nowMillis: Long = System.currentTimeMillis()): LicensePlan? {
    if (isPaidLicenseActive(nowMillis)) {
      return LicensePlan.fromTierCode(licensePlanCode)
    }
    if (isTrialActive(nowMillis)) {
      return LicensePlan.TRIAL
    }
    return null
  }

  fun remainingDays(nowMillis: Long = System.currentTimeMillis()): Int {
    if (isLifetime) return Int.MAX_VALUE
    if (isPaidLicenseActive(nowMillis)) {
      return LicenseManager.remainingDays(licenseExpiresAtMillis, nowMillis)
    }
    if (isTrialActive(nowMillis)) {
      val trialEnd =
        if (trialStartMillis > 0L) trialStartMillis + LicenseManager.TRIAL_DURATION_MILLIS
        else nowMillis + LicenseManager.TRIAL_DURATION_MILLIS
      return LicenseManager.remainingDays(trialEnd, nowMillis)
    }
    return 0
  }

  val isProLicense: Boolean
    get() = isPaidLicenseActive()
}

class ShopPreferencesRepository(private val context: Context) {
  private object Keys {
    val SHOP_NAME = stringPreferencesKey("shop_name")
    val SHOP_PHONE = stringPreferencesKey("shop_phone")
    val SHOP_ADDRESS = stringPreferencesKey("shop_address")
    val PRINTER_NAME = stringPreferencesKey("printer_name")
    val PRINTER_ADDRESS = stringPreferencesKey("printer_address")
    val DEVICE_ID = stringPreferencesKey("device_id")
    val LICENSE_KEY = stringPreferencesKey("license_key")
    val LICENSE_PLAN_CODE = stringPreferencesKey("license_plan_code")
    val LICENSE_EXPIRES_AT = longPreferencesKey("license_expires_at")
    val LICENSE_MAX_USES = intPreferencesKey("license_max_uses")
    val TRIAL_START_MILLIS = longPreferencesKey("trial_start_millis")
    val USED_LICENSE_KEYS = stringSetPreferencesKey("used_license_keys")
  }

  @SuppressLint("HardwareIds")
  private fun resolveHardwareDeviceId(): String {
    val androidId =
      runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
      }.getOrNull()
    val validSeed =
      androidId?.takeIf { it.isNotBlank() && it != "9774d56d682e549c" }
        ?: return ""
    return LicenseManager.deriveDeviceId(validSeed)
  }

  private fun fallbackOrHardwareDeviceId(stored: String?): String {
    if (!stored.isNullOrBlank()) return stored
    val hw = resolveHardwareDeviceId()
    if (hw.isNotBlank()) return hw
    return LicenseManager.deriveDeviceId(UUID.randomUUID().toString())
  }

  val settingsFlow: Flow<ShopSettings> =
    context.shopDataStore.data.map { prefs ->
      val resolvedId =
        prefs[Keys.DEVICE_ID]?.takeIf { it.isNotBlank() }
          ?: resolveHardwareDeviceId().ifBlank { "TSK001" }
      ShopSettings(
        shopName = prefs[Keys.SHOP_NAME]?.takeIf { it.isNotBlank() } ?: "Tsenakely",
        shopPhone = prefs[Keys.SHOP_PHONE].orEmpty(),
        shopAddress = prefs[Keys.SHOP_ADDRESS].orEmpty(),
        printerName = prefs[Keys.PRINTER_NAME].orEmpty(),
        printerAddress = prefs[Keys.PRINTER_ADDRESS].orEmpty(),
        deviceId = resolvedId,
        licenseKey = prefs[Keys.LICENSE_KEY].orEmpty(),
        licensePlanCode = prefs[Keys.LICENSE_PLAN_CODE].orEmpty(),
        licenseExpiresAtMillis = prefs[Keys.LICENSE_EXPIRES_AT] ?: 0L,
        licenseMaxUses = prefs[Keys.LICENSE_MAX_USES] ?: 1,
        trialStartMillis = prefs[Keys.TRIAL_START_MILLIS] ?: 0L,
      )
    }

  suspend fun ensureTrialStarted(nowMillis: Long = System.currentTimeMillis()) {
    context.shopDataStore.edit { prefs ->
      if (prefs[Keys.DEVICE_ID].isNullOrBlank()) {
        prefs[Keys.DEVICE_ID] = fallbackOrHardwareDeviceId(null)
      }
      if ((prefs[Keys.TRIAL_START_MILLIS] ?: 0L) <= 0L) {
        prefs[Keys.TRIAL_START_MILLIS] = nowMillis
      }
    }
  }

  suspend fun updateShopProfile(name: String, phone: String, address: String) {
    context.shopDataStore.edit { prefs ->
      prefs[Keys.SHOP_NAME] = name.trim().ifBlank { "Tsenakely" }
      prefs[Keys.SHOP_PHONE] = phone.trim()
      prefs[Keys.SHOP_ADDRESS] = address.trim()
    }
  }

  suspend fun updateBluetoothPrinter(name: String, address: String) {
    context.shopDataStore.edit { prefs ->
      prefs[Keys.PRINTER_NAME] = name.trim()
      prefs[Keys.PRINTER_ADDRESS] = address.trim()
    }
  }

  suspend fun activateLicenseKey(
    rawKey: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): LicenseActivationResult {
    var result: LicenseActivationResult = LicenseActivationResult.InvalidKey

    context.shopDataStore.edit { prefs ->
      val deviceId = fallbackOrHardwareDeviceId(prefs[Keys.DEVICE_ID])
      if (prefs[Keys.DEVICE_ID].isNullOrBlank()) {
        prefs[Keys.DEVICE_ID] = deviceId
      }

      val parsed = LicenseManager.parseAndVerify(rawKey, deviceId)
      if (parsed == null) {
        result = LicenseActivationResult.InvalidKey
        return@edit
      }

      val usedKeys = prefs[Keys.USED_LICENSE_KEYS] ?: emptySet()
      if (parsed.normalizedKey in usedKeys) {
        result = LicenseActivationResult.AlreadyUsed
        return@edit
      }

      val currentPlanCode = prefs[Keys.LICENSE_PLAN_CODE].orEmpty()
      val currentExpires = prefs[Keys.LICENSE_EXPIRES_AT] ?: 0L
      val alreadyLifetime =
        currentPlanCode == LicensePlan.LIFETIME.code && currentExpires == -1L

      val effectivePlan = if (alreadyLifetime) LicensePlan.LIFETIME else parsed.plan
      val newExpiry =
        if (alreadyLifetime) {
          null
        } else {
          val baseTime = if (currentExpires > nowMillis) currentExpires else nowMillis
          LicenseManager.computeExpiryMillis(parsed.plan, baseTime)
        }

      prefs[Keys.LICENSE_KEY] = parsed.normalizedKey
      prefs[Keys.LICENSE_PLAN_CODE] = effectivePlan.code
      prefs[Keys.LICENSE_EXPIRES_AT] = newExpiry ?: -1L
      prefs[Keys.LICENSE_MAX_USES] = parsed.maxUses
      prefs[Keys.USED_LICENSE_KEYS] = usedKeys + parsed.normalizedKey

      result = LicenseActivationResult.Success(parsed = parsed, expiresAtMillis = newExpiry)
    }

    return result
  }

  suspend fun restoreLicenseFromBackup(licenseKey: String) {
    if (licenseKey.isBlank()) return
    activateLicenseKey(licenseKey)
  }
}
