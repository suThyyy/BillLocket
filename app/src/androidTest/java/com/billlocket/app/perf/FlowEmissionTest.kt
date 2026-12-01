package com.billlocket.app.perf

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.billlocket.app.data.local.BillLocketDatabase
import com.billlocket.app.data.local.DatabaseInitializer
import com.billlocket.app.data.repository.InsightsRepositoryImpl
import com.billlocket.app.data.repository.SettingsRepositoryImpl
import com.billlocket.app.data.repository.TransactionRepositoryImpl
import com.billlocket.app.domain.model.AccountId
import com.billlocket.app.domain.model.CategoryId
import com.billlocket.app.domain.model.DateRange
import com.billlocket.app.domain.model.InsightsQuery
import com.billlocket.app.domain.model.TransactionFilter
import com.billlocket.app.domain.model.TransactionId
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.domain.model.WidgetPhoto
import com.billlocket.app.domain.model.WidgetSelection
import com.billlocket.app.domain.port.Clock
import com.billlocket.app.locale.AppLocaleControllerImpl
import com.billlocket.app.locale.FinancialNameLocalizer
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * S7 + H4/H5/H7 verification (docs/04-do-luong/21):
 * - Checks parity of optimized `observeWidgetPhoto`, `widgetPhotoCandidates`, and `observeMapPhotos`
 *   against their legacy implementations.
 * - Measures Flow re-emissions (before and after `distinctUntilChanged`) across calendar, widget
 *   photo, map photos, and insights period after an unrelated write in old vs. new mode.
 *
 * Run on device/emulator:
 * ```
 * ./gradlew :app:connectedDebugAndroidTest \
 *   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.FlowEmissionTest
 * adb logcat -d -v raw PerfTiming:I '*:S'
 * ```
 */
