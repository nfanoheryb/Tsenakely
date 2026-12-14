package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CartItem
import com.example.data.DeleteSaleResult
import com.example.data.ProductEntity
import com.example.data.ShopSettings
import com.example.data.TsenakelyDatabase
import com.example.data.TsenakelyRepository
import com.example.util.BluetoothReceiptPrinter
import com.example.util.QrCodeGenerator
import com.example.util.TsenakelyFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
      val prodId = repo.saveProduct(ProductEntity(name = "Vary Makalioka", code = "VARY-01", priceAr = 3200, stockQty = 10))
      val product = db.productDao().findById(prodId)!!

      val t0 = 1_700_000_000_000L
      val sale1 = repo.completeSale(listOf(CartItem(product, 2)), paidAr = 10000L, nowMillis = t0)
      assertEquals(8, db.productDao().findById(prodId)!!.stockQty)

      // 23 hours later -> deletion allowed & stock restored
      val within24h = t0 + (23L * 60L * 60L * 1000L)
      val resAllowed = repo.deleteSaleIfWithin24Hours(sale1.sale.id, nowMillis = within24h)
      assertEquals(DeleteSaleResult.Success, resAllowed)
      assertEquals(10, db.productDao().findById(prodId)!!.stockQty)

      // Create another sale and attempt delete at 24h + 1ms -> blocked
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
}
