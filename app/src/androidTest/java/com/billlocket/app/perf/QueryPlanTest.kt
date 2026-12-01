package com.billlocket.app.perf

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteProgram
import androidx.sqlite.db.SupportSQLiteQuery
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import com.billlocket.app.data.local.BillLocketDatabase
import com.billlocket.app.data.local.DatabaseInitializer
import com.billlocket.app.data.repository.TransactionPageQuery
import com.billlocket.app.domain.model.DateRange
import com.billlocket.app.domain.model.PageCursor
import com.billlocket.app.domain.model.PageRequest
import com.billlocket.app.domain.model.TransactionFilter
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * EXPLAIN QUERY PLAN evidence + N7 thumbnail subquery evaluation (docs/04-do-luong/21, docs/01-bao-cao/BAO-CAO.md).
 *
 * Run on device/emulator:
 * ```
 * ./gradlew :app:connectedDebugAndroidTest \
 *   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.QueryPlanTest
 * adb logcat -d -v raw PerfQueryPlan:I '*:S'
 * ```
 * Optional sizes override for N7: `-Pandroid.testInstrumentationRunnerArguments.perfSizes=10000,50000`
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class QueryPlanTest {
    private val args = InstrumentationRegistry.getArguments()

    @Test
    fun dumpExplainQueryPlans() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, BillLocketDatabase::class.java)
            .addCallback(DatabaseInitializer.callback)
            .build()
        try {
            val db = database.openHelper.writableDatabase
            val seeded = PerfDatasetGenerator(filesDir = null).seed(db, PerfSeedSpec(count = 10_000))
            db.execSQL("UPDATE transactions SET deleted_at = 1 WHERE rowid % 37 = 0")
            Log.i(TAG, "=== EXPLAIN QUERY PLAN (seeded=${seeded.transactions} tx, ${seeded.images} images) ===")

            val today = LocalDate.now()
            val todayEpoch = today.toEpochDay()
            val monthStart = today.withDayOfMonth(1).toEpochDay()
            val monthEnd = today.withDayOfMonth(today.lengthOfMonth()).toEpochDay()
            val now = System.currentTimeMillis()
            val sampleTxId = db.query("SELECT id FROM transactions WHERE deleted_at IS NULL LIMIT 1").use {
                if (it.moveToFirst()) it.getString(0) else "00000000-0000-4000-8000-000000000001"
            }

            // 1. Legacy listActive
            logPlan(
                db,
                "legacy_listActive",
                "SELECT * FROM transactions WHERE deleted_at IS NULL ORDER BY occurred_at DESC, id DESC",
            )

            // 2. New page() variants via TransactionPageQuery.build
            val pageAll = TransactionPageQuery.build(TransactionFilter(), PageRequest(50), useFts = true)
            val pageAllPlan = logPlan(db, "page_new_all", pageAll)
            assertTrue(
                "page_new_all must use index_transactions_occurred_at_id without TEMP B-TREE",
                pageAllPlan.any { it.contains("index_transactions_occurred_at_id", ignoreCase = true) } &&
                    pageAllPlan.none { it.contains("USE TEMP B-TREE", ignoreCase = true) },
            )

            logPlan(db, "page_new_all_without_thumbnail", stripThumbnailSubquery(pageAll))

            val pageKeyset = TransactionPageQuery.build(
                TransactionFilter(),
                PageRequest(50, PageCursor(now - 60_000L, sampleTxId)),
                useFts = true,
            )
            logPlan(db, "page_new_all_keyset_p2", pageKeyset)

            val pageFts = TransactionPageQuery.build(
                TransactionFilter(noteQuery = "cafe"),
                PageRequest(PageRequest.MAX_LIMIT),
                useFts = true,
            )
            logPlan(db, "page_new_search_fts", pageFts)

            val pageLike = TransactionPageQuery.build(
                TransactionFilter(noteQuery = "cafe"),
                PageRequest(PageRequest.MAX_LIMIT),
                useFts = false,
            )
            logPlan(db, "page_new_search_like", pageLike)

            val pageDay = TransactionPageQuery.build(
                TransactionFilter(range = DateRange(todayEpoch, todayEpoch)),
                PageRequest(PageRequest.MAX_LIMIT),
                useFts = true,
            )
            logPlan(db, "page_new_day", pageDay)

            // 3. Calendar SQL (totals + thumbnails)
            logPlan(
                db,
                "calendar_sql_totals",
                """
                SELECT t.local_date_epoch_day,
                  SUM(CASE WHEN t.type = 'INCOME' THEN t.amount_minor ELSE 0 END) AS income_minor,
                  SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount_minor ELSE 0 END) AS expense_minor,
                  COUNT(*) AS transaction_count
                FROM transactions t
                WHERE t.deleted_at IS NULL
                  AND t.local_date_epoch_day BETWEEN ? AND ?
                  AND (? IS NULL OR t.type = ?)
                  AND (? IS NULL OR t.account_id = ?)
                  AND (? IS NULL OR t.category_id = ?)
                GROUP BY t.local_date_epoch_day
                ORDER BY t.local_date_epoch_day
                """.trimIndent(),
                arrayOf(monthStart, monthEnd, null, null, null, null, null, null),
            )
            logPlan(
                db,
                "calendar_sql_thumbnails",
                """
                SELECT t.local_date_epoch_day, i.content_uri
                FROM transactions t JOIN transaction_images i ON i.transaction_id = t.id
                WHERE t.deleted_at IS NULL
                  AND t.local_date_epoch_day BETWEEN ? AND ?
                  AND (? IS NULL OR t.type = ?)
                  AND (? IS NULL OR t.account_id = ?)
                  AND (? IS NULL OR t.category_id = ?)
                ORDER BY t.local_date_epoch_day, i.position, t.occurred_at DESC, t.id DESC, i.id
                """.trimIndent(),
                arrayOf(monthStart, monthEnd, null, null, null, null, null, null),
            )

            // 4. Widget queries (old vs. new)
            logPlan(
                db,
                "widget_old_candidates",
                """
                SELECT t.id AS transaction_id, i.id AS image_id, i.content_uri, t.occurred_at,
                  t.amount_minor, t.currency_code, c.name AS category_name
                FROM transactions t JOIN transaction_images i ON i.transaction_id = t.id
                  JOIN categories c ON c.id = t.category_id
                WHERE t.deleted_at IS NULL
                ORDER BY t.occurred_at DESC, t.id DESC, i.position, i.id
                LIMIT ?
                """.trimIndent(),
                arrayOf(15),
            )
            logPlan(
                db,
                "widget_new_photo_latest",
                """
                SELECT t.id AS transaction_id, i.id AS image_id, i.content_uri, t.occurred_at,
                  t.amount_minor, t.currency_code, t.category_id, c.name AS category_name
                FROM transactions t
                CROSS JOIN transaction_images i ON i.transaction_id = t.id
                CROSS JOIN categories c ON c.id = t.category_id
                WHERE +t.deleted_at IS NULL AND t.occurred_at <= ?
                ORDER BY t.occurred_at DESC, t.id DESC, i.position ASC
                LIMIT ?
                """.trimIndent(),
                arrayOf(now, 1),
            )
            logPlan(
                db,
                "widget_new_photo_by_id",
                """
                SELECT t.id AS transaction_id, i.id AS image_id, i.content_uri, t.occurred_at,
                  t.amount_minor, t.currency_code, t.category_id, c.name AS category_name
                FROM transactions t
                CROSS JOIN transaction_images i ON i.transaction_id = t.id
                CROSS JOIN categories c ON c.id = t.category_id
                WHERE t.id = ? AND t.deleted_at IS NULL AND t.occurred_at <= ?
                ORDER BY i.position ASC
                LIMIT 1
                """.trimIndent(),
                arrayOf(sampleTxId, now),
            )
            logPlan(
                db,
                "widget_new_trigger",
                """
                SELECT COALESCE((SELECT MAX(rowid) FROM transactions), 0)
                  + COALESCE((SELECT MAX(rowid) FROM transaction_images), 0)
                  + COALESCE((SELECT MAX(rowid) FROM categories), 0)
                """.trimIndent(),
            )
            logPlan(
                db,
                "widget_new_latest_fallback",
                """
                SELECT * FROM transactions t
                WHERE +t.deleted_at IS NULL AND t.occurred_at <= ?
                ORDER BY t.occurred_at DESC, t.id DESC
                LIMIT 1
                """.trimIndent(),
                arrayOf(now),
            )

            // 5. Map queries (new range + new unbounded)
            logPlan(
                db,
                "map_new_in_range",
                """
                SELECT i.id AS image_id, t.id AS transaction_id, i.content_uri,
                  i.latitude, i.longitude, i.accuracy_meters, i.place_name,
                  i.location_source, i.location_confirmed_at,
                  t.amount_minor, t.currency_code, t.category_id,
                  t.occurred_at, t.local_date_epoch_day, t.zone_id, t.note
                FROM transactions t
                JOIN transaction_images i ON i.transaction_id = t.id
                WHERE t.deleted_at IS NULL
                  AND t.local_date_epoch_day BETWEEN ? AND ?
                  AND i.latitude IS NOT NULL
                  AND (? IS NULL OR t.type = ?)
                  AND (? IS NULL OR t.account_id = ?)
                  AND (? IS NULL OR t.category_id = ?)
                ORDER BY t.occurred_at DESC, t.id DESC, i.position ASC, i.id ASC
                """.trimIndent(),
                arrayOf(monthStart, monthEnd, null, null, null, null, null, null),
            )
            logPlan(
                db,
                "map_new_all",
                """
                SELECT i.id AS image_id, t.id AS transaction_id, i.content_uri,
                  i.latitude, i.longitude, i.accuracy_meters, i.place_name,
                  i.location_source, i.location_confirmed_at,
                  t.amount_minor, t.currency_code, t.category_id,
                  t.occurred_at, t.local_date_epoch_day, t.zone_id, t.note
                FROM transaction_images i
                JOIN transactions t ON t.id = i.transaction_id
                WHERE i.latitude IS NOT NULL
                  AND t.deleted_at IS NULL
                  AND (? IS NULL OR t.type = ?)
                  AND (? IS NULL OR t.account_id = ?)
                  AND (? IS NULL OR t.category_id = ?)
                ORDER BY t.occurred_at DESC, t.id DESC, i.position ASC, i.id ASC
                """.trimIndent(),
                arrayOf(null, null, null, null, null, null),
            )

            // 6. Representative thumbnail subquery standalone
            val thumbPlan = logPlan(
                db,
                "thumbnail_subquery",
                """
                SELECT i.content_uri FROM transaction_images i
                WHERE i.transaction_id = ?
                ORDER BY i.position, i.id
                LIMIT 1
                """.trimIndent(),
                arrayOf(sampleTxId),
            )
            assertTrue(
                "thumbnail subquery must seek index_transaction_images_transaction_id_position",
                thumbPlan.any { it.contains("index_transaction_images_transaction_id_position", ignoreCase = true) },
            )
        } finally {
            database.close()
        }
    }

    /**
     * N7 evaluation: measures page query latency WITH vs. WITHOUT the correlated thumbnail
     * subquery at 10k and 50k transactions (no schema change).
     */
    @Test
    fun benchmarkThumbnailSubqueryN7() = runBlocking {
        val sizes = (args.getString("perfSizes") ?: "10000,50000")
            .split(',')
            .map { it.trim().toInt() }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val today = LocalDate.now()
        val month = DateRange(
            today.withDayOfMonth(1).toEpochDay(),
            today.withDayOfMonth(today.lengthOfMonth()).toEpochDay(),
        )
        val cases = listOf(
            "page(all,50)" to (TransactionFilter() to PageRequest(50)),
            "page(all,200)" to (TransactionFilter() to PageRequest(PageRequest.MAX_LIMIT)),
            "page(search_fts,200)" to (TransactionFilter(noteQuery = "cafe") to PageRequest(PageRequest.MAX_LIMIT)),
            "page(month,200)" to (TransactionFilter(range = month) to PageRequest(PageRequest.MAX_LIMIT)),
        )

        Log.i(TAG, "=== N7 THUMBNAIL SUBQUERY BENCHMARK ===")
        Log.i(TAG, "n7_header,count,case,with_median_ms,with_p90_ms,without_median_ms,without_p90_ms,delta_ms,overhead_pct,rows")

        for (count in sizes) {
            val database = Room.inMemoryDatabaseBuilder(context, BillLocketDatabase::class.java)
                .addCallback(DatabaseInitializer.callback)
                .build()
            try {
                val db = database.openHelper.writableDatabase
                val seeded = PerfDatasetGenerator(filesDir = null).seed(db, PerfSeedSpec(count = count))
                Log.i(TAG, "n7_seeded,count=${seeded.transactions},images=${seeded.images}")
                val dao = database.transactionDao()

                for ((name, pair) in cases) {
                    val withQuery = TransactionPageQuery.build(pair.first, pair.second, useFts = true)
                    val withoutQuery = stripThumbnailSubquery(withQuery)
                    assertNotEquals("thumbnail subquery regex must match", withQuery.sql, withoutQuery.sql)

                    val (withSamples, rows) = time { dao.pageRows(withQuery).size }
                    val (withoutSamples, rowsWithout) = time { dao.pageRows(withoutQuery).size }
                    assertTrue(rows == rowsWithout)

                    val withSorted = withSamples.sorted()
                    val withoutSorted = withoutSamples.sorted()
                    val withMed = withSorted[withSorted.size / 2]
                    val withP90 = withSorted[((withSorted.size - 1) * 0.9).toInt()]
                    val withoutMed = withoutSorted[withoutSorted.size / 2]
                    val withoutP90 = withoutSorted[((withoutSorted.size - 1) * 0.9).toInt()]
                    val delta = withMed - withoutMed
                    val overheadPct = if (withMed > 0.0) (delta / withMed) * 100.0 else 0.0

                    val line = String.format(
                        Locale.US,
                        "n7_row,%d,%s,%.3f,%.3f,%.3f,%.3f,%.3f,%.1f%%,%d",
                        count,
                        name,
                        withMed,
                        withP90,
                        withoutMed,
                        withoutP90,
                        delta,
                        overheadPct,
                        rows,
                    )
                    Log.i(TAG, line)
                    Log.i(TIMING_TAG, line)
                }
            } finally {
                database.close()
            }
        }
    }

    private fun logPlan(
        db: SupportSQLiteDatabase,
        name: String,
        sql: String,
        bindArgs: Array<Any?> = emptyArray(),
    ): List<String> {
        val lines = mutableListOf<String>()
        db.query("EXPLAIN QUERY PLAN $sql", bindArgs).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getInt(0)
                val parent = cursor.getInt(1)
                val detail = cursor.getString(3)
                lines += "[$id->$parent] $detail"
            }
        }
        emitPlan(name, sql, lines)
        return lines
    }

    private fun logPlan(db: SupportSQLiteDatabase, name: String, query: SupportSQLiteQuery): List<String> {
        val lines = mutableListOf<String>()
        db.query(ExplainQuery(query)).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getInt(0)
                val parent = cursor.getInt(1)
                val detail = cursor.getString(3)
                lines += "[$id->$parent] $detail"
            }
        }
        emitPlan(name, query.sql, lines)
        return lines
    }

    private fun emitPlan(name: String, sql: String, lines: List<String>) {
        assertTrue("EXPLAIN QUERY PLAN for $name must not be empty", lines.isNotEmpty())
        val compactSql = sql.replace(Regex("\\s+"), " ").trim()
        Log.i(TAG, "--- $name ---")
        Log.i(TAG, "SQL: $compactSql")
        lines.forEach { Log.i(TAG, "  $it") }
    }

    private fun stripThumbnailSubquery(query: SupportSQLiteQuery): SupportSQLiteQuery {
        val stripped = THUMBNAIL_SUBQUERY_REGEX.replace(query.sql, "NULL AS thumbnail_uri")
        return RewrittenQuery(stripped, query)
    }

    private suspend fun time(block: suspend () -> Int): Pair<List<Double>, Int> {
        var size = 0
        repeat(WARMUP) { size = block() }
        val samples = (1..RUNS).map {
            val start = System.nanoTime()
            size = block()
            (System.nanoTime() - start) / 1_000_000.0
        }
        return samples to size
    }

    private class ExplainQuery(private val delegate: SupportSQLiteQuery) : SupportSQLiteQuery {
        override val sql: String get() = "EXPLAIN QUERY PLAN ${delegate.sql}"
        override val argCount: Int get() = delegate.argCount
        override fun bindTo(statement: SupportSQLiteProgram) = delegate.bindTo(statement)
    }

    private class RewrittenQuery(
        override val sql: String,
        private val delegate: SupportSQLiteQuery,
    ) : SupportSQLiteQuery {
        override val argCount: Int get() = delegate.argCount
        override fun bindTo(statement: SupportSQLiteProgram) = delegate.bindTo(statement)
    }

    private companion object {
        const val TAG = "PerfQueryPlan"
        const val TIMING_TAG = "PerfTiming"
        const val WARMUP = 2
        const val RUNS = 15
        val THUMBNAIL_SUBQUERY_REGEX = Regex(
            """\(\s*SELECT\s+i\.content_uri\s+FROM\s+transaction_images\s+i.*?LIMIT\s+1\s*\)\s+AS\s+thumbnail_uri""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
    }
}