@RunWith(AndroidJUnit4::class)
class FlowEmissionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var database: BillLocketDatabase
    private lateinit var transactions: TransactionRepositoryImpl
    private lateinit var insights: InsightsRepositoryImpl
    private val clockNow = AtomicLong(System.currentTimeMillis())

    @Before
    fun setUp() = runBlocking {
        clockNow.set(System.currentTimeMillis())
        database = Room.inMemoryDatabaseBuilder(context, BillLocketDatabase::class.java)
            .addCallback(DatabaseInitializer.callback)
            .build()
        val db = database.openHelper.writableDatabase
        PerfDatasetGenerator(filesDir = null).seed(db, PerfSeedSpec(count = 3_000))
        db.execSQL("UPDATE transactions SET deleted_at = 1 WHERE rowid % 37 = 0")
        val prefs = context.getSharedPreferences("flow-emission-${System.nanoTime()}", Context.MODE_PRIVATE)
        val names = FinancialNameLocalizer(context, AppLocaleControllerImpl(context))
        val settings = SettingsRepositoryImpl(prefs, database.projectionDao())
        val clock = Clock { clockNow.get() }
        transactions = TransactionRepositoryImpl(
            database.transactionDao(),
            database.accountDao(),
            database.categoryDao(),
            database.projectionDao(),
            settings,
            { UUID.randomUUID().toString() },
            clock,
            names,
        )
        insights = InsightsRepositoryImpl(database.projectionDao(), settings, names)
        PerfCounters.reset()
    }

    @After
    fun tearDown() {
        PerfFlags.setSqlAggregation(context, true)
        PerfCounters.reset()
        database.close()
    }

    @Test
    fun widgetPhotoAndCandidatesMatchLegacy() = runBlocking {
        // Latest photo (selection.transactionId == null).
        val legacyLatest = widgetPhoto(WidgetSelection(), optimized = false)
        val sqlLatest = widgetPhoto(WidgetSelection(), optimized = true)
        assertNotNull("seeded dataset must contain at least one widget photo", legacyLatest)
        assertEquals("latest widget photo mismatch", legacyLatest, sqlLatest)

        // Pinned transaction with image.
        val pinnedWithImage = WidgetSelection(legacyLatest!!.transactionId)
        assertEquals(
            "pinned widget photo mismatch",
            widgetPhoto(pinnedWithImage, optimized = false),
            widgetPhoto(pinnedWithImage, optimized = true),
        )

        // Pinned transaction without image.
        val noImageTxId = querySingleString(
            """
            SELECT t.id FROM transactions t
            WHERE t.deleted_at IS NULL
              AND NOT EXISTS (SELECT 1 FROM transaction_images i WHERE i.transaction_id = t.id)
            LIMIT 1
            """.trimIndent(),
        )
        assertNotNull(noImageTxId)
        val pinnedNoImage = WidgetSelection(TransactionId(noImageTxId!!))
        assertNull(widgetPhoto(pinnedNoImage, optimized = false))
        assertNull(widgetPhoto(pinnedNoImage, optimized = true))

        // Soft-deleted transaction with image.
        val deletedTxId = querySingleString(
            """
            SELECT t.id FROM transactions t
            JOIN transaction_images i ON i.transaction_id = t.id
            WHERE t.deleted_at IS NOT NULL
            LIMIT 1
            """.trimIndent(),
        )
        if (deletedTxId != null) {
            val pinnedDeleted = WidgetSelection(TransactionId(deletedTxId))
            assertNull(widgetPhoto(pinnedDeleted, optimized = false))
            assertNull(widgetPhoto(pinnedDeleted, optimized = true))
        }

        // Future-dated transaction must be excluded until clock passes it.
        val futureId = "future-widget-tx"
        val futureAt = clockNow.get() + 86_400_000L
        insertTransactionWithImage(futureId, futureAt, LocalDate.now().plusDays(1).toEpochDay())
        assertEquals(legacyLatest, widgetPhoto(WidgetSelection(), optimized = true))
        assertNull(widgetPhoto(WidgetSelection(TransactionId(futureId)), optimized = true))

        // Candidates parity (when clock is past all transactions).
        clockNow.set(futureAt + 1_000L)
        for (limit in listOf(1, 10, 20)) {
            PerfFlags.setSqlAggregation(context, false)
            val legacy = transactions.widgetPhotoCandidates(limit)
            PerfFlags.setSqlAggregation(context, true)
            val optimized = transactions.widgetPhotoCandidates(limit)
            assertEquals("widgetPhotoCandidates(limit=$limit)", legacy, optimized)
        }
    }

    @Test
    fun widgetPhotoReactsToNewTransactionAtNewerClockTime() = runBlocking {
        PerfFlags.setSqlAggregation(context, true)
        val initialReady = CompletableDeferred<WidgetPhoto?>()
        val updatedReady = CompletableDeferred<WidgetPhoto?>()
        val targetId = "fresh-widget-tx"
        val scope = CoroutineScope(Dispatchers.Default)
        scope.launch {
            transactions.observeWidgetPhoto(WidgetSelection()).collect { photo ->
                if (!initialReady.isCompleted) {
                    initialReady.complete(photo)
                } else if (photo?.transactionId?.value == targetId && !updatedReady.isCompleted) {
                    updatedReady.complete(photo)
                }
            }
        }
        val initial = withTimeout(5_000) { initialReady.await() }
        assertNotNull(initial)

        val newerTime = clockNow.addAndGet(86_400_000L)
        insertTransactionWithImage(targetId, newerTime, LocalDate.now().plusDays(1).toEpochDay())

        val updated = withTimeout(5_000) { updatedReady.await() }
        scope.cancel()
        assertEquals(TransactionId(targetId), updated?.transactionId)
    }

    @Test
    fun mapPhotosMatchLegacy() = runBlocking {
        val accountId = database.accountDao().listAll().first { it.id.endsWith("0b1") }.id
        val categoryId = database.categoryDao().listAll().first { it.transactionType == "EXPENSE" }.id
        val today = LocalDate.now()
        val month = YearMonth.from(today)
        val monthRange = DateRange(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
        val filters = listOf(
            TransactionFilter(range = monthRange),
            TransactionFilter(range = monthRange, type = TransactionType.EXPENSE),
            TransactionFilter(range = monthRange, accountId = AccountId(accountId)),
            TransactionFilter(range = monthRange, categoryId = CategoryId(categoryId)),
            TransactionFilter(range = monthRange, noteQuery = "cafe"),
            TransactionFilter(), // unbounded: no range
            TransactionFilter(type = TransactionType.INCOME),
        )
        for (filter in filters) {
            val legacy = mapPhotos(filter, optimized = false)
            val optimized = mapPhotos(filter, optimized = true)
            assertEquals("mapPhotos filter=$filter", legacy, optimized)
        }
        assertTrue(mapPhotos(TransactionFilter(), optimized = true).isNotEmpty())
    }

    @Test
    fun unrelatedWriteEmissionCountsOldVsNew() = runBlocking {
        val month = YearMonth.now()
        val range = DateRange(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
        Log.i(TAG, "flow_emission_header,mode,flow,writes,before_distinct,after_distinct,re_emissions,suppressed")

        val oldStats = measureUnrelatedWrite(range, optimized = false, mode = "old")
        val newStats = measureUnrelatedWrite(range, optimized = true, mode = "new")

        for (metric in FlowMetric.entries) {
            val oldSnap = oldStats.getValue(metric)
            val newSnap = newStats.getValue(metric)
            assertTrue(
                "old mode ${metric.label} should re-emit on unrelated write (after=${oldSnap.afterDistinct})",
                oldSnap.afterDistinct >= 2L,
            )
            assertEquals(
                "old mode ${metric.label} has no distinctUntilChanged",
                0L,
                oldSnap.suppressed,
            )
            assertTrue(
                "new mode ${metric.label} upstream should invalidate (before=${newSnap.beforeDistinct})",
                newSnap.beforeDistinct >= 2L,
            )
            assertEquals(
                "new mode ${metric.label} must not re-emit unchanged data after distinctUntilChanged",
                1L,
                newSnap.afterDistinct,
            )
        }
    }

    private suspend fun measureUnrelatedWrite(
        monthRange: DateRange,
        optimized: Boolean,
        mode: String,
    ): Map<FlowMetric, FlowEmissionSnapshot> {
        PerfCounters.reset()
        PerfFlags.setSqlAggregation(context, optimized)

        val calendarFlow = transactions.observeCalendar(monthRange, TransactionFilter())
        val widgetFlow = transactions.observeWidgetPhoto(WidgetSelection())
        val mapFlow = transactions.observeMapPhotos(TransactionFilter(range = monthRange))
        val insightsFlow = insights.observePeriod(InsightsQuery(range = monthRange))

        val ready = FlowMetric.entries.associateWith { CompletableDeferred<Unit>() }
        val collected = FlowMetric.entries.associateWith { AtomicInteger(0) }
        val scope = CoroutineScope(Dispatchers.Default)

        scope.launch {
            calendarFlow.collect {
                collected.getValue(FlowMetric.CALENDAR).incrementAndGet()
                ready.getValue(FlowMetric.CALENDAR).complete(Unit)
            }
        }
        scope.launch {
            widgetFlow.collect {
                collected.getValue(FlowMetric.WIDGET_PHOTO).incrementAndGet()
                ready.getValue(FlowMetric.WIDGET_PHOTO).complete(Unit)
            }
        }
        scope.launch {
            mapFlow.collect {
                collected.getValue(FlowMetric.MAP_PHOTOS).incrementAndGet()
                ready.getValue(FlowMetric.MAP_PHOTOS).complete(Unit)
            }
        }
        scope.launch {
            insightsFlow.collect {
                collected.getValue(FlowMetric.INSIGHTS_PERIOD).incrementAndGet()
                ready.getValue(FlowMetric.INSIGHTS_PERIOD).complete(Unit)
            }
        }

        withTimeout(10_000) { ready.values.forEach { it.await() } }
        delay(500)

        // Insert 1 transaction 200 days in the past (outside observed month, no image).
        val oldDay = LocalDate.now().minusDays(200)
        database.runInTransaction {
            database.openHelper.writableDatabase.execSQL(
                """
                INSERT INTO transactions (id, type, amount_minor, currency_code, category_id, account_id, note,
                  occurred_at, local_date_epoch_day, zone_id, created_at, updated_at, deleted_at)
                SELECT 'unrelated-$mode-1', type, amount_minor, currency_code, category_id, account_id, note,
                  ${oldDay.toEpochDay() * 86_400_000L}, ${oldDay.toEpochDay()}, zone_id, created_at, updated_at, NULL
                FROM transactions WHERE deleted_at IS NULL LIMIT 1
                """.trimIndent(),
            )
        }
        delay(1_200)
        scope.cancel()

        val snapshots = PerfCounters.snapshotAll().associateBy { it.metric }
        for (metric in FlowMetric.entries) {
            val snap = snapshots.getValue(metric)
            val reEmissions = (snap.afterDistinct - 1L).coerceAtLeast(0L)
            Log.i(
                TAG,
                "flow_emission,$mode,${metric.label},1,${snap.beforeDistinct},${snap.afterDistinct},$reEmissions,${snap.suppressed}",
            )
            assertEquals(
                "collector count should match afterDistinct for $mode/${metric.label}",
                snap.afterDistinct,
                collected.getValue(metric).get().toLong(),
            )
        }
        return snapshots
    }

    private suspend fun widgetPhoto(selection: WidgetSelection, optimized: Boolean): WidgetPhoto? {
        PerfFlags.setSqlAggregation(context, optimized)
        return transactions.observeWidgetPhoto(selection).first()
    }

    private suspend fun mapPhotos(filter: TransactionFilter, optimized: Boolean) = run {
        PerfFlags.setSqlAggregation(context, optimized)
        transactions.observeMapPhotos(filter).first()
    }

    private fun querySingleString(sql: String): String? =
        database.openHelper.readableDatabase.query(sql).use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null
        }

    private fun insertTransactionWithImage(txId: String, occurredAt: Long, epochDay: Long) {
        val db = database.openHelper.writableDatabase
        database.runInTransaction {
            db.execSQL(
                """
                INSERT INTO transactions (id, type, amount_minor, currency_code, category_id, account_id, note,
                  occurred_at, local_date_epoch_day, zone_id, created_at, updated_at, deleted_at)
                SELECT ?, type, amount_minor, currency_code, category_id, account_id, 'widget test',
                  ?, ?, zone_id, ?, ?, NULL
                FROM transactions WHERE deleted_at IS NULL LIMIT 1
                """.trimIndent(),
                arrayOf<Any>(txId, occurredAt, epochDay, occurredAt, occurredAt),
            )
            db.execSQL(
                """
                INSERT INTO transaction_images (id, transaction_id, content_uri, position, mime_type, width_px,
                  height_px, size_bytes, captured_at, latitude, longitude, accuracy_meters, place_name,
                  location_source, location_confirmed_at, created_at, updated_at)
                VALUES (?, ?, ?, 0, 'image/jpeg', 100, 100, 1024, ?, NULL, NULL, NULL, NULL, NULL, NULL, ?, ?)
                """.trimIndent(),
                arrayOf<Any>(
                    "img-$txId",
                    txId,
                    "content://com.billlocket.app.media/images/$txId.jpg",
                    occurredAt,
                    occurredAt,
                    occurredAt,
                ),
            )
        }
    }

    private companion object {
        const val TAG = "PerfTiming"
    }
}
