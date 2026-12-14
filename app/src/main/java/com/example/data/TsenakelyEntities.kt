package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
  tableName = "products",
  indices = [Index(value = ["code"], unique = false)],
)
data class ProductEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val code: String,
  val priceAr: Long,
  val costPriceAr: Long = 0L,
  val stockQty: Int,
  val unit: String = "isa",
  val lowStockThreshold: Int = 5,
  val category: String = "Hafa",
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val profitPerUnitAr: Long
    get() = priceAr - costPriceAr

  val profitPercent: Int
    get() =
      if (priceAr > 0L && costPriceAr > 0L) (((priceAr - costPriceAr) * 100.0) / priceAr).toInt()
      else 0

  val isOutOfStock: Boolean
    get() = stockQty <= 0

  val isLowStock: Boolean
    get() = stockQty in 1..lowStockThreshold
}

@Entity(tableName = "sales")
data class SaleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val receiptNumber: String,
  val totalAr: Long,
  val totalCostAr: Long = 0L,
  val paidAr: Long,
  val changeAr: Long,
  val paymentMethod: String = "CASH",
  val customerId: Long? = null,
  val customerName: String = "",
  val itemCount: Int,
  val summaryText: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val profitAr: Long
    get() = (totalAr - totalCostAr).coerceAtLeast(0L)
}

@Entity(
  tableName = "sale_items",
  foreignKeys = [
    ForeignKey(
      entity = SaleEntity::class,
      parentColumns = ["id"],
      childColumns = ["saleId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["saleId"])],
)
data class SaleItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val saleId: Long,
  val productId: Long,
  val productName: String,
  val productCode: String,
  val unitPriceAr: Long,
  val unitCostAr: Long = 0L,
  val quantity: Int,
  val subtotalAr: Long,
)

data class SaleWithItems(
  @Embedded val sale: SaleEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "saleId",
  )
  val items: List<SaleItemEntity>,
)

@Entity(tableName = "customers")
data class CustomerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val phone: String = "",
  val note: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "debt_transactions",
  foreignKeys = [
    ForeignKey(
      entity = CustomerEntity::class,
      parentColumns = ["id"],
      childColumns = ["customerId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["customerId"])],
)
data class DebtTransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val customerId: Long,
  val type: String, // "TROSA" or "PAYMENT"
  val amountAr: Long,
  val note: String = "",
  val saleId: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class CustomerWithTransactions(
  @Embedded val customer: CustomerEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "customerId",
  )
  val transactions: List<DebtTransactionEntity>,
) {
  val totalTrosaAr: Long
    get() = transactions.filter { it.type == "TROSA" }.sumOf { it.amountAr }

  val totalPaidAr: Long
    get() = transactions.filter { it.type == "PAYMENT" }.sumOf { it.amountAr }

  val balanceAr: Long
    get() = (totalTrosaAr - totalPaidAr).coerceAtLeast(0L)
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val amountAr: Long,
  val category: String = "Fandaniana",
  val createdAtMillis: Long = System.currentTimeMillis(),
)
