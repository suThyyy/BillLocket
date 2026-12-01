package com.billlocket.app.feature.transaction

import androidx.lifecycle.SavedStateHandle
import com.billlocket.app.data.local.dao.BudgetDao
import com.billlocket.app.data.local.dao.CategoryDao
import com.billlocket.app.data.local.dao.ProjectionDao
import com.billlocket.app.data.local.entity.BudgetEntity
import com.billlocket.app.data.local.entity.BudgetThresholdEventEntity
import com.billlocket.app.data.local.entity.CategoryEntity
import com.billlocket.app.data.local.model.BudgetProgress as DaoBudgetProgress
import com.billlocket.app.data.local.model.CategoryTotal
import com.billlocket.app.data.local.model.DayTotals
import com.billlocket.app.data.local.model.MapImageMarker
import com.billlocket.app.data.local.model.PeriodTotals
import com.billlocket.app.data.local.model.WidgetCandidate
import com.billlocket.app.data.repository.BudgetRepositoryImpl
import com.billlocket.app.di.AppModule
import com.billlocket.app.domain.model.*
import com.billlocket.app.domain.port.*
import com.billlocket.app.domain.repository.*
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.domain.usecase.*
import com.billlocket.app.feature.transaction.ai.*
import com.billlocket.app.feature.transaction.draft.*
import com.billlocket.app.feature.transaction.editor.*
import com.billlocket.app.feature.transaction.quickentry.*
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import java.io.InputStream
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SaveOptimizationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val vnd = CurrencyCode.of("VND")
    private val foodCategory = Category(
        id = CategoryId(BuiltInCategoryIds.FOOD),
        name = "Ăn uống",
        type = TransactionType.EXPENSE,
        colorArgb = 0xFFFFB300,
        iconKey = "restaurant",
        sortOrder = 0,
        isDefault = true,
        isArchived = false,
    )
    private val cashAccount = Account(
        id = AccountId("acc-cash"),
        name = "Tiền mặt",
        type = AccountType.CASH,
        openingBalance = Money(0L, vnd),
        sortOrder = 0,
        isArchived = false,
    )

    @Before
    fun setUp() {
        PerfFlags.overrideSaveOptimized(true)
    }

    @After
    fun tearDown() {
        PerfFlags.overrideSaveOptimized(true)
    }

    private fun sampleCommand() = CreateTransactionCommand(
        type = TransactionType.EXPENSE,
        amount = Money(50_000L, vnd),
        category = CategoryRef(foodCategory.id, TransactionType.EXPENSE, true),
        account = AccountRef(cashAccount.id, AccountType.CASH, true, vnd),
        note = "Cà phê",
        occurred = InstantAtZone(1_700_000_000_000L, 19_675L, "Asia/Ho_Chi_Minh"),
        images = emptyList(),
    )

    @Test
    fun `optimized save returns before slow widget refresh completes and still refreshes widget`() = runTest {
        PerfFlags.overrideSaveOptimized(true)
        val widgetGate = CompletableDeferred<Unit>()
        var refreshCalls = 0
        val slowWidget = WidgetUpdatePort {
            refreshCalls++
            widgetGate.await()
            Outcome.Success(Unit)
        }
        val scheduler = WidgetRefreshScheduler(slowWidget, this)
        val useCase = CreateTransactionWithMedia(StubTransactionRepository(), StubMediaStore(), scheduler)

        val result = useCase(sampleCommand(), emptyList())

        assertTrue(result is Outcome.Success)
        assertEquals("Widget must not block save completion", 0, refreshCalls)

        advanceTimeBy(WidgetRefreshScheduler.DEFAULT_DEBOUNCE_MS)
        runCurrent()
        assertEquals("Widget refresh should start after debounce", 1, refreshCalls)

        widgetGate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, refreshCalls)
    }

    @Test
    fun `legacy save waits for slow widget refresh before returning`() = runTest {
        PerfFlags.overrideSaveOptimized(false)
        val widgetGate = CompletableDeferred<Unit>()
        var refreshCalls = 0
        val slowWidget = WidgetUpdatePort {
            refreshCalls++
            widgetGate.await()
            Outcome.Success(Unit)
        }
        val scheduler = WidgetRefreshScheduler(slowWidget, this)
        val useCase = CreateTransactionWithMedia(StubTransactionRepository(), StubMediaStore(), scheduler)

        val deferred = async { useCase(sampleCommand(), emptyList()) }
        runCurrent()

        assertEquals(1, refreshCalls)
        assertFalse("Legacy save must wait until widget refresh finishes", deferred.isCompleted)

        widgetGate.complete(Unit)
        advanceUntilIdle()
        assertTrue(deferred.isCompleted)
        assertTrue(deferred.await() is Outcome.Success)
    }

    @Test
    fun `optimized widget scheduler coalesces rapid consecutive saves into a single refresh`() = runTest {
        PerfFlags.overrideSaveOptimized(true)
        var refreshCalls = 0
        val widget = WidgetUpdatePort {
            refreshCalls++
            Outcome.Success(Unit)
        }
        val scheduler = WidgetRefreshScheduler(widget, this)
        val create = CreateTransaction(StubTransactionRepository(), scheduler)
        val update = UpdateTransaction(StubTransactionRepository(), scheduler)
        val delete = DeleteTransaction(StubTransactionRepository(), scheduler, Clock { 1_000L })

        assertTrue(create(sampleCommand()) is Outcome.Success)
        advanceTimeBy(100)
        assertTrue(
            update(
                UpdateTransactionCommand(
                    id = TransactionId("tx-1"),
                    type = TransactionType.EXPENSE,
                    amount = Money(60_000L, vnd),
                    category = CategoryRef(foodCategory.id, TransactionType.EXPENSE, true),
                    account = AccountRef(cashAccount.id, AccountType.CASH, true, vnd),
                    note = "Sửa",
                    occurred = InstantAtZone(1_700_000_000_000L, 19_675L, "Asia/Ho_Chi_Minh"),
                    images = emptyList(),
                ),
            ) is Outcome.Success,
        )
        advanceTimeBy(100)
        assertTrue(delete(TransactionId("tx-1")) is Outcome.Success)
        assertEquals(0, refreshCalls)

        advanceTimeBy(WidgetRefreshScheduler.DEFAULT_DEBOUNCE_MS)
        advanceUntilIdle()
        assertEquals("Three rapid mutations should trigger only one widget refresh", 1, refreshCalls)
    }

    @Test
    fun `optimized widget scheduler runs one trailing refresh when save arrives during in-flight refresh`() = runTest {
        PerfFlags.overrideSaveOptimized(true)
        val firstGate = CompletableDeferred<Unit>()
        var refreshCalls = 0
        val widget = WidgetUpdatePort {
            refreshCalls++
            if (refreshCalls == 1) firstGate.await()
            Outcome.Success(Unit)
        }
        val scheduler = WidgetRefreshScheduler(widget, this)

        scheduler.requestRefresh()
        advanceTimeBy(WidgetRefreshScheduler.DEFAULT_DEBOUNCE_MS)
        runCurrent()
        assertEquals(1, refreshCalls)

        // Two more requests while first refresh is still running
        scheduler.requestRefresh()
        scheduler.requestRefresh()
        runCurrent()
        assertEquals("In-flight refresh must not be cancelled or duplicated", 1, refreshCalls)

        firstGate.complete(Unit)
        advanceUntilIdle()
        assertEquals("Trailing refresh should run once after in-flight finishes", 2, refreshCalls)
    }

    @Test
    fun `editor save in optimized mode navigates before slow widget and budget finish and completes after leaving screen`() = runTest {
        PerfFlags.overrideSaveOptimized(true)
        val widgetGate = CompletableDeferred<Unit>()
        val budgetGate = CompletableDeferred<Unit>()
        var widgetCalls = 0
        var budgetCalls = 0

        val appScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val widgetScheduler = WidgetRefreshScheduler(
            WidgetUpdatePort {
                widgetCalls++
                widgetGate.await()
                Outcome.Success(Unit)
            },
            appScope,
        )
        val budgetRepo = GatedBudgetRepository(
            onEvaluate = {
                budgetCalls++
                budgetGate.await()
            },
        )
        val budgetScheduler = BudgetThresholdScheduler(
            EvaluateBudgetThresholds(budgetRepo, NotificationPort { _, _ -> Outcome.Success(Unit) }, Clock { 42L }),
            appScope,
        )

        val vm = createEditorViewModel(widgetScheduler, budgetScheduler)
        advanceUntilIdle()

        val navDeferred = async { vm.effects.first { it is TransactionEditorEffect.NavigateDetail } }
        vm.onAction(TransactionEditorAction.Save)
        runCurrent()

        assertTrue("Optimized mode should navigate immediately without waiting for widget/budget", navDeferred.isCompleted)
        val nav = navDeferred.await() as TransactionEditorEffect.NavigateDetail
        assertEquals(TransactionId("tx-created"), nav.transactionId)
        assertEquals(0, widgetCalls)
        assertEquals(0, budgetCalls)
        val sample = PerfStats.recent.value.first { it.operation == "bấm Lưu→chi tiết" }
        assertEquals("MỚI", sample.mode)
        assertEquals(0, sample.rows)

        // Simulate leaving the editor immediately (ViewModel cleared -> viewModelScope cancelled).
        val clearMethod = androidx.lifecycle.ViewModel::class.java.declaredMethods
            .first { it.name.startsWith("clear") && it.parameterCount == 0 }
        clearMethod.isAccessible = true
        clearMethod.invoke(vm)

        // Even after leaving the editor, application-scoped tasks still execute.
        advanceTimeBy(WidgetRefreshScheduler.DEFAULT_DEBOUNCE_MS)
        runCurrent()
        assertEquals(1, widgetCalls)
        assertEquals(1, budgetCalls)

        widgetGate.complete(Unit)
        budgetGate.complete(Unit)
        advanceUntilIdle()
        appScope.cancel()
    }

    @Test
    fun `editor save in legacy mode waits for slow widget and budget before navigating`() = runTest {
        PerfFlags.overrideSaveOptimized(false)
        val widgetGate = CompletableDeferred<Unit>()
        val budgetGate = CompletableDeferred<Unit>()
        var widgetCalls = 0
        var budgetCalls = 0

        val appScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val widgetScheduler = WidgetRefreshScheduler(
            WidgetUpdatePort {
                widgetCalls++
                widgetGate.await()
                Outcome.Success(Unit)
            },
            appScope,
        )
        val budgetRepo = GatedBudgetRepository(
            onLegacyPending = {
                budgetCalls++
                budgetGate.await()
            },
        )
        val budgetScheduler = BudgetThresholdScheduler(
            EvaluateBudgetThresholds(budgetRepo, NotificationPort { _, _ -> Outcome.Success(Unit) }, Clock { 42L }),
            appScope,
        )

        val vm = createEditorViewModel(widgetScheduler, budgetScheduler)
        advanceUntilIdle()

        val navDeferred = async { vm.effects.first { it is TransactionEditorEffect.NavigateDetail } }
        vm.onAction(TransactionEditorAction.Save)
        runCurrent()

        assertEquals(1, widgetCalls)
        assertFalse("Legacy mode must block navigation while widget refresh runs", navDeferred.isCompleted)

        widgetGate.complete(Unit)
        runCurrent()
        assertEquals(1, budgetCalls)
        assertFalse("Legacy mode must block navigation while budget evaluation runs", navDeferred.isCompleted)

        budgetGate.complete(Unit)
        advanceUntilIdle()
        assertTrue(navDeferred.isCompleted)
        val sample = PerfStats.recent.value.first { it.operation == "bấm Lưu→chi tiết" }
        assertEquals("CŨ", sample.mode)
        appScope.cancel()
    }

    @Test
    fun `budget threshold evaluation exits early with zero progress queries when month has no budgets`() = runTest {
        PerfFlags.overrideSaveOptimized(true)
        val budgetDao = RecordingBudgetDao(budgets = emptyList())
        val projectionDao = RecordingProjectionDao(progressRows = emptyList())
        val repository = BudgetRepositoryImpl(
            dao = budgetDao,
            projectionDao = projectionDao,
            categoryDao = StubCategoryDao(),
            settings = StubSettingsRepository(),
            ids = IdGenerator { "id-1" },
            clock = Clock { 1_700_000_000_000L },
        )
        val evaluate = EvaluateBudgetThresholds(repository, NotificationPort { _, _ -> Outcome.Success(Unit) }, Clock { 42L })

        val outcome = evaluate(LocalDate.of(2026, 12, 1).toEpochDay())

        assertTrue(outcome is Outcome.Success)
        assertEquals(1, budgetDao.hasBudgetsCalls)
        assertEquals(0, projectionDao.budgetProgressCalls)
        assertEquals(0, projectionDao.observeFinancialVersionCalls)
    }

    @Test
    fun `budget threshold evaluation reads budgetProgress once in optimized mode and twice in legacy mode`() = runTest {
        val monthStart = LocalDate.of(2026, 12, 1).toEpochDay()
        val budgetEntity = BudgetEntity(
            id = "b-1",
            monthStartEpochDay = monthStart,
            categoryId = null,
            scopeKey = "OVERALL",
            limitMinor = 1_000_000L,
            currencyCode = "VND",
            warningPercent = 80,
            createdAt = 1L,
            updatedAt = 1L,
        )
        val progressRow = DaoBudgetProgress(
            budgetId = "b-1",
            limitMinor = 1_000_000L,
            currencyCode = "VND",
            warningPercent = 80,
            spentMinor = 850_000L,
        )

        // Optimized mode: single budgetProgress call, zero observeFinancialVersion, resets stale 100% event, delivers 80%.
        PerfFlags.overrideSaveOptimized(true)
        val optBudgetDao = RecordingBudgetDao(
            budgets = listOf(budgetEntity),
            deliveredEvents = mutableListOf(BudgetThresholdEventEntity("b-1", 100, 10L)),
        )
        val optProjectionDao = RecordingProjectionDao(progressRows = listOf(progressRow))
        val optRepo = BudgetRepositoryImpl(
            dao = optBudgetDao,
            projectionDao = optProjectionDao,
            categoryDao = StubCategoryDao(),
            settings = StubSettingsRepository(),
            ids = IdGenerator { "id-1" },
            clock = Clock { 1_700_000_000_000L },
        )
        val optPublished = mutableListOf<Int>()
        val optEvaluate = EvaluateBudgetThresholds(
            optRepo,
            NotificationPort { _, percent -> optPublished += percent; Outcome.Success(Unit) },
            Clock { 99L },
        )

        assertTrue(optEvaluate(monthStart) is Outcome.Success)
        assertEquals(1, optProjectionDao.budgetProgressCalls)
        assertEquals(0, optProjectionDao.observeFinancialVersionCalls)
        assertEquals(listOf(100), optBudgetDao.clearedThresholds)
        assertEquals(listOf(80), optPublished)
        assertEquals(listOf(80), optBudgetDao.recordedThresholds)

        // Legacy mode: observeMonth().first() + pendingThresholds() runs budgetProgress twice + observeFinancialVersion once.
        PerfFlags.overrideSaveOptimized(false)
        val legacyBudgetDao = RecordingBudgetDao(budgets = listOf(budgetEntity))
        val legacyProjectionDao = RecordingProjectionDao(progressRows = listOf(progressRow))
        val legacyRepo = BudgetRepositoryImpl(
            dao = legacyBudgetDao,
            projectionDao = legacyProjectionDao,
            categoryDao = StubCategoryDao(),
            settings = StubSettingsRepository(),
            ids = IdGenerator { "id-1" },
            clock = Clock { 1_700_000_000_000L },
        )
        val legacyPublished = mutableListOf<Int>()
        val legacyEvaluate = EvaluateBudgetThresholds(
            legacyRepo,
            NotificationPort { _, percent -> legacyPublished += percent; Outcome.Success(Unit) },
            Clock { 99L },
        )

        assertTrue(legacyEvaluate(monthStart) is Outcome.Success)
        assertEquals(2, legacyProjectionDao.budgetProgressCalls)
        assertEquals(1, legacyProjectionDao.observeFinancialVersionCalls)
        assertEquals(listOf(80), legacyPublished)
    }

    @Test
    fun `application scope installs a CoroutineExceptionHandler and schedulers recover after background errors`() = runTest {
        val providedScope = AppModule().provideApplicationScope()
        assertTrue(
            "ApplicationScope must include a CoroutineExceptionHandler",
            providedScope.coroutineContext[CoroutineExceptionHandler] != null,
        )
        providedScope.cancel()

        PerfFlags.overrideSaveOptimized(true)
        var widgetAttempts = 0
        val flakyWidget = WidgetUpdatePort {
            widgetAttempts++
            if (widgetAttempts == 1) throw IllegalStateException("boom")
            Outcome.Success(Unit)
        }
        val widgetScheduler = WidgetRefreshScheduler(flakyWidget, this)
        widgetScheduler.requestRefresh()
        advanceUntilIdle()
        assertEquals(1, widgetAttempts)

        widgetScheduler.requestRefresh()
        advanceUntilIdle()
        assertEquals("Scheduler must recover and process later refreshes", 2, widgetAttempts)

        var budgetAttempts = 0
        val flakyBudgetRepo = GatedBudgetRepository(
            onEvaluate = {
                budgetAttempts++
                if (budgetAttempts == 1) throw IllegalStateException("budget boom")
            },
        )
        val budgetScheduler = BudgetThresholdScheduler(
            EvaluateBudgetThresholds(flakyBudgetRepo, NotificationPort { _, _ -> Outcome.Success(Unit) }, Clock { 42L }),
            this,
        )
        budgetScheduler.schedule(19_675L)
        advanceUntilIdle()
        assertEquals(1, budgetAttempts)

        budgetScheduler.schedule(19_675L)
        advanceUntilIdle()
        assertEquals("Budget scheduler must recover after error", 2, budgetAttempts)
    }

    private fun createEditorViewModel(
        widgetScheduler: WidgetRefreshScheduler,
        budgetScheduler: BudgetThresholdScheduler,
    ): TransactionEditorViewModel {
        val draftId = DraftId("save-test-draft")
        val draftStore = InMemoryDraftStore(
            TransactionDraft(
                id = draftId,
                type = TransactionType.EXPENSE,
                amountText = "50000",
                categoryId = foodCategory.id,
                accountId = cashAccount.id,
                occurred = InstantAtZone(1_700_000_000_000L, 19_675L, "Asia/Ho_Chi_Minh"),
                updatedAtEpochMillis = 1_700_000_000_000L,
            ),
        )
        val txRepo = StubTransactionRepository()
        val media = StubMediaStore()
        val clock = Clock { 1_700_000_000_000L }
        return TransactionEditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("draftId" to draftId.value)),
            drafts = draftStore,
            transactions = txRepo,
            accountsRepository = object : AccountRepository {
                override fun observeAll(includeArchived: Boolean) = flowOf(listOf(cashAccount))
                override fun observeAllDetails(includeArchived: Boolean) = flowOf(emptyList<AccountDetails>())
                override fun observeDetails(id: AccountId) = flowOf(null)
                override fun observeBalance(id: AccountId) = flowOf(null)
                override fun observeNetWorth() = flowOf(Money(0L, vnd))
                override suspend fun create(command: CreateAccountCommand) = Outcome.Success(cashAccount.id)
                override suspend fun update(command: UpdateAccountCommand) = Outcome.Success(Unit)
                override suspend fun archive(id: AccountId) = Outcome.Success(Unit)
                override suspend fun reorder(ids: List<AccountId>) = Outcome.Success(Unit)
            },
            categoriesRepository = object : CategoryRepository {
                override fun observe(type: TransactionType?, includeArchived: Boolean) = flowOf(listOf(foodCategory))
                override suspend fun create(command: CreateCategoryCommand) = Outcome.Success(foodCategory.id)
                override suspend fun update(command: UpdateCategoryCommand) = Outcome.Success(Unit)
                override suspend fun archive(id: CategoryId) = Outcome.Success(Unit)
                override suspend fun reorder(type: TransactionType, ids: List<CategoryId>) = Outcome.Success(Unit)
            },
            settingsRepository = StubSettingsRepository(),
            createTransaction = CreateTransactionWithMedia(txRepo, media, widgetScheduler),
            updateTransaction = UpdateTransactionWithMedia(txRepo, media, widgetScheduler),
            budgetThresholdScheduler = budgetScheduler,
            mediaStore = media,
            clock = clock,
            suggestionEngine = object : ImageCategorySuggestionEngine {
                override suspend fun suggest(imageUri: String) = null
            },
            receiptAssistant = object : ReceiptAssistant {
                override suspend fun isAvailable() = false
                override suspend fun analyze(imageKey: String, imageUri: String, categories: List<Category>) =
                    ReceiptAnalysis.Failed(ReceiptFailure.SERVER)
            },
            quickEntryAssistant = object : QuickEntryAssistant {
                override suspend fun isAvailable() = false
                override suspend fun parse(
                    text: String,
                    today: LocalDate,
                    zoneId: String,
                    categories: List<Category>,
                    accounts: List<Account>,
                ) = QuickEntryAnalysis.Failed(ReceiptFailure.SERVER)
            },
        )
    }

    private class GatedBudgetRepository(
        private val onEvaluate: suspend () -> Unit = {},
        private val onLegacyPending: suspend () -> Unit = {},
    ) : BudgetRepository {
        override fun observeMonth(monthStartEpochDay: Long): Flow<List<BudgetProgress>> = flowOf(emptyList())
        override suspend fun upsert(command: SaveBudgetCommand) = Outcome.Success(BudgetId("b-1"))
        override suspend fun delete(id: BudgetId) = Outcome.Success(Unit)
        override suspend fun pendingThresholds(monthStartEpochDay: Long): Outcome<List<ThresholdCrossing>> {
            onLegacyPending()
            return Outcome.Success(emptyList())
        }
        override suspend fun markThresholdDelivered(id: BudgetId, percent: Int, at: Long) = Outcome.Success(Unit)
        override suspend fun resetThresholdIfBelow(id: BudgetId, percent: Int) = Outcome.Success(Unit)
        override suspend fun evaluateMonthThresholds(monthStartEpochDay: Long): Outcome<List<ThresholdCrossing>> {
            onEvaluate()
            return Outcome.Success(emptyList())
        }
    }

    private class InMemoryDraftStore(private var stored: TransactionDraft?) : TransactionDraftStore {
        override suspend fun load(draftId: DraftId) = stored?.takeIf { it.id == draftId }
        override suspend fun save(draft: TransactionDraft) { stored = draft }
        override suspend fun updateCategorySuggestionMetadata(draftId: DraftId, metadata: DraftCategorySuggestionMetadata) = Unit
        override suspend fun delete(draftId: DraftId) { if (stored?.id == draftId) stored = null }
    }

    private class StubSettingsRepository : SettingsRepository {
        override val settings = MutableStateFlow(UserSettings())
        override suspend fun updateCurrency(code: String) = Outcome.Success(Unit)
        override suspend fun updateTheme(mode: ThemeMode) = Outcome.Success(Unit)
        override suspend fun updateAmountVisibility(value: AmountVisibility) = Outcome.Success(Unit)
        override suspend fun updateWidgetSettings(value: WidgetSettings) = Outcome.Success(Unit)
    }

    private class StubTransactionRepository : TransactionRepository {
        override fun observe(id: TransactionId) = flowOf(null)
        override fun observeCalendar(range: DateRange, filter: TransactionFilter) = flowOf(emptyList<CalendarDaySummary>())
        override fun observeRecapTransactions(range: DateRange) = flowOf(emptyList<TransactionDetails>())
        override fun observeMapPhotos(filter: TransactionFilter) = flowOf(emptyList<MapPhoto>())
        override fun observeWidgetPhoto(selection: WidgetSelection) = flowOf(null)
        override suspend fun widgetPhotoCandidates(limit: Int) = emptyList<WidgetPhoto>()
        override suspend fun page(filter: TransactionFilter, page: PageRequest) =
            Outcome.Success(Page<TransactionSummary>(emptyList(), null))
        override suspend fun create(command: CreateTransactionCommand) = Outcome.Success(TransactionId("tx-created"))
        override suspend fun update(command: UpdateTransactionCommand) = Outcome.Success(Unit)
        override suspend fun markDeleted(id: TransactionId, deletedAt: Long) = Outcome.Success(DeletedTransaction(id, deletedAt))
        override suspend fun restore(id: TransactionId) = Outcome.Success(Unit)
        override suspend fun purgeDeleted(id: TransactionId) = Outcome.Success(PurgedTransactionMedia(emptyList()))
    }

    private class StubMediaStore : MediaStorePort {
        override suspend fun stageCapture(operationId: MediaOperationId, imageId: MediaImageId) =
            Outcome.Success(StagedMedia(operationId, imageId))
        override suspend fun stageImport(operationId: MediaOperationId, imageId: MediaImageId, declaredMimeType: String?, input: InputStream) =
            Outcome.Success(StagedMedia(operationId, imageId))
        override suspend fun inspectDraft(staged: StagedMedia) =
            Outcome.Success(DraftInspection(100, 100, "image/jpeg", 0, false, null, null))
        override suspend fun normalize(staged: StagedMedia) =
            Outcome.Success(NormalizedMedia(staged, "content://media/${staged.imageId.value}", 100, 100, "image/jpeg", 10L, "sha", null, null))
        override fun previewUri(staged: StagedMedia) = "content://preview/${staged.imageId.value}"
        override suspend fun discardStaged(staged: StagedMedia) = Outcome.Success(Unit)
        override suspend fun promote(media: NormalizedMedia) = Outcome.Success(media.canonicalUri)
        override suspend fun markCommitted(staged: StagedMedia) = Outcome.Success(Unit)
        override suspend fun exists(canonicalUri: String) = true
        override suspend fun openRead(canonicalUri: String) = Outcome.Success(InputStream.nullInputStream())
        override suspend fun moveToTrash(canonicalUri: String, operationId: MediaOperationId) = Outcome.Success(Unit)
        override suspend fun deleteOwned(uris: List<String>) = Outcome.Success(Unit)
        override suspend fun prepareShare(canonicalUri: String) = Outcome.Success("content://share/1")
        override suspend fun reconcile(nowEpochMillis: Long) = Outcome.Success(MediaReconciliationReport(0, 0, 0, 0, 0))
        override suspend fun measureStorage() = Outcome.Success(MediaStorageUsage(0, 0, 0))
    }

    private class RecordingBudgetDao(
        private val budgets: List<BudgetEntity>,
        private val deliveredEvents: MutableList<BudgetThresholdEventEntity> = mutableListOf(),
    ) : BudgetDao {
        var hasBudgetsCalls = 0
        val clearedThresholds = mutableListOf<Int>()
        val recordedThresholds = mutableListOf<Int>()

        override suspend fun insert(budget: BudgetEntity) = Unit
        override suspend fun update(budget: BudgetEntity) = Unit
        override suspend fun delete(budget: BudgetEntity) = Unit
        override suspend fun findById(id: String) = budgets.firstOrNull { it.id == id }
        override suspend fun thresholdEvents(budgetId: String) = deliveredEvents.filter { it.budgetId == budgetId }
        override suspend fun recordThreshold(event: BudgetThresholdEventEntity): Long {
            recordedThresholds += event.thresholdPercent
            deliveredEvents += event
            return 1L
        }
        override suspend fun clearThreshold(budgetId: String, thresholdPercent: Int): Int {
            clearedThresholds += thresholdPercent
            deliveredEvents.removeAll { it.budgetId == budgetId && it.thresholdPercent == thresholdPercent }
            return 1
        }
        override fun observeMonth(monthStart: Long): Flow<List<BudgetEntity>> =
            flowOf(budgets.filter { it.monthStartEpochDay == monthStart })
        override suspend fun hasBudgetsInMonth(monthStart: Long): Boolean {
            hasBudgetsCalls++
            return budgets.any { it.monthStartEpochDay == monthStart }
        }
    }

    private class RecordingProjectionDao(
        private val progressRows: List<DaoBudgetProgress>,
    ) : ProjectionDao {
        var budgetProgressCalls = 0
        var observeFinancialVersionCalls = 0

        override suspend fun financialRecordCount() = 0
        override fun observeFinancialVersion(): Flow<Int> {
            observeFinancialVersionCalls++
            return flowOf(1)
        }
        override suspend fun dayTotals(fromDay: Long, toDay: Long, accountId: String?) = emptyList<DayTotals>()
        override suspend fun periodTotals(fromDay: Long, toDay: Long, accountId: String?) = PeriodTotals(0, 0)
        override suspend fun categoryTotals(type: String, fromDay: Long, toDay: Long, accountId: String?) = emptyList<CategoryTotal>()
        override suspend fun budgetProgress(monthStart: Long, nextMonthStart: Long, maxDay: Long): List<DaoBudgetProgress> {
            budgetProgressCalls++
            return progressRows
        }
        override suspend fun mapMarkers() = emptyList<MapImageMarker>()
        override suspend fun widgetCandidates(limit: Int) = emptyList<WidgetCandidate>()
        override suspend fun widgetCandidatesFast(limit: Int) = emptyList<WidgetCandidate>()
    }

    private class StubCategoryDao : CategoryDao {
        override suspend fun insert(category: CategoryEntity) = Unit
        override suspend fun update(category: CategoryEntity) = Unit
        override suspend fun findById(id: String): CategoryEntity? = null
        override fun observeAll(): Flow<List<CategoryEntity>> = flowOf(emptyList())
        override suspend fun listAll(): List<CategoryEntity> = emptyList()
        override suspend fun transactionReferenceCount(categoryId: String) = 0
        override suspend fun updateSortOrder(id: String, position: Int, updatedAt: Long) = 1
    }
}
