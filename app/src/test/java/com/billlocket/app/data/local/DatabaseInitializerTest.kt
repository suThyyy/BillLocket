package com.billlocket.app.data.local

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import com.billlocket.app.media.MediaWorkScheduler
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import java.lang.reflect.Proxy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DatabaseInitializerTest {

    @Before
    fun setUp() {
        PerfFlags.overrideDeferredStartup(true)
    }

    @After
    fun tearDown() {
        PerfFlags.overrideDeferredStartup(true)
    }

    @Test
    fun `optimized onCreate runs inside a single transaction and subsequent onOpen skips all DDL and DML`() {
        PerfFlags.overrideDeferredStartup(true)
        val state = FakeDatabaseState(version = 0)
        val db = state.asSupportDatabase()

        DatabaseInitializer.callback.onCreate(db)

        assertEquals(1, state.transactionStarts)
        assertEquals(1, state.transactionSuccesses)
        assertEquals(1, state.transactionEnds)
        assertEquals(DatabaseInitializer.EXPECTED_GUARD_COUNT, state.triggers.size)
        assertTrue(DatabaseInitializer.INITIAL_ACCOUNT_ID in state.accountIds)
        assertEquals(DatabaseInitializer.DEFAULT_CATEGORY_COUNT, state.defaultCategoryIds.size)
        assertEquals(
            DatabaseInitializer.expectedApplicationId(BillLocketDatabase.SCHEMA_VERSION),
            state.applicationId,
        )

        // Room/SQLiteOpenHelper sets user_version before invoking onOpen right after onCreate.
        state.version = BillLocketDatabase.SCHEMA_VERSION
        state.resetOperationCounters()

        DatabaseInitializer.callback.onOpen(db)

        assertTrue(state.foreignKeysEnabled)
        assertEquals("Immediate onOpen after onCreate must skip all DDL/DML", 0, state.ddlOrDmlStatements.size)
        assertEquals(0, state.transactionStarts)
        val sample = PerfStats.recent.value.first { it.operation == "khởi động: db.onOpen" }
        assertEquals("MỚI", sample.mode)
        assertEquals(0, sample.rows)

        // Second cold start also runs zero DDL/DML statements.
        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)
        assertTrue(state.foreignKeysEnabled)
        assertEquals(0, state.ddlOrDmlStatements.size)
        assertEquals(0, state.transactionStarts)
    }

    @Test
    fun `optimized onOpen initializes an existing unstamped database in one transaction then skips next open`() {
        PerfFlags.overrideDeferredStartup(true)
        val state = FakeDatabaseState(version = BillLocketDatabase.SCHEMA_VERSION, applicationId = 0)
        val db = state.asSupportDatabase()

        DatabaseInitializer.callback.onOpen(db)

        assertEquals(60, state.ddlOrDmlStatements.size)
        assertEquals(1, state.transactionStarts)
        assertEquals(1, state.transactionSuccesses)
        assertEquals(DatabaseInitializer.expectedApplicationId(BillLocketDatabase.SCHEMA_VERSION), state.applicationId)
        val firstSample = PerfStats.recent.value.first { it.operation == "khởi động: db.onOpen" }
        assertEquals("MỚI", firstSample.mode)
        assertEquals(60, firstSample.rows)

        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)

        assertEquals(0, state.ddlOrDmlStatements.size)
        assertEquals(0, state.transactionStarts)
        val secondSample = PerfStats.recent.value.first { it.operation == "khởi động: db.onOpen" }
        assertEquals("MỚI", secondSample.mode)
        assertEquals(0, secondSample.rows)
    }

    @Test
    fun `optimized onOpen re-seeds after backup import invalidates marker or wipes tables`() {
        PerfFlags.overrideDeferredStartup(true)
        val state = FakeDatabaseState(version = BillLocketDatabase.SCHEMA_VERSION)
        val db = state.asSupportDatabase()

        DatabaseInitializer.callback.onOpen(db)
        assertEquals(DatabaseInitializer.DEFAULT_CATEGORY_COUNT, state.defaultCategoryIds.size)

        // Case 1: Backup import replaces tables and invalidates marker.
        state.accountIds.clear()
        state.defaultCategoryIds.clear()
        DatabaseInitializer.invalidateInitMarker(db)
        assertEquals(0, state.applicationId)

        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)
        assertEquals(60, state.ddlOrDmlStatements.size)
        assertEquals(1, state.transactionStarts)
        assertTrue(DatabaseInitializer.INITIAL_ACCOUNT_ID in state.accountIds)
        assertEquals(DatabaseInitializer.DEFAULT_CATEGORY_COUNT, state.defaultCategoryIds.size)

        // Case 2: Tables wiped without invalidating marker still trigger re-seeding.
        state.defaultCategoryIds.clear()
        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)
        assertEquals(60, state.ddlOrDmlStatements.size)
        assertEquals(1, state.transactionStarts)
        assertEquals(DatabaseInitializer.DEFAULT_CATEGORY_COUNT, state.defaultCategoryIds.size)
    }

    @Test
    fun `optimized onOpen re-installs guards and seeds after schema version migration or missing trigger`() {
        PerfFlags.overrideDeferredStartup(true)
        val state = FakeDatabaseState(version = 2)
        val db = state.asSupportDatabase()
        DatabaseInitializer.callback.onOpen(db)

        // Simulate migration from v2 -> v3.
        state.version = 3
        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)
        assertEquals(60, state.ddlOrDmlStatements.size)
        assertEquals(1, state.transactionStarts)
        assertEquals(DatabaseInitializer.expectedApplicationId(3), state.applicationId)

        // Next open on v3 skips everything.
        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)
        assertEquals(0, state.ddlOrDmlStatements.size)

        // Simulate a dropped trigger -> onOpen detects and repairs all 14 guards.
        state.triggers.remove("transactions_insert_guard")
        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)
        assertEquals(60, state.ddlOrDmlStatements.size)
        assertTrue("transactions_insert_guard" in state.triggers)
        assertEquals(DatabaseInitializer.EXPECTED_GUARD_COUNT, state.triggers.size)
    }

    @Test
    fun `legacy mode runs all 60 DDL and DML statements outside a transaction on every open`() {
        PerfFlags.overrideDeferredStartup(false)
        val state = FakeDatabaseState(version = BillLocketDatabase.SCHEMA_VERSION)
        val db = state.asSupportDatabase()

        DatabaseInitializer.callback.onOpen(db)
        assertEquals(60, state.ddlOrDmlStatements.size)
        assertEquals(0, state.transactionStarts)
        assertEquals(DatabaseInitializer.EXPECTED_GUARD_COUNT, state.triggers.size)
        val firstSample = PerfStats.recent.value.first { it.operation == "khởi động: db.onOpen" }
        assertEquals("CŨ", firstSample.mode)
        assertEquals(60, firstSample.rows)

        // Legacy mode still re-runs all 60 statements on the second open.
        state.resetOperationCounters()
        DatabaseInitializer.callback.onOpen(db)
        assertEquals(60, state.ddlOrDmlStatements.size)
        assertEquals(0, state.transactionStarts)
    }

    @Test
    fun `startup WorkManager scheduling runs synchronously in legacy mode and off main thread in optimized mode`() = runTest {
        val bgDispatcher = StandardTestDispatcher(testScheduler)
        var legacyRan = false

        MediaWorkScheduler.scheduleWithRunner(
            deferred = false,
            appScope = this,
            ioDispatcher = bgDispatcher,
            isMainThread = { true },
            enqueue = { legacyRan = true },
        )
        assertTrue("Legacy startup must schedule synchronously before returning", legacyRan)
        val legacySample = PerfStats.recent.value.first { it.operation == "khởi động: lên lịch WorkManager" }
        assertEquals("CŨ/main", legacySample.mode)

        var deferredRan = false
        MediaWorkScheduler.scheduleWithRunner(
            deferred = true,
            appScope = this,
            ioDispatcher = bgDispatcher,
            isMainThread = { false },
            enqueue = { deferredRan = true },
        )
        assertFalse("Optimized startup must not run WorkManager synchronously on main thread", deferredRan)

        advanceUntilIdle()
        assertTrue("Deferred WorkManager scheduling must still run on background scope", deferredRan)
        val optimizedSample = PerfStats.recent.value.first { it.operation == "khởi động: lên lịch WorkManager" }
        assertEquals("MỚI/nền", optimizedSample.mode)
    }

    @Test
    fun `first-frame WorkManager gate waits for frame callback and deduplicates fallback`() {
        var onFrame: (() -> Unit)? = null
        var onFallback: (() -> Unit)? = null
        var unregistered = 0
        var backgroundRuns = 0

        MediaWorkScheduler.scheduleAfterFirstFrame(
            registerOnFirstFrame = { onFrame = it },
            unregister = { unregistered++ },
            scheduleFallback = { onFallback = it },
            runBackground = { backgroundRuns++ },
        )

        assertEquals("Must not run before first frame or fallback", 0, backgroundRuns)
        assertEquals(0, unregistered)

        onFrame!!.invoke()
        assertEquals(1, backgroundRuns)
        assertEquals(1, unregistered)

        // Firing fallback or a second frame afterwards must not run again.
        onFallback!!.invoke()
        onFrame!!.invoke()
        assertEquals(1, backgroundRuns)
        assertEquals(1, unregistered)
    }

    @Test
    fun `first-frame WorkManager gate still runs once via fallback when no activity resumes`() {
        var onFallback: (() -> Unit)? = null
        var unregistered = 0
        var backgroundRuns = 0

        MediaWorkScheduler.scheduleAfterFirstFrame(
            registerOnFirstFrame = { /* headless start: no activity resumes */ },
            unregister = { unregistered++ },
            scheduleFallback = { onFallback = it },
            runBackground = { backgroundRuns++ },
        )

        assertEquals(0, backgroundRuns)
        onFallback!!.invoke()
        assertEquals(1, backgroundRuns)
        assertEquals(1, unregistered)
    }

    private class FakeDatabaseState(
        var version: Int,
        var applicationId: Int = 0,
    ) {
        val triggers = linkedSetOf<String>()
        val accountIds = linkedSetOf<String>()
        val defaultCategoryIds = linkedSetOf<String>()
        val ddlOrDmlStatements = mutableListOf<String>()
        var foreignKeysEnabled = false
        var transactionStarts = 0
        var transactionSuccesses = 0
        var transactionEnds = 0
        var inTransaction = false

        fun resetOperationCounters() {
            ddlOrDmlStatements.clear()
            transactionStarts = 0
            transactionSuccesses = 0
            transactionEnds = 0
        }

        fun asSupportDatabase(): SupportSQLiteDatabase = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getVersion" -> version
                "isReadOnly" -> false
                "inTransaction" -> inTransaction
                "setForeignKeyConstraintsEnabled" -> {
                    foreignKeysEnabled = args?.get(0) as Boolean
                    Unit
                }
                "beginTransaction", "beginTransactionNonExclusive" -> {
                    transactionStarts++
                    inTransaction = true
                    Unit
                }
                "setTransactionSuccessful" -> {
                    transactionSuccesses++
                    Unit
                }
                "endTransaction" -> {
                    transactionEnds++
                    inTransaction = false
                    Unit
                }
                "execSQL" -> {
                    val sql = args?.get(0) as String
                    val bindArgs = if ((args.size) > 1) args[1] as? Array<*> else null
                    handleExecSql(sql, bindArgs)
                    Unit
                }
                "query" -> {
                    val sql = args?.get(0) as String
                    handleQuery(sql)
                }
                else -> defaultValue(method.returnType)
            }
        } as SupportSQLiteDatabase

        private fun handleExecSql(sql: String, bindArgs: Array<*>?) {
            val trimmed = sql.trim()
            val pragmaMatch = Regex("""(?i)^PRAGMA\s+application_id\s*=\s*(-?\d+)$""").matchEntire(trimmed)
            if (pragmaMatch != null) {
                applicationId = pragmaMatch.groupValues[1].toInt()
                return
            }
            ddlOrDmlStatements += trimmed
            val triggerMatch = Regex("""(?i)CREATE\s+TRIGGER\s+IF\s+NOT\s+EXISTS\s+(\w+)""").find(trimmed)
            if (triggerMatch != null) {
                triggers += triggerMatch.groupValues[1]
                return
            }
            if (trimmed.contains("INTO accounts", ignoreCase = true)) {
                val id = bindArgs?.firstOrNull() as? String
                if (id != null) accountIds += id
                return
            }
            if (trimmed.contains("INTO categories", ignoreCase = true)) {
                val id = bindArgs?.firstOrNull() as? String
                if (id != null) defaultCategoryIds += id
            }
        }

        private fun handleQuery(sql: String): Cursor {
            val row: IntArray = when {
                sql.contains("PRAGMA application_id", ignoreCase = true) -> intArrayOf(applicationId)
                sql.contains("sqlite_master", ignoreCase = true) -> intArrayOf(
                    triggers.count { it.endsWith("_guard") },
                    if (DatabaseInitializer.INITIAL_ACCOUNT_ID in accountIds) 1 else 0,
                    defaultCategoryIds.size,
                )
                else -> intArrayOf(0)
            }
            return singleRowCursor(row)
        }

        private fun singleRowCursor(values: IntArray): Cursor = Proxy.newProxyInstance(
            Cursor::class.java.classLoader,
            arrayOf(Cursor::class.java),
        ) { _, method, args ->
            when (method.name) {
                "moveToFirst" -> true
                "getInt" -> values[args!![0] as Int]
                "getCount" -> 1
                "close" -> Unit
                else -> defaultValue(method.returnType)
            }
        } as Cursor

        private fun defaultValue(type: Class<*>): Any? = when (type) {
            Boolean::class.javaPrimitiveType -> false
            Int::class.javaPrimitiveType -> 0
            Long::class.javaPrimitiveType -> 0L
            else -> null
        }
    }
}
