package com.billlocket.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Mở rộng: migration 2 -> 3 adds the server cache tables and leaves personal data untouched. */
@RunWith(AndroidJUnit4::class)
class RemoteTablesMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BillLocketDatabase::class.java)

    @Test
    fun migration2To3AddsRemoteTablesAndKeepsTransactions() {
        helper.createDatabase(DB, 2).apply {
            execSQL("INSERT INTO accounts VALUES ('a', 'Ví', 'vi', 'CASH', 0, 'VND', 0, 0, 0, 0)")
            execSQL("INSERT INTO categories VALUES ('c', 'Ăn uống', 'an uong', 'EXPENSE', 0, NULL, 0, 0, 0, 0, 0)")
            execSQL(
                "INSERT INTO transactions (id, type, amount_minor, currency_code, category_id, account_id, note, occurred_at, " +
                    "local_date_epoch_day, zone_id, created_at, updated_at, deleted_at) VALUES ('t1', 'EXPENSE', 1000, 'VND', 'c', 'a', 'x', 0, 0, 'UTC', 0, 0, NULL)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB, 3, true, BillLocketDatabase.MIGRATION_2_3)

        db.execSQL(
            "INSERT INTO remote_friendships (id, status, direction, other_user_id, other_user_name, other_display_name, created_at, responded_at, updated_at) " +
                "VALUES ('f1', 'pending', 'incoming', 'u2', 'thy_01', 'Thy', 1, NULL, 2)",
        )
        db.execSQL("INSERT INTO sync_state (endpoint_key, etag, server_time, updated_at) VALUES ('friendships:incoming', 'W/\"v1-1-2\"', '2026-12-06T00:00:00Z', 3)")

        assertEquals(1, db.query("SELECT COUNT(*) FROM transactions").use { it.moveToFirst(); it.getInt(0) })
        assertEquals(1, db.query("SELECT COUNT(*) FROM remote_friendships").use { it.moveToFirst(); it.getInt(0) })
        assertEquals("W/\"v1-1-2\"", db.query("SELECT etag FROM sync_state").use { it.moveToFirst(); it.getString(0) })
    }

    private companion object {
        const val DB = "remote-migration-test.db"
    }
}
