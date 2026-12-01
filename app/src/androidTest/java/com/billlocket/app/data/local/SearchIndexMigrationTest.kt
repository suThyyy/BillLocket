package com.billlocket.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** O3 (docs/04-do-luong/21): migration 1 -> 2 re-indexes existing notes so diacritic-free search finds them. */
@RunWith(AndroidJUnit4::class)
class SearchIndexMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BillLocketDatabase::class.java)

    @Test
    fun migration1To2RebuildsSearchIndexWithFoldedText() {
        helper.createDatabase(DB, 1).apply {
            execSQL("INSERT INTO accounts VALUES ('a', 'Ví', 'vi', 'CASH', 0, 'VND', 0, 0, 0, 0)")
            execSQL("INSERT INTO categories VALUES ('c', 'Ăn uống', 'an uong', 'EXPENSE', 0, NULL, 0, 0, 0, 0, 0)")
            listOf("t1" to "Cà phê sáng", "t2" to "Đổ xăng", "t3" to null).forEachIndexed { i, (id, note) ->
                execSQL(
                    "INSERT INTO transactions (id, type, amount_minor, currency_code, category_id, account_id, note, occurred_at, " +
                        "local_date_epoch_day, zone_id, created_at, updated_at, deleted_at) VALUES (?, 'EXPENSE', 1000, 'VND', 'c', 'a', ?, ?, 0, 'UTC', 0, 0, NULL)",
                    arrayOf<Any?>(id, note, i.toLong()),
                )
                // v1 wrote the raw note into the index.
                execSQL("INSERT INTO transaction_search (transaction_id, note) VALUES (?, ?)", arrayOf<Any?>(id, note.orEmpty()))
            }
            close()
        }

        val db = helper.runMigrationsAndValidate(DB, 2, true, BillLocketDatabase.MIGRATION_1_2)

        fun match(query: String) = db.query(
            "SELECT transaction_id FROM transaction_search WHERE transaction_search MATCH ? ORDER BY transaction_id",
            arrayOf(SearchText.matchQuery(query)),
        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

        assertEquals(listOf("t1"), match("ca phe"))
        assertEquals(listOf("t1"), match("CÀ PHÊ"))
        assertEquals(listOf("t2"), match("do xang"))
        assertEquals(3, db.query("SELECT COUNT(*) FROM transaction_search").use { it.moveToFirst(); it.getInt(0) })
    }

    private companion object {
        const val DB = "search-migration-test.db"
    }
}
