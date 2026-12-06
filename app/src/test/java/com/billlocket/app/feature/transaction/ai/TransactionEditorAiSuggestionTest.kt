package com.billlocket.app.feature.transaction.ai

import androidx.lifecycle.SavedStateHandle
import com.billlocket.app.domain.model.*
import com.billlocket.app.domain.port.*
import com.billlocket.app.domain.repository.*
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.domain.usecase.*
import com.billlocket.app.feature.transaction.MainDispatcherRule
import com.billlocket.app.feature.transaction.draft.*
import com.billlocket.app.feature.transaction.editor.*
import com.billlocket.app.feature.transaction.quickentry.*
import com.billlocket.app.perf.PerfFlags
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream
import kotlinx.coroutines.CancellationException

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TransactionEditorAiSuggestionTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val foodCategory = Category(
        id = CategoryId(BuiltInCategoryIds.FOOD),
        name = "Ăn uống",
        type = TransactionType.EXPENSE,
        colorArgb = 0xFFFFCC00,
        iconKey = "food",
        sortOrder = 0,
        isDefault = true,
        isArchived = false,
    )

    private val shoppingCategory = Category(
        id = CategoryId(BuiltInCategoryIds.SHOPPING),
        name = "Mua sắm",
        type = TransactionType.EXPENSE,
        colorArgb = 0xFFFF9900,
        iconKey = "shopping",
        sortOrder = 1,
        isDefault = false,
        isArchived = false,
    )

    private val salaryCategory = Category(
        id = CategoryId("salary-cat-id"),
        name = "Lương",
        type = TransactionType.INCOME,
        colorArgb = 0xFF00CC00,
        iconKey = "salary",
        sortOrder = 0,
        isDefault = true,
        isArchived = false,
    )

    private val defaultAccount = Account(
        id = AccountId("acc-cash-1"),
        name = "Tiền mặt",
        type = AccountType.CASH,
        openingBalance = Money(0L, CurrencyCode.of("VND")),
        sortOrder = 0,
        isArchived = false,
    )

    private fun sampleDraftImage(id: String, uri: String = "content://media/img_$id.jpg"): DraftImage = DraftImage(
        id = id,
        kind = DraftImageKind.STAGED,
        previewUri = uri,
        mediaUri = uri,
        operationId = "op-$id",
        mimeType = "image/jpeg",
        widthPx = 800,
        heightPx = 600,
        sizeBytes = 1024L,
        checksumSha256 = "hash-$id",
    )

    private fun createViewModel(
        draftStore: FakeDraftStore = FakeDraftStore(),
        engine: FakeSuggestionEngine = FakeSuggestionEngine(),
        initialDraft: TransactionDraft? = null,
        routeTxId: TransactionId? = null,
        existingTransactions: Map<TransactionId, TransactionDetails> = emptyMap(),
        receiptAssistant: ReceiptAssistant = FakeReceiptAssistant(),
        quickEntryAssistant: QuickEntryAssistant = FakeQuickEntryAssistant(),
    ): Pair<TransactionEditorViewModel, FakeSuggestionEngine> {
        val draftId = DraftId("test-draft-id")
        if (initialDraft != null) {
            draftStore.stored = initialDraft
        }

        val fakeTransactions = FakeTransactionRepository(existingTransactions)
        val fakeAccounts = FakeAccountRepository(listOf(defaultAccount))
        val fakeCategories = FakeCategoryRepository(listOf(foodCategory, shoppingCategory, salaryCategory))
        val fakeSettings = FakeSettingsRepository()
        val fakeMedia = FakeMediaStore()
        val fakeWidget = WidgetUpdatePort { Outcome.Success(Unit) }
        val bgScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined)
        val widgetScheduler = WidgetRefreshScheduler(fakeWidget, bgScope, debounceMs = 0L)
        val clock = Clock { 1700000000000L }

        val createWithMedia = CreateTransactionWithMedia(fakeTransactions, fakeMedia, widgetScheduler)
        val updateWithMedia = UpdateTransactionWithMedia(fakeTransactions, fakeMedia, widgetScheduler)
        val evalBudget = EvaluateBudgetThresholds(FakeBudgetRepository(), object : NotificationPort {
            override suspend fun publishBudgetThreshold(budgetId: String, percent: Int): Outcome<Unit> = Outcome.Success(Unit)
        }, clock)
        val budgetScheduler = BudgetThresholdScheduler(evalBudget, bgScope, debounceMs = 0L)

        val handleMap = mutableMapOf<String, Any>("draftId" to draftId.value)
        if (routeTxId != null) {
            handleMap["transactionId"] = routeTxId.value
        }

        val vm = TransactionEditorViewModel(
            savedStateHandle = SavedStateHandle(handleMap),
            drafts = draftStore,
            transactions = fakeTransactions,
            accountsRepository = fakeAccounts,
            categoriesRepository = fakeCategories,
            settingsRepository = fakeSettings,
            createTransaction = createWithMedia,
            updateTransaction = updateWithMedia,
            budgetThresholdScheduler = budgetScheduler,
            mediaStore = fakeMedia,
            clock = clock,
            suggestionEngine = engine,
            receiptAssistant = receiptAssistant,
            quickEntryAssistant = quickEntryAssistant,
        )

        return vm to engine
    }

    @Test
    fun `primary image triggers one analysis`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertEquals(1, engine.suggestCalls)
        val state = vm.state.value
        assertTrue(state.suggestionState is CategorySuggestionState.Suggested)
        val suggested = state.suggestionState as CategorySuggestionState.Suggested
        assertEquals(foodCategory.id, suggested.resolvedCategoryId)
    }

    @Test
    fun `repeated RefreshImages does not rerun same completed image`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertEquals(1, engine.suggestCalls)

        vm.onAction(TransactionEditorAction.RefreshImages)
        advanceUntilIdle()

        assertEquals(1, engine.suggestCalls)
    }

    @Test
    fun `restored draft result does not rerun`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
            analyzedPrimaryImageKey = "1:hash-1",
            suggestionSemanticKey = "FOOD_DRINK",
            suggestionConfidence = 0.85f,
            suggestionSupportingLabels = listOf("food"),
        )
        val engine = FakeSuggestionEngine()
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertEquals(0, engine.suggestCalls)
        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
    }

    @Test
    fun `failure does not block Save`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(shouldThrow = true)
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertNull(vm.state.value.fatalError)
        assertTrue(vm.state.value.canSave)
    }

    @Test
    fun `no suggestion does not block Save`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(suggestionToReturn = null)
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.NoSuggestion)
        assertTrue(vm.state.value.canSave)
    }

    @Test
    fun `manual category selection before result wins`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val deferred = CompletableDeferred<CategorySuggestion?>()
        val engine = FakeSuggestionEngine(deferred = deferred)
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)

        // Wait for draft restoration and for engine inference to begin
        testScheduler.runCurrent()
        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Analyzing)

        // User manually selects SHOPPING before the engine result arrives
        vm.onAction(TransactionEditorAction.CategorySelected(shoppingCategory.id))

        // Engine completes with a FOOD suggestion
        deferred.complete(CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food")))
        advanceUntilIdle()

        assertEquals(shoppingCategory.id, vm.state.value.selectedCategoryId)
        assertFalse(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
    }

    @Test
    fun `manual category selection after suggestion hides suggestion`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)

        // User manually picks shopping
        vm.onAction(TransactionEditorAction.CategorySelected(shoppingCategory.id))
        advanceUntilIdle()

        assertEquals(shoppingCategory.id, vm.state.value.selectedCategoryId)
        assertFalse(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
    }

    @Test
    fun `Apply changes category only after explicit action`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            categoryId = shoppingCategory.id,
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
        assertEquals(shoppingCategory.id, vm.state.value.selectedCategoryId)

        vm.onAction(TransactionEditorAction.ApplyCategorySuggestion)
        advanceUntilIdle()

        assertEquals(foodCategory.id, vm.state.value.selectedCategoryId)
        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Dismissed)
    }

    @Test
    fun `Dismiss prevents repeated display for same image`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)

        vm.onAction(TransactionEditorAction.DismissCategorySuggestion)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Dismissed)

        vm.onAction(TransactionEditorAction.RefreshImages)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Dismissed)
    }

    @Test
    fun `removing primary image invalidates stale result`() = runTest {
        val img1 = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(img1),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)

        vm.onAction(TransactionEditorAction.RemoveImage("1"))
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.NotRequested)
    }

    @Test
    fun `switching to INCOME suppresses suggestion`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)

        vm.onAction(TransactionEditorAction.TypeChanged(TransactionType.INCOME))
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.NotRequested)
    }

    @Test
    fun `manual selection persists through recreation`() = runTest {
        val image = sampleDraftImage("1")
        val draftStore = FakeDraftStore()
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm1, _) = createViewModel(draftStore = draftStore, engine = engine, initialDraft = draft)
        advanceUntilIdle()

        vm1.onAction(TransactionEditorAction.CategorySelected(shoppingCategory.id))
        advanceUntilIdle()

        assertTrue(draftStore.stored?.categoryWasManuallySelected == true)

        val engine2 = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm2, _) = createViewModel(draftStore = draftStore, engine = engine2, initialDraft = draftStore.stored)
        advanceUntilIdle()

        assertEquals(shoppingCategory.id, vm2.state.value.selectedCategoryId)
        assertFalse(vm2.state.value.suggestionState is CategorySuggestionState.Suggested)
    }

    @Test
    fun `existing transaction edit protects saved category`() = runTest {
        val image = sampleDraftImage("1")
        val txId = TransactionId("tx-saved-1")
        val existingTx = TransactionDetails(
            id = txId,
            type = TransactionType.EXPENSE,
            amount = Money(75000L, CurrencyCode.of("VND")),
            categoryId = shoppingCategory.id,
            accountId = defaultAccount.id,
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            note = "Bought clothes",
            images = listOf(
                TransactionImage(
                    id = TransactionImageId("img-1"),
                    mediaUri = image.mediaUri,
                    position = 0,
                    mimeType = "image/jpeg",
                    widthPx = 800,
                    heightPx = 600,
                    sizeBytes = 1024L,
                    capturedAt = null,
                    location = null,
                )
            ),
            deletedAt = null,
        )
        val draftStore = FakeDraftStore()
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(
            draftStore = draftStore,
            engine = engine,
            routeTxId = txId,
            existingTransactions = mapOf(txId to existingTx)
        )
        advanceUntilIdle()

        assertEquals(shoppingCategory.id, vm.state.value.selectedCategoryId)
        assertFalse(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
        assertTrue(draftStore.stored?.categoryWasManuallySelected == true)
    }

    @Test
    fun `switching from INCOME to EXPENSE triggers analysis sequentially`() = runTest {
        val image = sampleDraftImage("1")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.INCOME,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.NotRequested)

        vm.onAction(TransactionEditorAction.TypeChanged(TransactionType.EXPENSE))
        advanceUntilIdle()

        assertEquals(TransactionType.EXPENSE, vm.state.value.type)
        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
    }

    @Test
    fun `changing type clears manual dismissal and restores cached suggestion`() = runTest {
        val image = sampleDraftImage("1")
        val imageKey = "1:hash-1"
        val draftStore = FakeDraftStore()
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            categoryId = shoppingCategory.id,
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
            analyzedPrimaryImageKey = imageKey,
            suggestionSemanticKey = SemanticCategoryKey.FOOD_DRINK.name,
            suggestionConfidence = 0.85f,
            suggestionSupportingLabels = listOf("food"),
            suggestionDismissedForImageKey = imageKey,
            categoryWasManuallySelected = true,
        )
        val (vm, engine) = createViewModel(draftStore = draftStore, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Dismissed)

        vm.onAction(TransactionEditorAction.TypeChanged(TransactionType.INCOME))
        advanceUntilIdle()
        vm.onAction(TransactionEditorAction.TypeChanged(TransactionType.EXPENSE))
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
        assertNull(draftStore.stored?.suggestionDismissedForImageKey)
        assertFalse(draftStore.stored?.categoryWasManuallySelected ?: true)
        assertEquals(0, engine.suggestCalls)
    }

    @Test
    fun `cancellation is not persisted as a completed no-suggestion result`() = runTest {
        val image = sampleDraftImage("1")
        val draftStore = FakeDraftStore()
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(shouldCancel = true)
        val (vm, _) = createViewModel(draftStore = draftStore, engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Analyzing)
        assertNull(draftStore.stored?.analyzedPrimaryImageKey)
    }

    @Test
    fun `reordering images triggers analysis for new primary image`() = runTest {
        val img1 = sampleDraftImage("1", "content://media/1.jpg")
        val img2 = sampleDraftImage("2", "content://media/2.jpg")
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(img1, img2),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertEquals(1, engine.suggestCalls)

        vm.onAction(TransactionEditorAction.MoveImage(1, 0))
        advanceUntilIdle()

        assertEquals(2, engine.suggestCalls)
        val primary = vm.state.value.images.first()
        assertEquals("2", primary.id)
    }

    @Test
    fun `dismissal preserves financial fields and does not mark dirty`() = runTest {
        val image = sampleDraftImage("1")
        val draftStore = FakeDraftStore()
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "150000",
            note = "Important note",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            dirty = false,
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(draftStore = draftStore, engine = engine, initialDraft = draft)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
        assertFalse(vm.state.value.dirty)

        vm.onAction(TransactionEditorAction.DismissCategorySuggestion)
        advanceUntilIdle()

        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Dismissed)
        assertFalse(vm.state.value.dirty)
        assertEquals("150000", draftStore.stored?.amountText)
        assertEquals("Important note", draftStore.stored?.note)
        assertNotNull(draftStore.stored?.suggestionDismissedForImageKey)
    }

    @Test
    fun `AI metadata update cannot overwrite newer amount and note user edits`() = runTest {
        val image = sampleDraftImage("1")
        val draftStore = FakeDraftStore()
        val draft = TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = "50000",
            note = "Initial note",
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = listOf(image),
            updatedAtEpochMillis = 1700000000000L,
        )
        val engine = FakeSuggestionEngine(
            CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food"))
        )
        val (vm, _) = createViewModel(draftStore = draftStore, engine = engine, initialDraft = draft)

        vm.onAction(TransactionEditorAction.AmountChanged("200000"))
        vm.onAction(TransactionEditorAction.NoteChanged("Updated note"))
        advanceUntilIdle()

        assertEquals("200000", draftStore.stored?.amountText)
        assertEquals("Updated note", draftStore.stored?.note)
    }

    private fun newExpenseDraft(amountText: String = "", note: String = "", images: List<DraftImage> = listOf(sampleDraftImage("1"))) =
        TransactionDraft(
            id = DraftId("test-draft-id"),
            type = TransactionType.EXPENSE,
            amountText = amountText,
            note = note,
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            images = images,
            updatedAtEpochMillis = 1700000000000L,
        )

    private fun receipt(
        amount: Long? = 174_960L,
        categoryId: CategoryId? = shoppingCategory.id,
        note: String? = "Bún chả",
        needsReview: Boolean = false,
    ) = ReceiptAnalysis.Success(
        ReceiptSuggestion(
            documentKind = ReceiptDocumentKind.RECEIPT,
            amount = amount,
            amountSource = ReceiptAmountSource.PRINTED.takeIf { amount != null },
            needsReview = needsReview,
            warnings = emptyList(),
            categoryId = categoryId,
            noteSuggestion = note,
            merchant = null,
        )
    )

    @Test
    fun `receipt assistant is not called when disabled`() = runTest {
        val assistant = FakeReceiptAssistant(available = false, result = receipt())
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        assertEquals(0, assistant.calls)
        assertEquals(ReceiptSuggestionState.Idle, vm.state.value.receiptState)
        assertEquals("", vm.state.value.amountText)
    }

    @Test
    fun `receipt amount fills an untouched empty amount`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val draftStore = FakeDraftStore()
        val (vm, _) = createViewModel(draftStore = draftStore, initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        assertEquals(1, assistant.calls)
        assertEquals("174960", vm.state.value.amountText)
        assertEquals("174960", draftStore.stored?.amountText)
        val ready = vm.state.value.receiptState as ReceiptSuggestionState.Ready
        assertTrue(ready.amountAutoFilled)
        assertTrue(ready.categoryOffered)
        // Category and note still need an explicit tap.
        assertEquals(foodCategory.id, vm.state.value.selectedCategoryId)
        assertEquals("", vm.state.value.note)
    }

    @Test
    fun `receipt amount never overwrites an amount the user already has`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(amountText = "50000"), receiptAssistant = assistant)
        advanceUntilIdle()

        assertEquals("50000", vm.state.value.amountText)
        val ready = vm.state.value.receiptState as ReceiptSuggestionState.Ready
        assertFalse(ready.amountApplied)

        vm.onAction(TransactionEditorAction.ApplyReceiptAmount)
        advanceUntilIdle()

        assertEquals("174960", vm.state.value.amountText)
        assertTrue((vm.state.value.receiptState as ReceiptSuggestionState.Ready).amountApplied)
    }

    @Test
    fun `typing before the answer arrives keeps the typed amount`() = runTest {
        val gate = CompletableDeferred<ReceiptAnalysis>()
        val assistant = FakeReceiptAssistant(available = true, deferred = gate)
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()
        assertTrue(vm.state.value.receiptState is ReceiptSuggestionState.Reading)

        vm.onAction(TransactionEditorAction.AmountChanged("120000"))
        gate.complete(receipt())
        advanceUntilIdle()

        assertEquals("120000", vm.state.value.amountText)
    }

    @Test
    fun `applying receipt category and note`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(note = "Trưa"), receiptAssistant = assistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.ApplyReceiptCategory)
        vm.onAction(TransactionEditorAction.ApplyReceiptNote)
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(shoppingCategory.id, state.selectedCategoryId)
        assertEquals("Trưa Bún chả", state.note)
        val ready = state.receiptState as ReceiptSuggestionState.Ready
        assertTrue(ready.categoryApplied && ready.noteApplied && !ready.categoryOffered)
        assertFalse(state.suggestionState is CategorySuggestionState.Suggested)
    }

    @Test
    fun `server category replaces the on-device suggestion card`() = runTest {
        val engine = FakeSuggestionEngine(CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food")))
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val (vm, _) = createViewModel(engine = engine, initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        assertTrue(vm.state.value.receiptState.replacesOnDeviceCategory)
    }

    @Test
    fun `N1 optimized skips parallel ML Kit when AI server is available`() = runTest {
        PerfFlags.overrideAiImagePipelineOptimized(true)
        val engine = FakeSuggestionEngine(CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food")))
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val (vm, _) = createViewModel(engine = engine, initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        assertEquals(1, assistant.calls)
        assertEquals(0, engine.suggestCalls)
        assertTrue(vm.state.value.receiptState is ReceiptSuggestionState.Ready)
    }

    @Test
    fun `N1 optimized falls back to ML Kit when AI server fails`() = runTest {
        PerfFlags.overrideAiImagePipelineOptimized(true)
        val engine = FakeSuggestionEngine(CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food")))
        val assistant = FakeReceiptAssistant(available = true, result = ReceiptAnalysis.Failed(ReceiptFailure.NETWORK))
        val (vm, _) = createViewModel(engine = engine, initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        assertEquals(1, assistant.calls)
        assertEquals(1, engine.suggestCalls)
        assertTrue(vm.state.value.suggestionState is CategorySuggestionState.Suggested)
    }

    @Test
    fun `N1 legacy keeps parallel ML Kit alongside AI server`() = runTest {
        PerfFlags.overrideAiImagePipelineOptimized(false)
        try {
            val engine = FakeSuggestionEngine(CategorySuggestion(SemanticCategoryKey.FOOD_DRINK, 0.85f, listOf("food")))
            val assistant = FakeReceiptAssistant(available = true, result = receipt())
            val (_, _) = createViewModel(engine = engine, initialDraft = newExpenseDraft(), receiptAssistant = assistant)
            advanceUntilIdle()

            assertEquals(1, assistant.calls)
            assertEquals(1, engine.suggestCalls)
        } finally {
            PerfFlags.overrideAiImagePipelineOptimized(true)
        }
    }

    @Test
    fun `manual category choice withdraws the receipt category`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.CategorySelected(foodCategory.id))
        vm.onAction(TransactionEditorAction.ApplyReceiptCategory)
        advanceUntilIdle()

        assertEquals(foodCategory.id, vm.state.value.selectedCategoryId)
        assertFalse((vm.state.value.receiptState as ReceiptSuggestionState.Ready).categoryOffered)
    }

    @Test
    fun `receipt is read once per photo`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.RefreshImages)
        vm.onAction(TransactionEditorAction.DismissReceiptSuggestion)
        vm.onAction(TransactionEditorAction.RefreshImages)
        advanceUntilIdle()

        assertEquals(1, assistant.calls)
        assertTrue(vm.state.value.receiptState is ReceiptSuggestionState.Dismissed)
    }

    @Test
    fun `income and saved transactions are never sent`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = receipt())
        val (vm, _) = createViewModel(
            initialDraft = newExpenseDraft().copy(type = TransactionType.INCOME),
            receiptAssistant = assistant,
        )
        advanceUntilIdle()
        assertEquals(0, assistant.calls)

        vm.onAction(TransactionEditorAction.TypeChanged(TransactionType.EXPENSE))
        advanceUntilIdle()
        assertEquals(1, assistant.calls)

        vm.onAction(TransactionEditorAction.TypeChanged(TransactionType.INCOME))
        advanceUntilIdle()
        assertEquals(ReceiptSuggestionState.Idle, vm.state.value.receiptState)

        val txId = TransactionId("tx-saved-2")
        val saved = TransactionDetails(
            id = txId,
            type = TransactionType.EXPENSE,
            amount = Money(75000L, CurrencyCode.of("VND")),
            categoryId = shoppingCategory.id,
            accountId = defaultAccount.id,
            occurred = InstantAtZone(1700000000000L, 19680L, "Asia/Ho_Chi_Minh"),
            note = null,
            images = listOf(
                TransactionImage(TransactionImageId("img-9"), "content://media/img_9.jpg", 0, "image/jpeg", 800, 600, 1024L, null, null)
            ),
            deletedAt = null,
        )
        val editAssistant = FakeReceiptAssistant(available = true, result = receipt())
        createViewModel(routeTxId = txId, existingTransactions = mapOf(txId to saved), receiptAssistant = editAssistant)
        advanceUntilIdle()
        assertEquals(0, editAssistant.calls)
    }

    @Test
    fun `receipt failure leaves the form untouched`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = ReceiptAnalysis.Failed(ReceiptFailure.UNAUTHORIZED))
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(ReceiptSuggestionState.Failed("1:hash-1", ReceiptFailure.UNAUTHORIZED), state.receiptState)
        assertEquals("", state.amountText)
        assertEquals(foodCategory.id, state.selectedCategoryId)
    }

    @Test
    fun `photo without an amount still offers category and note`() = runTest {
        val assistant = FakeReceiptAssistant(available = true, result = receipt(amount = null, note = "Phở bò tái"))
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(), receiptAssistant = assistant)
        advanceUntilIdle()

        assertEquals("", vm.state.value.amountText)
        val ready = vm.state.value.receiptState as ReceiptSuggestionState.Ready
        assertFalse(ready.amountApplied)
        assertTrue(ready.categoryOffered)
        assertEquals("Phở bò tái", ready.suggestion.noteSuggestion)
    }
    // Clock 1700000000000 is 2023-11-15 in Asia/Ho_Chi_Minh, so "hôm qua" is epoch day 19675.
    @Test
    fun `quick entry with the server fills the form and can be undone`() = runTest {
        PerfFlags.overrideQuickEntryRuleFirst(false)
        try {
            val assistant = FakeQuickEntryAssistant(
                available = true,
                result = QuickEntryAnalysis.Success(
                    QuickEntryParse(TransactionType.EXPENSE, 50_000L, shoppingCategory.id, defaultAccount.id, null, "Phở"),
                ),
            )
            val sentence = "Ăn phở 50 nghìn tiền mặt hôm qua"
            val (vm, _) = createViewModel(initialDraft = newExpenseDraft(note = sentence, images = emptyList()), quickEntryAssistant = assistant)
            advanceUntilIdle()
            val before = vm.state.value

            vm.onAction(TransactionEditorAction.QuickEntry(sentence, QuickEntrySource.NOTE))
            advanceUntilIdle()

            val state = vm.state.value
            assertEquals(sentence, assistant.lastText)
            assertEquals("50000", state.amountText)
            assertEquals(shoppingCategory.id, state.selectedCategoryId)
            assertEquals("Phở", state.note)
            assertEquals(19675L, state.occurred?.localDateEpochDay)
            val applied = state.quickEntryState as QuickEntryState.Applied
            assertTrue(applied.usedServer && applied.canUndo)
            assertTrue(applied.filled.containsAll(setOf(QuickEntryField.AMOUNT, QuickEntryField.CATEGORY, QuickEntryField.DATE, QuickEntryField.NOTE)))
            assertFalse(QuickEntryField.TYPE in applied.filled)

            vm.onAction(TransactionEditorAction.UndoQuickEntry)
            advanceUntilIdle()

            val undone = vm.state.value
            assertEquals(before.amountText, undone.amountText)
            assertEquals(before.selectedCategoryId, undone.selectedCategoryId)
            assertEquals(sentence, undone.note)
            assertEquals(before.occurred, undone.occurred)
            assertEquals(QuickEntryState.Idle, undone.quickEntryState)
        } finally {
            PerfFlags.overrideQuickEntryRuleFirst(true)
        }
    }

    @Test
    fun `N2 quickEntryRuleFirst bypasses server when local rules are confident`() = runTest {
        PerfFlags.overrideQuickEntryRuleFirst(true)
        val assistant = FakeQuickEntryAssistant(
            available = true,
            result = QuickEntryAnalysis.Success(
                QuickEntryParse(TransactionType.EXPENSE, 50_000L, shoppingCategory.id, defaultAccount.id, null, "Server"),
            ),
        )
        val sentence = "Mua sắm shopee 250k hôm qua tiền mặt"
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(images = emptyList()), quickEntryAssistant = assistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.QuickEntry(sentence, QuickEntrySource.NOTE))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(0, assistant.calls)
        assertEquals("250000", state.amountText)
        assertEquals(shoppingCategory.id, state.selectedCategoryId)
        assertEquals(19675L, state.occurred?.localDateEpochDay)
        val applied = state.quickEntryState as QuickEntryState.Applied
        assertFalse(applied.usedServer)
        assertNull(applied.failure)
    }

    @Test
    fun `N2 quickEntryRuleFirst falls back to server when sentence is ambiguous`() = runTest {
        PerfFlags.overrideQuickEntryRuleFirst(true)
        val assistant = FakeQuickEntryAssistant(
            available = true,
            result = QuickEntryAnalysis.Success(
                QuickEntryParse(TransactionType.EXPENSE, 25_000L, foodCategory.id, defaultAccount.id, null, "Trà sữa"),
            ),
        )
        val sentence = "Chi linh tinh hai lăm nghìn cho bạn"
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(images = emptyList()), quickEntryAssistant = assistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.QuickEntry(sentence, QuickEntrySource.NOTE))
        advanceUntilIdle()

        assertEquals(1, assistant.calls)
        val applied = vm.state.value.quickEntryState as QuickEntryState.Applied
        assertTrue(applied.usedServer)
    }

    @Test
    fun `quick entry without the server uses on-device rules`() = runTest {
        val assistant = FakeQuickEntryAssistant(available = false)
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(images = emptyList()), quickEntryAssistant = assistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.QuickEntry("nhận lương 12 triệu", QuickEntrySource.VOICE))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(0, assistant.calls)
        assertEquals(TransactionType.INCOME, state.type)
        assertEquals("12000000", state.amountText)
        assertEquals(salaryCategory.id, state.selectedCategoryId)
        // Offline, the spoken sentence becomes the note as plain dictation would.
        assertEquals("nhận lương 12 triệu", state.note)
        val applied = state.quickEntryState as QuickEntryState.Applied
        assertFalse(applied.usedServer)
        assertNull(applied.failure)
    }

    @Test
    fun `server failure falls back to the rules and says so`() = runTest {
        val assistant = FakeQuickEntryAssistant(available = true, result = QuickEntryAnalysis.Failed(ReceiptFailure.NETWORK))
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(note = "đổ xăng 80k", images = emptyList()), quickEntryAssistant = assistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.QuickEntry("đổ xăng 80k", QuickEntrySource.NOTE))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals("80000", state.amountText)
        assertEquals("đổ xăng 80k", state.note)
        val applied = state.quickEntryState as QuickEntryState.Applied
        assertEquals(ReceiptFailure.NETWORK, applied.failure)
        assertEquals(setOf(QuickEntryField.AMOUNT), applied.filled)
    }

    @Test
    fun `editing by hand after a quick entry removes undo`() = runTest {
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(images = emptyList()))
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.QuickEntry("cafe 45k", QuickEntrySource.VOICE))
        advanceUntilIdle()
        vm.onAction(TransactionEditorAction.AmountChanged("46000"))
        vm.onAction(TransactionEditorAction.UndoQuickEntry)
        advanceUntilIdle()

        assertEquals("46000", vm.state.value.amountText)
        assertFalse((vm.state.value.quickEntryState as QuickEntryState.Applied).canUndo)
    }

    @Test
    fun `receipt never overwrites a quick entry amount`() = runTest {
        val gate = CompletableDeferred<ReceiptAnalysis>()
        val receiptAssistant = FakeReceiptAssistant(available = true, deferred = gate)
        val (vm, _) = createViewModel(initialDraft = newExpenseDraft(), receiptAssistant = receiptAssistant)
        advanceUntilIdle()

        vm.onAction(TransactionEditorAction.QuickEntry("bún chả 90k", QuickEntrySource.VOICE))
        advanceUntilIdle()
        gate.complete(receipt())
        advanceUntilIdle()

        assertEquals("90000", vm.state.value.amountText)
        assertFalse((vm.state.value.receiptState as ReceiptSuggestionState.Ready).amountApplied)
    }
}

