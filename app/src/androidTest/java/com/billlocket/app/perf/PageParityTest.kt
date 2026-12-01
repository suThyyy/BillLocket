package com.billlocket.app.perf

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.billlocket.app.data.local.BillLocketDatabase
import com.billlocket.app.data.local.DatabaseInitializer
import com.billlocket.app.data.repository.SettingsRepositoryImpl
import com.billlocket.app.data.repository.TransactionRepositoryImpl
import com.billlocket.app.domain.model.AccountId
import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.domain.model.DateRange
import com.billlocket.app.domain.model.Page
import com.billlocket.app.domain.model.PageRequest
import com.billlocket.app.domain.model.TransactionFilter
import com.billlocket.app.domain.model.TransactionSummary
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.locale.AppLocaleControllerImpl
import com.billlocket.app.locale.FinancialNameLocalizer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

/**
 * O1 safety net (docs/04-do-luong/21): the SQL `page()` must return exactly what the legacy in-memory `page()`
 * returned (same rows, order, names, thumbnails and next cursor) for every filter the app uses.
 */
@RunWith(AndroidJUnit4::class)
class PageParityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var database: BillLocketDatabase
    private lateinit var repository: TransactionRepositoryImpl

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(context, BillLocketDatabase::class.java)
            .addCallback(DatabaseInitializer.callback)
            .build()
        val db = database.openHelper.writableDatabase
        PerfDatasetGenerator(filesDir = null).seed(db, PerfSeedSpec(count = 3_000))
        // Some soft-deleted rows must never appear in either path.
        db.execSQL("UPDATE transactions SET deleted_at = 1 WHERE rowid % 37 = 0")
        val prefs = context.getSharedPreferences("page-parity-${System.nanoTime()}", Context.MODE_PRIVATE)
        val names = FinancialNameLocalizer(context, AppLocaleControllerImpl(context))
        repository = TransactionRepositoryImpl(
            database.transactionDao(), database.accountDao(), database.categoryDao(), database.projectionDao(),
            SettingsRepositoryImpl(prefs, database.projectionDao()), { UUID.randomUUID().toString() },
            { System.currentTimeMillis() }, names,
        )
    }

    @After
    fun tearDown() {
        PerfFlags.setOptimizedQueries(context, true)
        PerfFlags.setFtsSearch(context, true)
        database.close()
    }

    @Test
    fun sqlPageMatchesLegacyPage() = runBlocking {
        val today = LocalDate.now().toEpochDay()
        val accountId = database.accountDao().listAll().first { it.id.endsWith("0b1") }.id
        val categoryId = database.categoryDao().listAll().first().id
        val filters = listOf(
            TransactionFilter(),
            TransactionFilter(range = DateRange(today, today)),
            TransactionFilter(range = DateRange(today - 30, today)),
            TransactionFilter(range = DateRange(0, today)),
            TransactionFilter(type = TransactionType.INCOME),
            TransactionFilter(accountId = AccountId(accountId)),
            TransactionFilter(categoryId = CategoryId(categoryId)),
            TransactionFilter(noteQuery = "cafe"),
            TransactionFilter(noteQuery = "CAFE"),
            TransactionFilter(noteQuery = "  sáng "),
            TransactionFilter(noteQuery = "100%"),
            TransactionFilter(range = DateRange(today - 90, today), type = TransactionType.EXPENSE, noteQuery = "cafe"),
        )
        // These queries are whole words, so substring (legacy/LIKE) and word-prefix (FTS) agree.
        for (filter in filters) {
            for (limit in listOf(1, 5, 50, PageRequest.MAX_LIMIT)) {
                val legacy = walk(filter, limit, optimized = false)
                assertEquals("LIKE filter=$filter limit=$limit", legacy, walk(filter, limit, optimized = true, fts = false))
                assertEquals("FTS filter=$filter limit=$limit", legacy, walk(filter, limit, optimized = true, fts = true))
            }
        }
        assertTrue("dataset should produce results", walk(TransactionFilter(), 50, optimized = true).isNotEmpty())
    }

    /** O3: typing without diacritics / in any case finds the same rows the exact Vietnamese text finds. */
    @Test
    fun ftsIgnoresCaseAndVietnameseDiacritics() = runBlocking {
        val cases = listOf(
            "ca phe" to "Cà phê",
            "CA PHE" to "Cà phê",
            "do xang" to "Đổ xăng",
            "di lam" to "đi làm",
            "dien" to "điện",
            "TIỀN NHÀ" to "Tiền nhà",
        )
        for ((typed, exact) in cases) {
            val expected = walk(TransactionFilter(noteQuery = exact), PageRequest.MAX_LIMIT, optimized = false)
            assertTrue("'$exact' should exist in the dataset", expected.first().items.isNotEmpty())
            assertEquals("typed='$typed'", expected, walk(TransactionFilter(noteQuery = typed), PageRequest.MAX_LIMIT, optimized = true, fts = true))
        }
        val nothing = walk(TransactionFilter(noteQuery = "%%%"), 50, optimized = true, fts = true)
        assertTrue(nothing.single().items.isEmpty())
    }

    /** First 3 pages following the `next` cursor, so keyset pagination is compared too. */
    private suspend fun walk(filter: TransactionFilter, limit: Int, optimized: Boolean, fts: Boolean = true): List<Page<TransactionSummary>> {
        PerfFlags.setOptimizedQueries(context, optimized)
        PerfFlags.setFtsSearch(context, fts)
        val pages = mutableListOf<Page<TransactionSummary>>()
        var request: PageRequest? = PageRequest(limit)
        while (request != null && pages.size < 3) {
            val page = (repository.page(filter, request) as Outcome.Success).value
            pages += page
            request = page.next
        }
        return pages
    }
}
