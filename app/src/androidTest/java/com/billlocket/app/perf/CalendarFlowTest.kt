package com.billlocket.app.perf

import android.content.Context
import android.util.Log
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
import com.billlocket.app.domain.model.TransactionFilter
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.locale.AppLocaleControllerImpl
import com.billlocket.app.locale.FinancialNameLocalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/** O4 (docs/04-do-luong/21): SQL calendar/widget paths return what the legacy paths returned, and emit less. */
@RunWith(AndroidJUnit4::class)
class CalendarFlowTest {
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
        db.execSQL("UPDATE transactions SET deleted_at = 1 WHERE rowid % 37 = 0")
        val prefs = context.getSharedPreferences("calendar-flow-${System.nanoTime()}", Context.MODE_PRIVATE)
        val names = FinancialNameLocalizer(context, AppLocaleControllerImpl(context))
        repository = TransactionRepositoryImpl(
            database.transactionDao(), database.accountDao(), database.categoryDao(), database.projectionDao(),
            SettingsRepositoryImpl(prefs, database.projectionDao()), { UUID.randomUUID().toString() },
            { System.currentTimeMillis() }, names,
        )
    }

    @After
    fun tearDown() {
        PerfFlags.setSqlAggregation(context, true)
        database.close()
    }

    @Test
    fun sqlCalendarMatchesLegacyCalendar() = runBlocking {
        val accountId = database.accountDao().listAll().first { it.id.endsWith("0b1") }.id
        val categoryId = database.categoryDao().listAll().first { it.transactionType == "EXPENSE" }.id
        val filters = listOf(
            TransactionFilter(),
            TransactionFilter(type = TransactionType.INCOME),
            TransactionFilter(accountId = AccountId(accountId)),
            TransactionFilter(categoryId = CategoryId(categoryId)),
        )
        val today = LocalDate.now()
        for (monthsBack in 0L..3L) {
            val month = YearMonth.from(today).minusMonths(monthsBack)
            val range = DateRange(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
            for (filter in filters) {
                val legacy = calendar(range, filter, sql = false)
                assertEquals("month=$month filter=$filter", legacy, calendar(range, filter, sql = true))
            }
        }
        val single = DateRange(today.toEpochDay(), today.toEpochDay())
        assertEquals(calendar(single, TransactionFilter(), sql = false), calendar(single, TransactionFilter(), sql = true))
        assertTrue(calendar(DateRange(today.minusDays(30).toEpochDay(), today.toEpochDay()), TransactionFilter(), sql = true).isNotEmpty())
    }

    @Test
    fun widgetQueriesMatchLegacy() = runBlocking {
        val projections = database.projectionDao()
        for (limit in listOf(1, 15, 100)) {
            assertEquals("limit=$limit", projections.widgetCandidates(limit), projections.widgetCandidatesFast(limit))
        }
        val now = System.currentTimeMillis()
        val legacy = database.transactionDao().observeCalendarRange(0L, LocalDate.now().toEpochDay()).first()
            .firstOrNull { it.transaction.occurredAt <= now }?.transaction
        assertEquals(legacy, database.transactionDao().latestActiveAtOrBefore(now))
    }

    /**
     * Writes into a month the calendar is not showing. Legacy re-emits (and Home would re-render and
     * reload the selected day each time); the SQL flow's distinctUntilChanged swallows them.
     */
    @Test
    fun writesOutsideTheMonthDoNotReEmit() = runBlocking {
        val month = YearMonth.now()
        val range = DateRange(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
        val legacyEmissions = AtomicInteger()
        val sqlEmissions = AtomicInteger()
        val scope = CoroutineScope(Dispatchers.Default)
        // The flag is read when observeCalendar() builds the flow, so build both before collecting.
        PerfFlags.setSqlAggregation(context, false)
        val legacyFlow = repository.observeCalendar(range, TransactionFilter())
        PerfFlags.setSqlAggregation(context, true)
        val sqlFlow = repository.observeCalendar(range, TransactionFilter())
        scope.launch { legacyFlow.collect { legacyEmissions.incrementAndGet() } }
        scope.launch { sqlFlow.collect { sqlEmissions.incrementAndGet() } }
        delay(1_500)
        assertEquals(1, legacyEmissions.get())
        assertEquals(1, sqlEmissions.get())

        val oldDay = LocalDate.now().minusDays(200)
        repeat(WRITES) { n ->
            database.runInTransaction {
                database.openHelper.writableDatabase.execSQL(
                    """
                    INSERT INTO transactions (id, type, amount_minor, currency_code, category_id, account_id, note,
                      occurred_at, local_date_epoch_day, zone_id, created_at, updated_at, deleted_at)
                    SELECT 'flowtest-$n', type, amount_minor, currency_code, category_id, account_id, note,
                      ${oldDay.toEpochDay() * 86_400_000L}, ${oldDay.toEpochDay()}, zone_id, created_at, updated_at, NULL
                    FROM transactions WHERE deleted_at IS NULL LIMIT 1
                    """.trimIndent(),
                )
            }
            delay(400)
        }
        delay(1_000)
        scope.cancel()
        Log.i("PerfTiming", "calendar re-emissions after $WRITES unrelated writes: legacy=${legacyEmissions.get() - 1} sql=${sqlEmissions.get() - 1}")
        assertTrue("legacy should re-emit on unrelated writes", legacyEmissions.get() > 1)
        assertEquals("SQL calendar must not re-emit an unchanged month", 1, sqlEmissions.get())
    }

    private suspend fun calendar(range: DateRange, filter: TransactionFilter, sql: Boolean) =
        run {
            PerfFlags.setSqlAggregation(context, sql)
            repository.observeCalendar(range, filter).first()
        }

    private companion object {
        const val WRITES = 5
    }
}
