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
  val stockQty: Int,
  val category: String = "Ankapobeny",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sales")
data class SaleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val receiptNumber: String,
  val totalAr: Long,
  val paidAr: Long,
  val changeAr: Long,
  val itemCount: Int,
  val summaryText: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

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