class FakeQuickEntryAssistant(
    var available: Boolean = false,
    var result: QuickEntryAnalysis = QuickEntryAnalysis.Failed(ReceiptFailure.NETWORK),
) : QuickEntryAssistant {
    var calls = 0
    var lastText: String? = null

    override suspend fun isAvailable(): Boolean = available

    override suspend fun parse(
        text: String,
        today: java.time.LocalDate,
        zoneId: String,
        categories: List<Category>,
        accounts: List<Account>,
    ): QuickEntryAnalysis {
        calls++
        lastText = text
        return result
    }
}

class FakeReceiptAssistant(
    var available: Boolean = false,
    var result: ReceiptAnalysis = ReceiptAnalysis.Failed(ReceiptFailure.NETWORK),
    private val deferred: CompletableDeferred<ReceiptAnalysis>? = null,
) : ReceiptAssistant {
    var calls = 0
    var lastCategories: List<Category> = emptyList()

    override suspend fun isAvailable(): Boolean = available

    override suspend fun analyze(imageKey: String, imageUri: String, categories: List<Category>): ReceiptAnalysis {
        calls++
        lastCategories = categories
        return deferred?.await() ?: result
    }
}

class FakeSuggestionEngine(
    private val suggestionToReturn: CategorySuggestion? = null,
    private val shouldThrow: Boolean = false,
    private val shouldCancel: Boolean = false,
    private val deferred: CompletableDeferred<CategorySuggestion?>? = null,
) : ImageCategorySuggestionEngine {
    var suggestCalls = 0

    override suspend fun suggest(imageUri: String): CategorySuggestion? {
        suggestCalls++
        if (shouldCancel) throw CancellationException("Obsolete inference")
        if (shouldThrow) throw RuntimeException("Inference failure")
        deferred?.let { return it.await() }
        return suggestionToReturn
    }
}

