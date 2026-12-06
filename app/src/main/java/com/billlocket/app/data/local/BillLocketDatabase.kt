package com.billlocket.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.billlocket.app.data.local.dao.AccountDao
import com.billlocket.app.data.local.dao.BudgetDao
import com.billlocket.app.data.local.dao.CategoryDao
import com.billlocket.app.data.local.dao.ProjectionDao
import com.billlocket.app.data.local.dao.RemoteDao
import com.billlocket.app.data.local.dao.TransactionDao
import com.billlocket.app.data.local.dao.TransferDao
import com.billlocket.app.data.local.entity.AccountEntity
import com.billlocket.app.data.local.entity.BudgetEntity
import com.billlocket.app.data.local.entity.BudgetThresholdEventEntity
import com.billlocket.app.data.local.entity.CategoryEntity
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.data.local.entity.SyncStateEntity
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
        RemoteFriendshipEntity::class,
        SyncStateEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class BillLocketDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    abstract fun categoryDao(): CategoryDao

    abstract fun transactionDao(): TransactionDao

    abstract fun transferDao(): TransferDao

    abstract fun budgetDao(): BudgetDao

    abstract fun projectionDao(): ProjectionDao

    abstract fun remoteDao(): RemoteDao

    companion object {
        const val NAME = "billlocket.db"
        const val SCHEMA_VERSION = 3

        /**
         * 1 -> 2 (O3, docs/04-do-luong/21): no schema change; re-indexes `transaction_search` with folded text
         * (see [SearchText]) so search is case- and Vietnamese-diacritic-insensitive.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) = SearchText.rebuildIndex(db)
        }

        /** 2 -> 3 (mở rộng): server cache tables for friends + per-endpoint sync state. Personal data untouched. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `remote_friendships` (`id` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                        "`direction` TEXT, `other_user_id` TEXT NOT NULL, `other_user_name` TEXT NOT NULL, " +
                        "`other_display_name` TEXT NOT NULL, `created_at` INTEGER NOT NULL, `responded_at` INTEGER, " +
                        "`updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_remote_friendships_status_direction_updated_at` " +
                        "ON `remote_friendships` (`status`, `direction`, `updated_at`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sync_state` (`endpoint_key` TEXT NOT NULL, `etag` TEXT, " +
                        "`server_time` TEXT, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`endpoint_key`))",
                )
            }
        }

        val MIGRATIONS = arrayOf<Migration>(MIGRATION_1_2, MIGRATION_2_3)
    }
}
