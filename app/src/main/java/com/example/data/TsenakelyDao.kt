package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
  @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
  fun observeProducts(): Flow<List<ProductEntity>>

  @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
  suspend fun getAllProducts(): List<ProductEntity>

  @Query("SELECT * FROM products WHERE code = :code LIMIT 1")
  suspend fun findByCode(code: String): ProductEntity?

  @Query("SELECT * FROM products WHERE LOWER(name) = LOWER(:name) LIMIT 1")
  suspend fun findByName(name: String): ProductEntity?

  @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
  suspend fun findById(id: Long): ProductEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertProduct(product: ProductEntity): Long

  @Update
  suspend fun updateProduct(product: ProductEntity)

  @Delete
  suspend fun deleteProduct(product: ProductEntity)

  @Query("UPDATE products SET stockQty = MAX(0, stockQty - :qty) WHERE id = :productId")
  suspend fun decrementStock(productId: Long, qty: Int)

  @Query("UPDATE products SET stockQty = stockQty + :qty WHERE id = :productId")
  suspend fun incrementStock(productId: Long, qty: Int)
}

@Dao
interface SaleDao {
  @Transaction
  @Query("SELECT * FROM sales ORDER BY createdAtMillis DESC")
  fun observeSalesWithItems(): Flow<List<SaleWithItems>>

  @Transaction
  @Query("SELECT * FROM sales ORDER BY createdAtMillis DESC")
  suspend fun getAllSalesWithItems(): List<SaleWithItems>

  @Transaction
  @Query("SELECT * FROM sales WHERE id = :saleId LIMIT 1")
  suspend fun getSaleWithItemsById(saleId: Long): SaleWithItems?

  @Insert
  suspend fun insertSale(sale: SaleEntity): Long

  @Insert
  suspend fun insertSaleItems(items: List<SaleItemEntity>)

  @Query("DELETE FROM sales WHERE id = :saleId")
  suspend fun deleteSaleById(saleId: Long)
}

@Dao
interface CustomerDao {
  @Transaction
  @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
  fun observeCustomersWithTransactions(): Flow<List<CustomerWithTransactions>>

  @Transaction
  @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
  suspend fun getAllCustomersWithTransactions(): List<CustomerWithTransactions>

  @Query("SELECT * FROM customers WHERE LOWER(name) = LOWER(:name) LIMIT 1")
  suspend fun findByName(name: String): CustomerEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomer(customer: CustomerEntity): Long

  @Update
  suspend fun updateCustomer(customer: CustomerEntity)

  @Delete
  suspend fun deleteCustomer(customer: CustomerEntity)

  @Insert
  suspend fun insertDebtTransaction(tx: DebtTransactionEntity): Long

  @Query("DELETE FROM debt_transactions WHERE saleId = :saleId")
  suspend fun deleteDebtBySaleId(saleId: Long)
}

@Dao
interface ExpenseDao {
  @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC")
  fun observeExpenses(): Flow<List<ExpenseEntity>>

  @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC")
  suspend fun getAllExpenses(): List<ExpenseEntity>

  @Insert
  suspend fun insertExpense(expense: ExpenseEntity): Long

  @Delete
  suspend fun deleteExpense(expense: ExpenseEntity)
}
