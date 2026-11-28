package com.billlocket.app.perf

import android.content.Context
import android.util.Log
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import com.billlocket.app.data.local.BillLocketDatabase
import com.billlocket.app.data.local.DatabaseInitializer
import com.billlocket.app.data.repository.SettingsRepositoryImpl
import com.billlocket.app.data.repository.TransactionRepositoryImpl
import com.billlocket.app.domain.model.PageCursor
import com.billlocket.app.domain.model.TransactionFilter
import com.billlocket.app.domain.model.TransactionSummary
import com.billlocket.app.feature.transaction.search.TransactionPagingSource
import com.billlocket.app.locale.AppLocaleControllerImpl
import com.billlocket.app.locale.FinancialNameLocalizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/**
 * Nhóm 1 (Paging 3 + keyset): cost of each Search page and heap after N pages, on an in-memory DB.
 * Page k must cost about the same as page 1 (keyset, no OFFSET scan).
 *
 * Opt-in (skipped otherwise):
 * ```
 * ./gradlew :app:connectedDebugAndroidTest \
 *   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.SearchPagingTimingTest \
 *   -Pandroid.testInstrumentationRunnerArguments.perfTiming=true \
 *   -Pandroid.testInstrumentationRunnerArguments.perfSizes=10000,50000 \
 *   -Pandroid.testInstrumentationRunnerArguments.perfPages=40
 * ```
 * Results: logcat tag `PerfPaging` and `/sdcard/Android/data/com.billlocket.app/files/perf/search_paging.csv`.
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class SearchPagingTimingTest {
    private val args = InstrumentationRegistry.getArguments()

    @Test
    fun measure() = runBlocking {
        assumeTrue("pass perfTiming=true to run", args.getString("perfTiming") == "true")
        val sizes = (args.getString("perfSizes") ?: "10000").split(',').map { it.trim().toInt() }
        val maxPages = args.getString("perfPages")?.toInt() ?: 20
        val query = args.getString("perfQuery") ?: "cafe"
        val rows = mutableListOf("count,filter,page,page_ms,rows_total,heap_kb")
        val context = ApplicationProvider.getApplicationContext<Context>()

        for (count in sizes) {
            val database = Room.inMemoryDatabaseBuilder(context, BillLocketDatabase::class.java)
                .addCallback(DatabaseInitializer.callback)
                .build()
            try {
                PerfDatasetGenerator(filesDir = null).seed(database.openHelper.writableDatabase, PerfSeedSpec(count = count))
                val prefs = context.getSharedPreferences("perf-paging-${System.nanoTime()}", Context.MODE_PRIVATE)
                val repository = TransactionRepositoryImpl(
                    database.transactionDao(), database.accountDao(), database.categoryDao(), database.projectionDao(),
                    SettingsRepositoryImpl(prefs, database.projectionDao()), { UUID.randomUUID().toString() },
                    { System.currentTimeMillis() }, FinancialNameLocalizer(context, AppLocaleControllerImpl(context)),
                )
                for ((label, filter) in listOf("all" to TransactionFilter(), "query" to TransactionFilter(noteQuery = query))) {
                    val pager = TestPager(
                        PagingConfig(pageSize = PAGE_SIZE, initialLoadSize = PAGE_SIZE, enablePlaceholders = false),
                        TransactionPagingSource(repository, filter),
                    )
                    val runtime = Runtime.getRuntime()
                    System.gc()
                    val heapBefore = runtime.totalMemory() - runtime.freeMemory()
                    val loaded = mutableListOf<TransactionSummary>()
                    var page = 0
                    var next: PageCursor? = null
                    do {
                        val start = System.nanoTime()
                        val result = if (page == 0) pager.refresh() else pager.append()
                        val millis = (System.nanoTime() - start) / 1_000_000.0
                        val data = result as? PagingSource.LoadResult.Page ?: break
                        loaded += data.data
                        next = data.nextKey
                        page++
                        val heapKb = (runtime.totalMemory() - runtime.freeMemory() - heapBefore) / 1024
                        val line = "$count,$label,$page,${"%.2f".format(millis)},${loaded.size},$heapKb"
                        Log.i(TAG, line)
                        rows += line
                    } while (next != null && page < maxPages)

                    assertEquals("duplicate rows across pages", loaded.size, loaded.map { it.id }.toSet().size)
                    val keys = loaded.map { it.occurred.epochMillis to it.id.value }
                    assertEquals("not in keyset order", keys.sortedWith(compareByDescending<Pair<Long, String>> { it.first }.thenByDescending { it.second }), keys)
                }
            } finally {
                database.close()
            }
        }

        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "perf").apply { mkdirs() }
        val out = File(dir, "search_paging.csv")
        out.writeText(rows.joinToString("\n"))
        Log.i(TAG, "wrote ${out.absolutePath}")
        assertTrue(out.length() > 0)
    }

    private companion object {
        const val TAG = "PerfPaging"
        const val PAGE_SIZE = 50
    }
}
