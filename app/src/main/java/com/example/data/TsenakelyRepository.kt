package com.example.data

import androidx.room.withTransaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow

data class CartItem(
  val product: ProductEntity,
  val quantity: Int,
) {
  val subtotalAr: Long
    get() = product.priceAr * quantity
}

sealed interface DeleteSaleResult {
  data object Success : DeleteSaleResult

  data object Expired24Hours : DeleteSaleResult

  data object NotFound : DeleteSaleResult
}

class TsenakelyRepository(
  private val database: TsenakelyDatabase,
) {
  private val productDao = database.productDao()
  private val saleDao = database.saleDao()

  val products: Flow<List<ProductEntity>> = productDao.observeProducts()
  val salesWithItems: Flow<List<SaleWithItems>> = saleDao.observeSalesWithItems()

  suspend fun findProductByCode(code: String): ProductEntity? {
    return productDao.findByCode(code.trim())
  }

  suspend fun saveProduct(product: ProductEntity): Long {
    val sanitized =
      product.copy(
        name = product.name.trim(),
        code = product.code.trim(),
        category = product.category.trim().ifBlank { "Ankapobeny" },
      )
    return if (sanitized.id == 0L) {
      productDao.insertProduct(sanitized)
    } else {
      productDao.updateProduct(sanitized)
      sanitized.id
    }
  }

  suspend fun deleteProduct(product: ProductEntity) {
    productDao.deleteProduct(product)
  }

  suspend fun completeSale(
    cartItems: List<CartItem>,
    paidAr: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): SaleWithItems {
    require(cartItems.isNotEmpty()) { "Tsy misy entana ao amin'ny harona" }
    val totalAr = cartItems.sumOf { it.subtotalAr }
    val actualPaid = if (paidAr <= 0L) totalAr else paidAr
    val changeAr = (actualPaid - totalAr).coerceAtLeast(0L)
    val itemCount = cartItems.sumOf { it.quantity }
    val summaryText =
      cartItems.joinToString(", ") { "${it.product.name} x${it.quantity}" }
    val datePart = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMillis))
    val receiptNumber = "TSN-$datePart"

    return database.withTransaction {
      val saleId =
        saleDao.insertSale(
          SaleEntity(
            receiptNumber = receiptNumber,
            totalAr = totalAr,
            paidAr = actualPaid,
            changeAr = changeAr,
            itemCount = itemCount,
            summaryText = summaryText,
            createdAtMillis = nowMillis,
          )
        )
      val saleItems =
        cartItems.map { item ->
          SaleItemEntity(
            saleId = saleId,
            productId = item.product.id,
            productName = item.product.name,
            productCode = item.product.code,
            unitPriceAr = item.product.priceAr,
            quantity = item.quantity,
            subtotalAr = item.subtotalAr,
          )
        }
      saleDao.insertSaleItems(saleItems)
      cartItems.forEach { item ->
        productDao.decrementStock(item.product.id, item.quantity)
      }
      SaleWithItems(
        sale =
          SaleEntity(
            id = saleId,
            receiptNumber = receiptNumber,
            totalAr = totalAr,
            paidAr = actualPaid,
            changeAr = changeAr,
            itemCount = itemCount,
            summaryText = summaryText,
            createdAtMillis = nowMillis,
          ),
        items = saleItems,
      )
    }
  }

  suspend fun deleteSaleIfWithin24Hours(
    saleId: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): DeleteSaleResult {
    return database.withTransaction {
      val saleWithItems = saleDao.getSaleWithItemsById(saleId) ?: return@withTransaction DeleteSaleResult.NotFound
      if (!isSaleWithinDeleteWindow(saleWithItems.sale.createdAtMillis, nowMillis)) {
        return@withTransaction DeleteSaleResult.Expired24Hours
      }
      saleWithItems.items.forEach { item ->
        productDao.incrementStock(item.productId, item.quantity)
      }
      saleDao.deleteSaleById(saleId)
      DeleteSaleResult.Success
    }
  }

  companion object {
    const val SALE_DELETE_WINDOW_MILLIS: Long = 24L * 60L * 60L * 1000L

    fun isSaleWithinDeleteWindow(
      createdAtMillis: Long,
      nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
      val elapsed = nowMillis - createdAtMillis
      return elapsed < SALE_DELETE_WINDOW_MILLIS
    }
  }
}
