package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CartItem
import com.example.data.DeleteSaleResult
import com.example.data.JsonBackupManager
import com.example.data.ProductEntity
import com.example.data.ShopPreferencesRepository
import com.example.data.ShopSettings
import com.example.data.TsenakelyDatabase
import com.example.data.TsenakelyRepository
import com.example.util.BluetoothReceiptPrinter
import com.example.util.LicenseActivationResult
import com.example.util.LicenseManager
import com.example.util.LicensePlan
import com.example.util.QrCodeGenerator
import com.example.util.TsenakelyFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name is Tsenakely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Tsenakely", appName)
  }

  @Test
  fun `sale deletion allowed within 24h and blocked after 24h`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, TsenakelyDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = TsenakelyRepository(db)
      val prodId =
        repo.saveProduct(
          ProductEntity(
            name = "Vary Makalioka",
            code = "VARY-01",
            priceAr = 3200,
            costPriceAr = 2800,
            stockQty = 10,
          )
        )
      val product = db.productDao().findById(prodId)!!

      val t0 = 1_700_000_000_000L
      val sale1 = repo.completeSale(listOf(CartItem(product, 2)), paidAr = 10000L, nowMillis = t0)
      assertEquals(8, db.productDao().findById(prodId)!!.stockQty)

      val within24h = t0 + (23L * 60L * 60L * 1000L)
      val resAllowed = repo.deleteSaleIfWithin24Hours(sale1.sale.id, nowMillis = within24h)
      assertEquals(DeleteSaleResult.Success, resAllowed)
      assertEquals(10, db.productDao().findById(prodId)!!.stockQty)

      val sale2 = repo.completeSale(listOf(CartItem(product, 1)), paidAr = 3200L, nowMillis = t0)
      val after24h = t0 + TsenakelyRepository.SALE_DELETE_WINDOW_MILLIS + 1L
      assertFalse(TsenakelyRepository.isSaleWithinDeleteWindow(sale2.sale.createdAtMillis, after24h))
      val resBlocked = repo.deleteSaleIfWithin24Hours(sale2.sale.id, nowMillis = after24h)
      assertEquals(DeleteSaleResult.Expired24Hours, resBlocked)
      assertEquals(1, repo.salesWithItems.first().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `legacy json backup imports cleanly and round-trips`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, TsenakelyDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val legacyJson =
        """
        {
          "entana": [
            {
              "anarana": "Anti Vol B",
              "kaody": "TSK-119",
              "sokajy": "Hafa",
              "fandrefesana": "isa",
              "nividianana": 7200,
              "amidy": 8000,
              "tahiry": 3,
              "fampitandremana": 5
            }
          ],
          "trosa": [
            {
              "anarana": "Rakoto",
              "finday": "0341122334",
              "balance": 15000
            }
          ]
        }
        """.trimIndent()

      val summary = JsonBackupManager.importFromJson(legacyJson, db)
      assertEquals(1, summary.productsImported)
      assertEquals(1, summary.customersImported)

      val prod = db.productDao().findByCode("TSK-119")!!
      assertEquals("Anti Vol B", prod.name)
      assertEquals(8000L, prod.priceAr)
      assertEquals(7200L, prod.costPriceAr)
      assertEquals(3, prod.stockQty)
      assertEquals(10, prod.profitPercent)

      val customers = db.customerDao().getAllCustomersWithTransactions()
      assertEquals(1, customers.size)
      assertEquals(15000L, customers.first().balanceAr)

      val exported = JsonBackupManager.exportToJson(db, ShopSettings(shopName = "Tsena Vaovao"))
      assertTrue(exported.contains("Anti Vol B"))
      assertTrue(exported.contains("Rakoto"))
    } finally {
      db.close()
    }
  }

  @Test
  fun `bluetooth receipt includes shop name and phone`() {
    val sale = com.example.data.SaleEntity(
      id = 1L,
      receiptNumber = "TSN-20261213-001",
      totalAr = 6400L,
      paidAr = 10000L,
      changeAr = 3600L,
      itemCount = 2,
      summaryText = "Vary x2",
      createdAtMillis = 1_700_000_000_000L,
    )
    val items = listOf(
      com.example.data.SaleItemEntity(
        id = 1L,
        saleId = 1L,
        productId = 1L,
        productName = "Vary",
        productCode = "V01",
        unitPriceAr = 3200L,
        quantity = 2,
        subtotalAr = 6400L,
      )
    )
    val settings = ShopSettings(shopName = "Tsena Soa", shopPhone = "+261340011223")
    val text = BluetoothReceiptPrinter.buildReceiptText(com.example.data.SaleWithItems(sale, items), settings)
    assertTrue(text.contains("TSENA SOA"))
    assertTrue(text.contains("+261340011223"))
  }

  @Test
  fun `apk qr code bitmap generates cleanly`() {
    val bmp = QrCodeGenerator.generateQrBitmap(TsenakelyFormat.APK_DOWNLOAD_URL, 256)
    assertEquals(256, bmp.width)
    assertEquals(256, bmp.height)
  }

  @Test
  fun `license manager verifies all 4 plans and rejects invalid keys`() {
    val plans = listOf(
      LicensePlan.ONE_MONTH,
      LicensePlan.THREE_MONTHS,
      LicensePlan.ONE_YEAR,
      LicensePlan.LIFETIME,
    )
    for (plan in plans) {
      for (uses in listOf(1, 3)) {
        val key = LicenseManager.generateKey(plan, uses, "AB3K")
        val parsed = LicenseManager.parseAndVerify(key.lowercase())
        assertNotNull(parsed)
        assertEquals(plan, parsed!!.plan)
        assertEquals(uses, parsed.maxUses)

        val tampered = key.dropLast(1) + if (key.last() == '0') '1' else '0'
        assertNull(LicenseManager.parseAndVerify(tampered))
      }
    }
    assertNull(LicenseManager.parseAndVerify("TSN-1V2-AB3K-123456"))
    assertNull(LicenseManager.parseAndVerify("INVALID"))

    val pyMonth = LicenseManager.parseAndVerify("TSN-1V3-WRY9-A5697D")
    assertNotNull(pyMonth)
    assertEquals(LicensePlan.ONE_MONTH, pyMonth!!.plan)
    assertEquals(3, pyMonth.maxUses)

    val pyLifetime = LicenseManager.parseAndVerify("TSN-MK1-RXE5-4F5EEE")
    assertNotNull(pyLifetime)
    assertEquals(LicensePlan.LIFETIME, pyLifetime!!.plan)
    assertEquals(1, pyLifetime.maxUses)
  }

  @Test
  fun `7 day trial expires after 7 days and license key unlocks and blocks reuse`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = ShopPreferencesRepository(context)
    val t0 = 1_700_000_000_000L

    prefs.ensureTrialStarted(t0)
    val day6 = t0 + (6L * 24L * 60L * 60L * 1000L)
    val settingsDay6 = prefs.settingsFlow.first()
    assertTrue(settingsDay6.isTrialActive(day6))
    assertTrue(settingsDay6.isAccessActive(day6))
    assertEquals(LicensePlan.TRIAL, settingsDay6.currentPlan(day6))
    assertEquals(1, settingsDay6.remainingDays(day6))

    val after7Days = t0 + LicenseManager.TRIAL_DURATION_MILLIS + 1000L
    assertFalse(settingsDay6.isTrialActive(after7Days))
    assertFalse(settingsDay6.isAccessActive(after7Days))
    assertNull(settingsDay6.currentPlan(after7Days))

    val monthKey = LicenseManager.generateKey(LicensePlan.ONE_MONTH, 3, "Z9Q4")
    val activation = prefs.activateLicenseKey(monthKey, nowMillis = after7Days)
    assertTrue(activation is LicenseActivationResult.Success)

    val settingsAfterMonth = prefs.settingsFlow.first()
    assertTrue(settingsAfterMonth.isAccessActive(after7Days))
    assertEquals(LicensePlan.ONE_MONTH, settingsAfterMonth.currentPlan(after7Days))
    assertEquals(3, settingsAfterMonth.licenseMaxUses)

    val reuseResult = prefs.activateLicenseKey(monthKey, nowMillis = after7Days)
    assertEquals(LicenseActivationResult.AlreadyUsed, reuseResult)

    val lifetimeKey = LicenseManager.generateKey(LicensePlan.LIFETIME, 1, "M7P2")
    val lifetimeRes = prefs.activateLicenseKey(lifetimeKey, nowMillis = after7Days)
    assertTrue(lifetimeRes is LicenseActivationResult.Success)
    val settingsLifetime = prefs.settingsFlow.first()
    assertTrue(settingsLifetime.isLifetime)
    assertTrue(settingsLifetime.isAccessActive(after7Days + (1000L * 24L * 60L * 60L * 1000L)))
  }
}
