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

  val totalCostAr: Long
    get() = product.costPriceAr * quantity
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
  private val customerDao = database.customerDao()
  private val expenseDao = database.expenseDao()

  val products: Flow<List<ProductEntity>> = productDao.observeProducts()
  val salesWithItems: Flow<List<SaleWithItems>> = saleDao.observeSalesWithItems()
  val customersWithTransactions: Flow<List<CustomerWithTransactions>> =
    customerDao.observeCustomersWithTransactions()
  val expenses: Flow<List<ExpenseEntity>> = expenseDao.observeExpenses()

  suspend fun findProductByCode(code: String): ProductEntity? {
    return productDao.findByCode(code.trim())
  }

  suspend fun saveProduct(product: ProductEntity): Long {
    val sanitized =
      product.copy(
        name = product.name.trim(),
        code = product.code.trim(),
        unit = product.unit.trim().ifBlank { "isa" },
        lowStockThreshold = product.lowStockThreshold.coerceAtLeast(1),
        category = product.category.trim().ifBlank { "Hafa" },
      )
    return if (sanitized.id == 0L) {
      productDao.insertProduct(sanitized)
    } else {
      productDao.updateProduct(sanitized)
      sanitized.id
    }
  }

  suspend fun adjustStock(productId: Long, delta: Int) {
    if (delta > 0) {
      productDao.incrementStock(productId, delta)
    } else if (delta < 0) {
      productDao.decrementStock(productId, -delta)
    }
  }

  suspend fun deleteProduct(product: ProductEntity) {
    productDao.deleteProduct(product)
  }

  suspend fun completeSale(
    cartItems: List<CartItem>,
    paidAr: Long,
    paymentMethod: String = "CASH",
    customer: CustomerEntity? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): SaleWithItems {
    require(cartItems.isNotEmpty()) { "Tsy misy entana ao amin'ny harona" }
    val totalAr = cartItems.sumOf { it.subtotalAr }
    val totalCostAr = cartItems.sumOf { it.totalCostAr }
    val isCredit = paymentMethod == "TROSA" && customer != null
    val actualPaid =
      when {
        isCredit -> paidAr.coerceIn(0L, totalAr)
        paidAr <= 0L -> totalAr
        else -> paidAr
      }
    val changeAr = if (isCredit) 0L else (actualPaid - totalAr).coerceAtLeast(0L)
    val itemCount = cartItems.sumOf { it.quantity }
    val summaryText = cartItems.joinToString(", ") { "${it.product.name} x${it.quantity}" }
    val datePart = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMillis))
    val receiptNumber = "TSN-$datePart"

    return database.withTransaction {
      val saleEntity =
        SaleEntity(
          receiptNumber = receiptNumber,
          totalAr = totalAr,
          totalCostAr = totalCostAr,
          paidAr = actualPaid,
          changeAr = changeAr,
          paymentMethod = if (isCredit) "TROSA" else "CASH",
          customerId = customer?.id,
          customerName = customer?.name.orEmpty(),
          itemCount = itemCount,
          summaryText = summaryText,
          createdAtMillis = nowMillis,
        )
      val saleId = saleDao.insertSale(saleEntity)
      val saleItems =
        cartItems.map { item ->
          SaleItemEntity(
            saleId = saleId,
            productId = item.product.id,
            productName = item.product.name,
            productCode = item.product.code,
            unitPriceAr = item.product.priceAr,
            unitCostAr = item.product.costPriceAr,
            quantity = item.quantity,
            subtotalAr = item.subtotalAr,
          )
        }
      saleDao.insertSaleItems(saleItems)
      cartItems.forEach { item ->
        if (item.product.id > 0L) {
          productDao.decrementStock(item.product.id, item.quantity)
        }
      }
      if (isCredit && customer != null) {
        val debtAmount = (totalAr - actualPaid).coerceAtLeast(0L)
        if (debtAmount > 0L) {
          customerDao.insertDebtTransaction(
            DebtTransactionEntity(
              customerId = customer.id,
              type = "TROSA",
              amountAr = debtAmount,
              note = "Varotra $receiptNumber ($summaryText)",
              saleId = saleId,
              createdAtMillis = nowMillis,
            )
          )
        }
      }
      SaleWithItems(sale = saleEntity.copy(id = saleId), items = saleItems)
    }
  }

  suspend fun completeQuickSale(
    description: String,
    amountAr: Long,
    paidAr: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): SaleWithItems {
    require(amountAr > 0L) { "Tokony ho mihoatra ny 0 Ar ny vidiny" }
    val cleanTitle = description.trim().ifBlank { "Varotra tsotra" }
    val actualPaid = if (paidAr <= 0L) amountAr else paidAr
    val changeAr = (actualPaid - amountAr).coerceAtLeast(0L)
    val datePart = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMillis))
    val receiptNumber = "TSN-$datePart"

    return database.withTransaction {
      val saleEntity =
        SaleEntity(
          receiptNumber = receiptNumber,
          totalAr = amountAr,
          totalCostAr = 0L,
          paidAr = actualPaid,
          changeAr = changeAr,
          paymentMethod = "CASH",
          itemCount = 1,
          summaryText = cleanTitle,
          createdAtMillis = nowMillis,
        )
      val saleId = saleDao.insertSale(saleEntity)
      val saleItem =
        SaleItemEntity(
          saleId = saleId,
          productId = 0L,
          productName = cleanTitle,
          productCode = "TSOTRA",
          unitPriceAr = amountAr,
          unitCostAr = 0L,
          quantity = 1,
          subtotalAr = amountAr,
        )
      saleDao.insertSaleItems(listOf(saleItem))
      SaleWithItems(sale = saleEntity.copy(id = saleId), items = listOf(saleItem))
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
        if (item.productId > 0L) {
          productDao.incrementStock(item.productId, item.quantity)
        }
      }
      customerDao.deleteDebtBySaleId(saleId)
      saleDao.deleteSaleById(saleId)
      DeleteSaleResult.Success
    }
  }

  suspend fun saveCustomer(name: String, phone: String, note: String = ""): Long {
    return customerDao.insertCustomer(
      CustomerEntity(
        name = name.trim(),
        phone = phone.trim(),
        note = note.trim(),
      )
    )
  }

  suspend fun addDebtTransaction(
    customerId: Long,
    type: String,
    amountAr: Long,
    note: String,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    if (amountAr <= 0L) return
    customerDao.insertDebtTransaction(
      DebtTransactionEntity(
        customerId = customerId,
        type = type,
        amountAr = amountAr,
        note = note.trim(),
        createdAtMillis = nowMillis,
      )
    )
  }

  suspend fun deleteCustomer(customer: CustomerEntity) {
    customerDao.deleteCustomer(customer)
  }

  suspend fun addExpense(
    title: String,
    amountAr: Long,
    category: String = "Fandaniana",
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    if (title.isBlank() || amountAr <= 0L) return
    expenseDao.insertExpense(
      ExpenseEntity(
        title = title.trim(),
        amountAr = amountAr,
        category = category.trim().ifBlank { "Fandaniana" },
        createdAtMillis = nowMillis,
      )
    )
  }

  suspend fun deleteExpense(expense: ExpenseEntity) {
    expenseDao.deleteExpense(expense)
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
