package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    ProductEntity::class,
    SaleEntity::class,
    SaleItemEntity::class,
    CustomerEntity::class,
    DebtTransactionEntity::class,
    ExpenseEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class TsenakelyDatabase : RoomDatabase() {
  abstract fun productDao(): ProductDao

  abstract fun saleDao(): SaleDao

  abstract fun customerDao(): CustomerDao

  abstract fun expenseDao(): ExpenseDao

  companion object {
    @Volatile private var instance: TsenakelyDatabase? = null

    fun getInstance(context: Context): TsenakelyDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                TsenakelyDatabase::class.java,
                "tsenakely.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
    }
  }
}