class FakeDraftStore : TransactionDraftStore {
    var stored: TransactionDraft? = null
    override suspend fun load(id: DraftId): TransactionDraft? = stored
    override suspend fun save(draft: TransactionDraft) { stored = draft }
    override suspend fun delete(id: DraftId) { stored = null }
    override suspend fun updateCategorySuggestionMetadata(
        id: DraftId,
        metadata: DraftCategorySuggestionMetadata,
    ) {
        stored = stored?.copy(
            analyzedPrimaryImageKey = metadata.analyzedPrimaryImageKey,
            suggestionSemanticKey = metadata.suggestionSemanticKey,
            suggestionConfidence = metadata.suggestionConfidence,
            suggestionSupportingLabels = metadata.suggestionSupportingLabels,
            suggestionDismissedForImageKey = metadata.suggestionDismissedForImageKey,
            categoryWasManuallySelected = metadata.categoryWasManuallySelected,
        )
    }
}

private class FakeCategoryRepository(private val items: List<Category>) : CategoryRepository {
    override fun observe(type: TransactionType?, includeArchived: Boolean): Flow<List<Category>> =
        flowOf(if (type != null) items.filter { it.type == type } else items)
    override suspend fun create(command: CreateCategoryCommand) = Outcome.Success(CategoryId("new-cat"))
    override suspend fun update(command: UpdateCategoryCommand) = Outcome.Success(Unit)
    override suspend fun archive(id: CategoryId) = Outcome.Success(Unit)
    override suspend fun reorder(type: TransactionType, ids: List<CategoryId>) = Outcome.Success(Unit)
}

