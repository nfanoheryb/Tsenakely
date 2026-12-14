package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopDataStore: DataStore<Preferences> by preferencesDataStore(name = "tsenakely_settings")

data class ShopSettings(
  val shopName: String = "Tsenakely",
  val shopPhone: String = "",
  val shopAddress: String = "",
  val printerName: String = "",
  val printerAddress: String = "",
  val licenseKey: String = "",
) {
  val isProLicense: Boolean
    get() = licenseKey.trim().uppercase().startsWith("TSN-") && licenseKey.trim().length >= 8
}

class ShopPreferencesRepository(private val context: Context) {
  private object Keys {
    val SHOP_NAME = stringPreferencesKey("shop_name")
    val SHOP_PHONE = stringPreferencesKey("shop_phone")
    val SHOP_ADDRESS = stringPreferencesKey("shop_address")
    val PRINTER_NAME = stringPreferencesKey("printer_name")
    val PRINTER_ADDRESS = stringPreferencesKey("printer_address")
    val LICENSE_KEY = stringPreferencesKey("license_key")
  }

  val settingsFlow: Flow<ShopSettings> =
    context.shopDataStore.data.map { prefs ->
      ShopSettings(
        shopName = prefs[Keys.SHOP_NAME]?.takeIf { it.isNotBlank() } ?: "Tsenakely",
        shopPhone = prefs[Keys.SHOP_PHONE].orEmpty(),
        shopAddress = prefs[Keys.SHOP_ADDRESS].orEmpty(),
        printerName = prefs[Keys.PRINTER_NAME].orEmpty(),
        printerAddress = prefs[Keys.PRINTER_ADDRESS].orEmpty(),
        licenseKey = prefs[Keys.LICENSE_KEY].orEmpty(),
      )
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

  suspend fun updateLicenseKey(licenseKey: String) {
    context.shopDataStore.edit { prefs -> prefs[Keys.LICENSE_KEY] = licenseKey.trim().uppercase() }
  }
}
