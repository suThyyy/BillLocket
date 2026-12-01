package com.billlocket.app.perf

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import com.billlocket.app.data.local.BillLocketDatabase
import com.billlocket.app.data.local.DatabaseInitializer
import com.billlocket.app.data.repository.SettingsRepositoryImpl
import com.billlocket.app.data.repository.TransactionRepositoryImpl
import com.billlocket.app.domain.model.AccountId
import com.billlocket.app.domain.model.AccountRef
import com.billlocket.app.domain.model.AccountType
import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.domain.model.CategoryRef
import com.billlocket.app.domain.model.CreateTransactionCommand
import com.billlocket.app.domain.model.CurrencyCode
import com.billlocket.app.domain.model.DateRange
import com.billlocket.app.domain.model.InstantAtZone
import com.billlocket.app.domain.model.Money
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.domain.model.WidgetSelection
import com.billlocket.app.domain.model.PageRequest
import com.billlocket.app.domain.model.TransactionFilter
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.locale.AppLocaleControllerImpl
import com.billlocket.app.locale.FinancialNameLocalizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

/**
 * S8 in docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md: repository/DAO timing without UI, on an in-memory DB.
 *
 * Opt-in (skipped otherwise):
 * ```
 * ./gradlew :app:connectedDebugAndroidTest \
 *   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.RepositoryQueryTimingTest \
 *   -Pandroid.testInstrumentationRunnerArguments.perfTiming=true \
 *   -Pandroid.testInstrumentationRunnerArguments.perfSizes=1000,10000,50000
 * ```
 * Results: logcat tag `PerfTiming` and
 * `/sdcard/Android/data/com.billlocket.app/files/perf/repository_timing.csv` (adb pull).
 *
 * Debug build => absolute numbers are higher than release; use it for *relative* before/after and
 * growth-with-N comparisons. Startup/frame numbers come from :macrobenchmark instead.
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class RepositoryQueryTimingTest {
    private val args = InstrumentationRegistry.getArguments()

    @Test
    fun measure() = runBlocking {
        assumeTrue("pass perfTiming=true to run", args.getString("perfTiming") == "true")
        val sizes = (args.getString("perfSizes") ?: "1000,10000").split(',').map { it.trim().toInt() }
        val query = args.getString("perfQuery") ?: "cafe"
        val rows = mutableListOf<String>()
        rows += "count,operation,median_ms,p90_ms,min_ms,result_size"

        for (count in sizes) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val database = Room.inMemoryDatabaseBuilder(context, BillLocketDatabase::class.java)
                .addCallback(DatabaseInitializer.callback)
                .build()
            try {
                val db = database.openHelper.writableDatabase
                val seeded = PerfDatasetGenerator(filesDir = null).seed(db, PerfSeedSpec(count = count))
                Log.i(TAG, "seeded $seeded")

                val prefs = context.getSharedPreferences("perf-timing-${System.nanoTime()}", Context.MODE_PRIVATE)
                val names = FinancialNameLocalizer(context, AppLocaleControllerImpl(context))
                val settings = SettingsRepositoryImpl(prefs, database.projectionDao())
                val repository = TransactionRepositoryImpl(
                    database.transactionDao(), database.accountDao(), database.categoryDao(), database.projectionDao(),
                    settings, { UUID.randomUUID().toString() }, { System.currentTimeMillis() }, names,
                )
                val dao = database.transactionDao()
                val today = LocalDate.now()
                val month = DateRange(today.withDayOfMonth(1).toEpochDay(), today.withDayOfMonth(today.lengthOfMonth()).toEpochDay())

                fun record(operation: String, result: Pair<List<Double>, Int>) {
                    val sorted = result.first.sorted()
                    val line = "$count,$operation,%.2f,%.2f,%.2f,${result.second}".format(
                        Locale.US,
                        sorted[sorted.size / 2], sorted[((sorted.size - 1) * 0.9).toInt()], sorted.first(),
                    )
                    Log.i(TAG, line)
                    rows += line
                }

                // --- page() in both modes: [old] = legacy in-memory, [new] = O1 SQL (PerfFlags) ---
                val pageCases = listOf(
                    "all,50" to (TransactionFilter() to PageRequest(50)),
                    "search,200" to (TransactionFilter(noteQuery = query) to PageRequest(PageRequest.MAX_LIMIT)),
                    "day,200" to (TransactionFilter(range = DateRange(today.toEpochDay(), today.toEpochDay())) to PageRequest(PageRequest.MAX_LIMIT)),
                    "month-recent,5" to (TransactionFilter(range = month) to PageRequest(5)),
                    // O3: rare and absent words are the worst case for LIKE (must scan to the end).
                    "search-rare,200" to (TransactionFilter(noteQuery = "netflix") to PageRequest(PageRequest.MAX_LIMIT)),
                    "search-none,200" to (TransactionFilter(noteQuery = "xyzabc") to PageRequest(PageRequest.MAX_LIMIT)),
                )
                // old = legacy in-memory; sql = O1 (LIKE for notes); fts = O1 + O3.
                for ((tag, optimized, fts) in listOf(Triple("old", false, false), Triple("sql", true, false), Triple("fts", true, true))) {
                    PerfFlags.setOptimizedQueries(context, optimized)
                    PerfFlags.setFtsSearch(context, fts)
                    for ((name, case) in pageCases) {
                        // Non-search cases are identical in sql/fts modes; measure them once.
                        if (tag == "fts" && case.first.noteQuery == null) continue
                        record("repo.page($name)[$tag]", time { (repository.page(case.first, case.second) as Outcome.Success).value.items.size })
                    }
                }
                PerfFlags.setOptimizedQueries(context, true)
                PerfFlags.setFtsSearch(context, true)
                // O4: calendar month + widget queries, legacy vs SQL aggregation / LIMIT-friendly plans.
                for (sql in listOf(false, true)) {
                    PerfFlags.setSqlAggregation(context, sql)
                    val tag = if (sql) "new" else "old"
                    record("repo.observeCalendar(month)[$tag]", time { repository.observeCalendar(month).first().size })
                }
                // Cashew #1090 pattern: one write, then the Home calendar, Home recent list and widget re-query.
                val account = requireNotNull(database.accountDao().findById(DatabaseInitializer.INITIAL_ACCOUNT_ID))
                val category = requireNotNull(database.categoryDao().findById(DatabaseInitializer.FOOD_CATEGORY_ID))
                val todayEpochDay = today.toEpochDay()
                fun command() = CreateTransactionCommand(
                    TransactionType.EXPENSE,
                    Money(35_000, CurrencyCode.of(account.currencyCode)),
                    CategoryRef(CategoryId(category.id), TransactionType.valueOf(category.transactionType), true),
                    AccountRef(AccountId(account.id), AccountType.valueOf(account.type), true, CurrencyCode.of(account.currencyCode)),
                    "cà phê sáng",
                    InstantAtZone(System.currentTimeMillis(), todayEpochDay, java.time.ZoneId.systemDefault().id),
                    emptyList(),
                )
                for ((tag, on) in listOf("old" to false, "new" to true)) {
                    PerfFlags.setOptimizedQueries(context, on)
                    PerfFlags.setSqlAggregation(context, on)
                    record("save.create[$tag]", time { if (repository.create(command()) is Outcome.Success) 1 else 0 })
                    record("save.createAndRefresh[$tag]", time {
                        check(repository.create(command()) is Outcome.Success)
                        val calendar = step("calendar[$tag]") { repository.observeCalendar(month).first().size }
                        val day = step("dayList[$tag]") {
                            (repository.page(TransactionFilter(range = DateRange(todayEpochDay, todayEpochDay)), PageRequest(PageRequest.MAX_LIMIT)) as Outcome.Success).value.items.size
                        }
                        val widget = step("widget[$tag]") { if (repository.observeWidgetPhoto(WidgetSelection()).first() != null) 1 else 0 }
                        calendar + day + widget
                    })
                }
                PerfFlags.setOptimizedQueries(context, true)
                PerfFlags.setSqlAggregation(context, true)
                val projections = database.projectionDao()
                val now = System.currentTimeMillis()
                record("widget.candidates(15)[old]", time { projections.widgetCandidates(15).size })
                record("widget.candidates(15)[new]", time { projections.widgetCandidatesFast(15).size })
                record("widget.latestFallback[old]", time {
                    dao.observeCalendarRange(0L, today.toEpochDay()).first().count { it.transaction.occurredAt <= now }.coerceAtMost(1)
                })
                record("widget.latestFallback[new]", time { if (dao.latestActiveAtOrBefore(now) != null) 1 else 0 })
                record("repo.widgetPhotoCandidates(10)", time { repository.widgetPhotoCandidates(10).size })
                record("dao.listActive", time { dao.listActive().size })
                record("dao.observeActive.first", time { dao.observeActive().first().size })

                // --- Existing but unused SQL paths (reference for O1/O2) ---
                record("dao.pageFiltered(50)[sql]", time { dao.pageFiltered(null, null, null, null, null, null, null, 50).size })
                record("dao.search(fts,200)[sql]", time { dao.search("$query*", PageRequest.MAX_LIMIT).size })

                // Rough heap cost of materialising every row (H1).
                val runtime = Runtime.getRuntime()
                System.gc(); Thread.sleep(200)
                val before = runtime.totalMemory() - runtime.freeMemory()
                val all = dao.listActive()
                val after = runtime.totalMemory() - runtime.freeMemory()
                val line = "$count,heap.listActive_kb,${(after - before) / 1024},,,${all.size}"
                Log.i(TAG, line)
                rows += line
            } finally {
                database.close()
            }
        }

        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "perf").apply { mkdirs() }
        val out = File(dir, "repository_timing.csv")
        out.writeText(rows.joinToString("\n"))
        Log.i(TAG, "wrote ${out.absolutePath}")
        assertTrue(out.length() > 0)
    }

    private suspend fun step(name: String, block: suspend () -> Int): Int =
        withTimeoutOrNull(STEP_TIMEOUT_MS) { block() } ?: error("PerfTiming step $name timed out after ${STEP_TIMEOUT_MS / 1000}s")

    /** 2 warm-up runs, then [RUNS] timed runs. Returns (millis per run, last result size). */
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

    private companion object {
        const val TAG = "PerfTiming"
        const val WARMUP = 2
        const val RUNS = 7
        const val STEP_TIMEOUT_MS = 30_000L
    }
}
