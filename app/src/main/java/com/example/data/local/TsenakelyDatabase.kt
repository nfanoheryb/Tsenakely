package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProductEntity::class,
        CustomerEntity::class,
        CreditEntryEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        ExpenseEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TsenakelyDatabase : RoomDatabase() {
    abstract fun tsenakelyDao(): TsenakelyDao

    companion object {
        @Volatile
        private var INSTANCE: TsenakelyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN qrCode TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): TsenakelyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TsenakelyDatabase::class.java,
                    "tsenakely_shop.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