private class FakeAccountRepository(private val items: List<Account>) : AccountRepository {
    override fun observeAll(includeArchived: Boolean) = flowOf(items)
    override fun observeAllDetails(includeArchived: Boolean) = flowOf(items.map { AccountDetails(it, it.openingBalance) })
    override fun observeDetails(id: AccountId) = flowOf(null)
    override fun observeBalance(id: AccountId) = flowOf(null)
    override fun observeNetWorth(): Flow<Money> = flowOf(Money(0L, CurrencyCode.of("VND")))
    override suspend fun create(command: CreateAccountCommand) = Outcome.Success(AccountId("new-acc"))
    override suspend fun update(command: UpdateAccountCommand) = Outcome.Success(Unit)
    override suspend fun archive(id: AccountId) = Outcome.Success(Unit)
    override suspend fun reorder(ids: List<AccountId>) = Outcome.Success(Unit)
}

private class FakeSettingsRepository : SettingsRepository {
    override val settings = flowOf(UserSettings())
    override suspend fun updateCurrency(code: String) = Outcome.Success(Unit)
    override suspend fun updateTheme(mode: ThemeMode) = Outcome.Success(Unit)
    override suspend fun updateAmountVisibility(value: AmountVisibility) = Outcome.Success(Unit)
    override suspend fun updateWidgetSettings(value: WidgetSettings) = Outcome.Success(Unit)
}

