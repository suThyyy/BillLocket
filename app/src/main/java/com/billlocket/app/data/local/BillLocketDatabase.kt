package com.billlocket.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.billlocket.app.data.local.dao.AccountDao
import com.billlocket.app.data.local.dao.BudgetDao
import com.billlocket.app.data.local.dao.CategoryDao
import com.billlocket.app.data.local.dao.ProjectionDao
import com.billlocket.app.data.local.dao.TransactionDao
import com.billlocket.app.data.local.dao.TransferDao
import com.billlocket.app.data.local.entity.AccountEntity
import com.billlocket.app.data.local.entity.BudgetEntity
import com.billlocket.app.data.local.entity.BudgetThresholdEventEntity
import com.billlocket.app.data.local.entity.CategoryEntity
import com.billlocket.app.data.local.entity.TransactionEntity
import com.billlocket.app.data.local.entity.TransactionImageEntity
import com.billlocket.app.data.local.entity.TransactionSearchEntity
import com.billlocket.app.data.local.entity.TransferEntity

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        TransactionImageEntity::class,
        TransferEntity::class,
        BudgetEntity::class,
        BudgetThresholdEventEntity::class,
        TransactionSearchEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class BillLocketDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    abstract fun categoryDao(): CategoryDao

    abstract fun transactionDao(): TransactionDao

    abstract fun transferDao(): TransferDao

    abstract fun budgetDao(): BudgetDao

    abstract fun projectionDao(): ProjectionDao

    companion object {
        const val NAME = "billlocket.db"
        const val SCHEMA_VERSION = 2

        /**
         * 1 -> 2 (O3, docs/04-do-luong/21): no schema change; re-indexes `transaction_search` with folded text
         * (see [SearchText]) so search is case- and Vietnamese-diacritic-insensitive.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) = SearchText.rebuildIndex(db)
        }

        val MIGRATIONS = arrayOf<Migration>(MIGRATION_1_2)
    }
}
