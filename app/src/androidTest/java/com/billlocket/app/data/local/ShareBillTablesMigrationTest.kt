package com.billlocket.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Mở rộng W7: migration 3 -> 4 adds share bill + notification caches; friends cache and personal data survive. */
@RunWith(AndroidJUnit4::class)
class ShareBillTablesMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BillLocketDatabase::class.java)

    @Test
    fun migration3To4AddsShareBillAndNotificationTables() {
        helper.createDatabase(DB, 3).apply {
            execSQL("INSERT INTO accounts VALUES ('a', 'Ví', 'vi', 'CASH', 0, 'VND', 0, 0, 0, 0)")
            execSQL(
                "INSERT INTO remote_friendships (id, status, direction, other_user_id, other_user_name, other_display_name, created_at, responded_at, updated_at) " +
                    "VALUES ('f1', 'accepted', NULL, 'u2', 'thy_01', 'Thy', 1, 2, 3)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB, 4, true, BillLocketDatabase.MIGRATION_3_4)
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL(
            "INSERT INTO remote_share_bills (id, title, currency_code, total_amount_minor, split_mode, status, created_by_user_id, " +
                "created_by_user_name, created_by_display_name, client_transaction_id, created_at, updated_at) " +
                "VALUES ('b1', 'Lẩu', 'VND', 600000, 'equal', 'open', 'u1', 'me', 'Me', 't1', 1, 2)",
        )
        db.execSQL(
            "INSERT INTO remote_share_bill_participants (share_bill_id, user_id, user_name, display_name, share_amount_minor, paid_status, " +
                "claimed_paid_at, confirmed_at, sort_order) VALUES ('b1', 'u2', 'thy_01', 'Thy', 300000, 'unpaid', NULL, NULL, 0)",
        )
        db.execSQL(
            "INSERT INTO remote_notifications (id, type, entity_id, title, body, created_at, read_at) " +
                "VALUES ('n1', 'bill_added', 'b1', 't', 'b', 5, NULL)",
        )

        fun count(table: String) = db.query("SELECT COUNT(*) FROM $table").use { it.moveToFirst(); it.getInt(0) }
        assertEquals(1, count("accounts"))
        assertEquals(1, count("remote_friendships"))
        assertEquals(1, count("remote_notifications"))
        db.execSQL("DELETE FROM remote_share_bills WHERE id = 'b1'")
        assertEquals(0, count("remote_share_bill_participants"))
    }

    private companion object {
        const val DB = "sharebill-migration-test.db"
    }
}