private class FakeTransactionRepository(
    private val existing: Map<TransactionId, TransactionDetails> = emptyMap()
) : TransactionRepository {
    override fun observe(id: TransactionId) = flowOf(existing[id])
    override fun observeCalendar(range: DateRange, filter: TransactionFilter) = flowOf(emptyList<CalendarDaySummary>())
    override fun observeRecapTransactions(range: DateRange) = flowOf(emptyList<TransactionDetails>())
    override fun observeMapPhotos(filter: TransactionFilter) = flowOf(emptyList<MapPhoto>())
    override fun observeWidgetPhoto(selection: WidgetSelection) = flowOf(null)
    override suspend fun widgetPhotoCandidates(limit: Int) = emptyList<WidgetPhoto>()
    override suspend fun page(filter: TransactionFilter, page: PageRequest) = Outcome.Success(Page(emptyList<TransactionSummary>(), null))
    override suspend fun create(command: CreateTransactionCommand) = Outcome.Success(TransactionId("tx-1"))
    override suspend fun update(command: UpdateTransactionCommand) = Outcome.Success(Unit)
    override suspend fun markDeleted(id: TransactionId, deletedAt: Long) = Outcome.Success(DeletedTransaction(id, deletedAt))
    override suspend fun restore(id: TransactionId) = Outcome.Success(Unit)
    override suspend fun purgeDeleted(id: TransactionId) = Outcome.Success(PurgedTransactionMedia(emptyList()))
}

private class FakeBudgetRepository : BudgetRepository {
    override fun observeMonth(monthStartEpochDay: Long) = flowOf(emptyList<BudgetProgress>())
    override suspend fun upsert(command: SaveBudgetCommand) = Outcome.Success(BudgetId("b1"))
    override suspend fun delete(id: BudgetId) = Outcome.Success(Unit)
    override suspend fun pendingThresholds(monthStartEpochDay: Long) = Outcome.Success(emptyList<ThresholdCrossing>())
    override suspend fun markThresholdDelivered(id: BudgetId, percent: Int, at: Long) = Outcome.Success(Unit)
    override suspend fun resetThresholdIfBelow(id: BudgetId, percent: Int) = Outcome.Success(Unit)
}

private class FakeMediaStore : MediaStorePort {
    override suspend fun stageCapture(operationId: MediaOperationId, imageId: MediaImageId) =
        Outcome.Success(StagedMedia(operationId, imageId))
    override suspend fun stageImport(operationId: MediaOperationId, imageId: MediaImageId, declaredMimeType: String?, input: InputStream) =
        Outcome.Success(StagedMedia(operationId, imageId))
    override suspend fun inspectDraft(staged: StagedMedia) = Outcome.Success(DraftInspection(100, 100, "image/jpeg", 0, false, null, null))
    override suspend fun normalize(staged: StagedMedia) = Outcome.Success(NormalizedMedia(staged, "content://uri", 100, 100, "image/jpeg", 100, "hash", null, null))
    override fun previewUri(staged: StagedMedia) = "content://preview"
    override suspend fun discardStaged(staged: StagedMedia) = Outcome.Success(Unit)
    override suspend fun promote(media: NormalizedMedia) = Outcome.Success(media.canonicalUri)
    override suspend fun markCommitted(staged: StagedMedia) = Outcome.Success(Unit)
    override suspend fun exists(canonicalUri: String) = true
    override suspend fun openRead(canonicalUri: String): Outcome<InputStream> = Outcome.Success(ByteArrayInputStream(byteArrayOf(1)))
    override suspend fun moveToTrash(canonicalUri: String, operationId: MediaOperationId) = Outcome.Success(Unit)
    override suspend fun prepareShare(canonicalUri: String) = Outcome.Success(canonicalUri)
    override suspend fun reconcile(nowEpochMillis: Long) = Outcome.Success(MediaReconciliationReport(0, 0, 0, 0, 0))
    override suspend fun measureStorage() = Outcome.Success(MediaStorageUsage(0, 0, 0))
    override suspend fun deleteOwned(uris: List<String>) = Outcome.Success(Unit)
}
