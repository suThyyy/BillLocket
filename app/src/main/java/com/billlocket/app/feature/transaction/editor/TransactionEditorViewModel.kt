package com.billlocket.app.feature.transaction.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billlocket.app.domain.model.*
import com.billlocket.app.domain.port.Clock
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import com.billlocket.app.perf.PerfTrace
import com.billlocket.app.domain.port.MediaStorePort
import com.billlocket.app.domain.repository.*
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.domain.usecase.*
import com.billlocket.app.feature.transaction.ai.*
import com.billlocket.app.feature.transaction.draft.*
import com.billlocket.app.feature.transaction.quickentry.*
import com.billlocket.app.feature.transaction.voice.VoiceNoteTextMerger
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.*
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TransactionEditorState(
    val draftId: DraftId,
    val sourceTransactionId: TransactionId? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val selectedCategoryId: CategoryId? = null,
    val selectedAccountId: AccountId? = null,
    val note: String = "",
    val occurred: InstantAtZone? = null,
    val images: List<DraftImage> = emptyList(),
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val currency: CurrencyCode = CurrencyCode.of("VND"),
    val fieldErrors: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val dirty: Boolean = false,
    val showDiscardConfirmation: Boolean = false,
    val fatalError: String? = null,
    val suggestionState: CategorySuggestionState = CategorySuggestionState.NotRequested,
    val receiptState: ReceiptSuggestionState = ReceiptSuggestionState.Idle,
    val quickEntryState: QuickEntryState = QuickEntryState.Idle,
) {
    val canSave: Boolean
        get() = !isLoading && !isSaving && fatalError == null && amountText.isNotBlank() &&
            selectedCategoryId != null && selectedAccountId != null
}

sealed interface TransactionEditorAction {
    data class TypeChanged(val value: TransactionType) : TransactionEditorAction
    data class AmountChanged(val value: String) : TransactionEditorAction
    data class CategorySelected(val id: CategoryId) : TransactionEditorAction
    data class AccountSelected(val id: AccountId) : TransactionEditorAction
    data class NoteChanged(val value: String) : TransactionEditorAction
    data class DateSelected(val epochDay: Long) : TransactionEditorAction
    data class TimeSelected(val hour: Int, val minute: Int) : TransactionEditorAction
    data class RemoveImage(val id: String) : TransactionEditorAction
    data class MoveImage(val from: Int, val to: Int) : TransactionEditorAction
    data object AddImages : TransactionEditorAction
    data object RefreshImages : TransactionEditorAction
    data object PickDate : TransactionEditorAction
    data object PickTime : TransactionEditorAction
    data object ApplyCategorySuggestion : TransactionEditorAction
    data object DismissCategorySuggestion : TransactionEditorAction
    data object ApplyReceiptAmount : TransactionEditorAction
    data object ApplyReceiptCategory : TransactionEditorAction
    data object ApplyReceiptNote : TransactionEditorAction
    data object DismissReceiptSuggestion : TransactionEditorAction
    /** Fill the form from one typed or spoken sentence (docs/06-ky-thuat/20 §3). */
    data class QuickEntry(val text: String, val source: QuickEntrySource) : TransactionEditorAction
    data object UndoQuickEntry : TransactionEditorAction
    data object DismissQuickEntry : TransactionEditorAction
    data object Save : TransactionEditorAction
    data object Back : TransactionEditorAction
    data object KeepEditing : TransactionEditorAction
    data object Discard : TransactionEditorAction
}

sealed interface TransactionEditorEffect {
    data object LaunchDatePicker : TransactionEditorEffect
    data object LaunchTimePicker : TransactionEditorEffect
    data class NavigateCapture(val draftId: DraftId) : TransactionEditorEffect
    data class NavigateDetail(val transactionId: TransactionId, val edited: Boolean) : TransactionEditorEffect
    data object NavigateBack : TransactionEditorEffect
}

@HiltViewModel
class TransactionEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val drafts: TransactionDraftStore,
    private val transactions: TransactionRepository,
    private val accountsRepository: AccountRepository,
    private val categoriesRepository: CategoryRepository,
    private val settingsRepository: SettingsRepository,
    private val createTransaction: CreateTransactionWithMedia,
    private val updateTransaction: UpdateTransactionWithMedia,
    private val budgetThresholdScheduler: BudgetThresholdScheduler,
    private val mediaStore: MediaStorePort,
    private val clock: Clock,
    private val suggestionEngine: ImageCategorySuggestionEngine,
    private val receiptAssistant: ReceiptAssistant,
    private val quickEntryAssistant: QuickEntryAssistant,
) : ViewModel() {
    private val draftId = DraftId(checkNotNull(savedStateHandle["draftId"]))
    private val routeTransactionId = savedStateHandle.get<String>("transactionId")?.let(::TransactionId)
    private val _state = MutableStateFlow(TransactionEditorState(draftId))
    val state = _state.asStateFlow()
    private val effectChannel = Channel<TransactionEditorEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private var categoryWasManuallySelected = false
    private var analysisJob: Job? = null
    private var cachedAnalyzedImageKey: String? = null
    private var cachedSemanticKey: String? = null
    private var cachedConfidence: Float? = null
    private var cachedSupportingLabels: List<String> = emptyList()
    private var cachedDismissedImageKey: String? = null
    private var receiptJob: Job? = null
    // Set once the user types an amount (or a restored draft has one); server amounts never overwrite it.
    private var amountWasEdited = false
    private var quickEntryJob: Job? = null
    private var quickEntryUndo: QuickEntryUndo? = null

    private var lastUsedCategoryName: String? = null
    private var lastUsedAccountName: String? = null
    private var baseline: FormBaseline? = null

    /** The form as it was right before a quick entry filled it. */
    private data class QuickEntryUndo(
        val type: TransactionType,
        val amountText: String,
        val categoryId: CategoryId?,
        val accountId: AccountId?,
        val note: String,
        val occurred: InstantAtZone?,
        val amountWasEdited: Boolean,
        val categoryWasManuallySelected: Boolean,
        val dismissedImageKey: String?,
    )

    private data class FormBaseline(
        val type: TransactionType,
        val amountText: String,
        val categoryId: CategoryId?,
        val accountId: AccountId?,
        val note: String,
        val occurredEpochMillis: Long?,
        val imageIds: List<String>,
    )

    private fun isFormDirty(current: TransactionEditorState = _state.value): Boolean {
        val b = baseline ?: return current.dirty
        if (current.sourceTransactionId == null) {
            return current.amountText.isNotBlank() || current.note.isNotBlank() || current.images.isNotEmpty()
        }
        val amountChanged = current.amountText.trim() != b.amountText.trim()
        val typeChanged = current.type != b.type
        val categoryChanged = current.selectedCategoryId != b.categoryId
        val accountChanged = current.selectedAccountId != b.accountId
        val noteChanged = current.note.trim() != b.note.trim()
        val dateChanged = current.occurred?.epochMillis != b.occurredEpochMillis
        val imagesChanged = current.images.map { it.id } != b.imageIds
        return amountChanged || typeChanged || categoryChanged || accountChanged || noteChanged || dateChanged || imagesChanged
    }
    private fun resolveDefaults(
        type: TransactionType,
        currentCat: CategoryId?,
        currentAcc: AccountId?,
        categories: List<Category>,
        accounts: List<Account>,
    ): Pair<CategoryId?, AccountId?> {
        val compatible = categories.filter { it.type == type }
        val defaultCat = compatible.firstOrNull { it.isDefault }?.id ?: compatible.firstOrNull()?.id
        val lastUsedCatId = lastUsedCategoryName?.let { name -> compatible.firstOrNull { it.name == name }?.id }
        val resolvedCat = currentCat?.takeIf { id -> compatible.any { it.id == id } }
            ?: lastUsedCatId
            ?: defaultCat

        val primaryAccount = accounts.firstOrNull { it.type == AccountType.CASH }?.id ?: accounts.firstOrNull()?.id
        val lastUsedAccId = lastUsedAccountName?.let { name -> accounts.firstOrNull { it.name == name }?.id }
        val resolvedAcc = currentAcc?.takeIf { id -> accounts.any { it.id == id } }
            ?: primaryAccount
            ?: lastUsedAccId
            ?: accounts.firstOrNull()?.id

        return resolvedCat to resolvedAcc
    }

    init {
        viewModelScope.launch {
            val todayEpochDay = Instant.ofEpochMilli(clock.nowEpochMillis()).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
            val recentOutcome = transactions.page(TransactionFilter(range = DateRange(0L, todayEpochDay)), PageRequest(10))
            if (recentOutcome is Outcome.Success) {
                val lastExpense = recentOutcome.value.items.firstOrNull { it.type == TransactionType.EXPENSE }
                lastUsedCategoryName = lastExpense?.categoryName
                lastUsedAccountName = recentOutcome.value.items.firstOrNull()?.accountName
            }
            restoreDraft()
        }
        viewModelScope.launch {
            combine(
                accountsRepository.observeAll(),
                categoriesRepository.observe(),
                settingsRepository.settings,
            ) { accounts, categories, settings -> Triple(accounts, categories, settings.currency) }
                .collect { (accounts, categories, currency) ->
                    val current = _state.value
                    val (resolvedCat, resolvedAcc) = resolveDefaults(
                        current.type,
                        current.selectedCategoryId,
                        current.selectedAccountId,
                        categories,
                        accounts,
                    )
                    var nextSuggestionState = current.suggestionState
                    val curPrimary = primaryImageKey(current.images)
                    if (cachedSemanticKey != null && !categoryWasManuallySelected && curPrimary != null && curPrimary == cachedAnalyzedImageKey && curPrimary != cachedDismissedImageKey) {
                        val semanticKey = runCatching { SemanticCategoryKey.valueOf(cachedSemanticKey!!) }.getOrNull()
                        if (semanticKey != null && current.type == TransactionType.EXPENSE) {
                            val resolved = CategoryResolver.resolve(semanticKey, categories, current.type)
                            if (resolved != null) {
                                nextSuggestionState = CategorySuggestionState.Suggested(
                                    imageKey = curPrimary,
                                    suggestion = CategorySuggestion(
                                        semanticKey = semanticKey,
                                        confidence = cachedConfidence ?: 1.0f,
                                        supportingLabels = cachedSupportingLabels,
                                    ),
                                    resolvedCategoryId = resolved.id,
                                )
                            }
                        }
                    } else if (nextSuggestionState is CategorySuggestionState.Suggested) {
                        val stillValid = CategoryResolver.resolve(
                            nextSuggestionState.suggestion.semanticKey,
                            categories,
                            current.type,
                        )
                        if (stillValid == null || stillValid.id != nextSuggestionState.resolvedCategoryId) {
                            nextSuggestionState = if (stillValid != null) {
                                nextSuggestionState.copy(resolvedCategoryId = stillValid.id)
                            } else {
                                CategorySuggestionState.NoSuggestion(nextSuggestionState.imageKey)
                            }
                        }
                    }
                    _state.value = current.copy(
                        accounts = accounts,
                        categories = categories,
                        currency = currency,
                        selectedAccountId = resolvedAcc,
                        selectedCategoryId = resolvedCat,
                        suggestionState = nextSuggestionState,
                    )
                    if (categories.isNotEmpty() && nextSuggestionState is CategorySuggestionState.NotRequested && current.images.isNotEmpty()) {
                        checkAndTriggerAnalysis(current.images)
                    }
                    if (categories.isNotEmpty() && _state.value.receiptState is ReceiptSuggestionState.Idle) {
                        checkAndTriggerReceipt(_state.value.images)
                    }
                }
        }
    }

    fun onAction(action: TransactionEditorAction) {
        if (action.editsForm()) lockQuickEntryUndo()
        when (action) {
            is TransactionEditorAction.TypeChanged -> viewModelScope.launch {
                if (action.value == _state.value.type) return@launch
                analysisJob?.cancel()
                analysisJob = null
                categoryWasManuallySelected = false
                cachedDismissedImageKey = null
                mutateNow {
                    val compatible = categories.filter { it.type == action.value }
                    val defaultCat = compatible.firstOrNull { it.isDefault }?.id ?: compatible.firstOrNull()?.id
                    copy(
                        type = action.value,
                        selectedCategoryId = defaultCat,
                        fieldErrors = fieldErrors - "category",
                        suggestionState = CategorySuggestionState.NotRequested,
                    )
                }
                if (_state.value.type == TransactionType.EXPENSE) {
                    checkAndTriggerAnalysis(_state.value.images)
                }
                checkAndTriggerReceipt(_state.value.images)
            }
            is TransactionEditorAction.AmountChanged -> if (action.value.length <= 18) {
                amountWasEdited = true
                mutate { copy(amountText = action.value, fieldErrors = fieldErrors - "amount") }
            }
            is TransactionEditorAction.CategorySelected -> {
                categoryWasManuallySelected = true
                analysisJob?.cancel()
                analysisJob = null
                val currentKey = primaryImageKey(_state.value.images)
                if (currentKey != null) {
                    cachedDismissedImageKey = currentKey
                }
                mutate {
                    copy(
                        selectedCategoryId = action.id,
                        fieldErrors = fieldErrors - "category",
                        suggestionState = if (currentKey != null) CategorySuggestionState.Dismissed(currentKey) else CategorySuggestionState.NotRequested,
                        receiptState = (receiptState as? ReceiptSuggestionState.Ready)?.copy(categoryOffered = false) ?: receiptState,
                    )
                }
            }
            is TransactionEditorAction.AccountSelected -> mutate {
                copy(selectedAccountId = action.id, fieldErrors = fieldErrors - "account")
            }
            is TransactionEditorAction.NoteChanged -> if (action.value.length <= 500) mutate { copy(note = action.value) }
            is TransactionEditorAction.DateSelected -> mutate { copy(occurred = occurred?.withDate(action.epochDay), fieldErrors = fieldErrors - "date") }
            is TransactionEditorAction.TimeSelected -> mutate { copy(occurred = occurred?.withTime(action.hour, action.minute)) }
            is TransactionEditorAction.RemoveImage -> removeImage(action.id)
            is TransactionEditorAction.MoveImage -> moveImage(action.from, action.to)
            TransactionEditorAction.AddImages -> emit(TransactionEditorEffect.NavigateCapture(draftId))
            TransactionEditorAction.RefreshImages -> refreshImages()
            TransactionEditorAction.PickDate -> emit(TransactionEditorEffect.LaunchDatePicker)
            TransactionEditorAction.PickTime -> emit(TransactionEditorEffect.LaunchTimePicker)
            TransactionEditorAction.ApplyCategorySuggestion -> applyCategorySuggestion()
            TransactionEditorAction.DismissCategorySuggestion -> dismissCategorySuggestion()
            TransactionEditorAction.ApplyReceiptAmount -> applyReceiptAmount()
            TransactionEditorAction.ApplyReceiptCategory -> applyReceiptCategory()
            TransactionEditorAction.ApplyReceiptNote -> applyReceiptNote()
            TransactionEditorAction.DismissReceiptSuggestion -> _state.update { current ->
                current.receiptState.imageKey?.let { current.copy(receiptState = ReceiptSuggestionState.Dismissed(it)) } ?: current
            }
            is TransactionEditorAction.QuickEntry -> startQuickEntry(action.text, action.source)
            TransactionEditorAction.UndoQuickEntry -> undoQuickEntry()
            TransactionEditorAction.DismissQuickEntry -> {
                quickEntryUndo = null
                _state.update { it.copy(quickEntryState = QuickEntryState.Idle) }
            }
            TransactionEditorAction.Save -> save()
            TransactionEditorAction.Back -> {
                if (isFormDirty()) _state.value = _state.value.copy(showDiscardConfirmation = true)
                else emit(TransactionEditorEffect.NavigateBack)
            }
            TransactionEditorAction.KeepEditing -> _state.value = _state.value.copy(showDiscardConfirmation = false)
            TransactionEditorAction.Discard -> discard()
        }
    }

    private suspend fun restoreDraft() {
        var draft = drafts.load(draftId)
        if (draft == null && routeTransactionId != null) {
            val existing = transactions.observe(routeTransactionId).first()
            if (existing == null || existing.deletedAt != null) {
                _state.value = _state.value.copy(isLoading = false, fatalError = "Không tìm thấy giao dịch")
                return
            }
            draft = existing.toDraft(draftId, clock.nowEpochMillis())
            drafts.save(draft)
        }
        if (draft == null) {
            draft = newDraft()
            drafts.save(draft)
        }
        val verifiedImages = draft.images.map { image ->
            val exists = when (image.kind) {
                DraftImageKind.EXISTING -> mediaStore.exists(image.mediaUri)
                DraftImageKind.STAGED -> image.stagedMedia()?.let { mediaStore.inspectDraft(it) is Outcome.Success } == true
            }
            image.copy(isMissing = !exists)
        }
        val restored = draft.copy(images = verifiedImages)
        cachedAnalyzedImageKey = restored.analyzedPrimaryImageKey
        cachedSemanticKey = restored.suggestionSemanticKey
        cachedConfidence = restored.suggestionConfidence
        cachedSupportingLabels = restored.suggestionSupportingLabels
        cachedDismissedImageKey = restored.suggestionDismissedForImageKey
        categoryWasManuallySelected = categoryWasManuallySelected || restored.categoryWasManuallySelected
        amountWasEdited = amountWasEdited || restored.amountText.isNotBlank()
        drafts.save(restored)
        val current = _state.value
        val (resolvedCat, resolvedAcc) = if (current.categories.isNotEmpty() || current.accounts.isNotEmpty()) {
            resolveDefaults(
                restored.type,
                restored.categoryId,
                restored.accountId,
                current.categories,
                current.accounts,
            )
        } else {
            restored.categoryId to restored.accountId
        }
        baseline = FormBaseline(
            type = restored.type,
            amountText = restored.amountText,
            categoryId = resolvedCat,
            accountId = resolvedAcc,
            note = restored.note,
            occurredEpochMillis = restored.occurred?.epochMillis,
            imageIds = restored.images.map { it.id },
        )
        val initialDirty = if (restored.sourceTransactionId != null) false else restored.dirty
        _state.value = current.copy(
            sourceTransactionId = restored.sourceTransactionId,
            type = restored.type,
            amountText = restored.amountText,
            selectedCategoryId = resolvedCat,
            selectedAccountId = resolvedAcc,
            note = restored.note,
            occurred = restored.occurred,
            images = restored.images,
            dirty = initialDirty,
            isLoading = false,
        )
        checkAndTriggerAnalysis(restored.images)
        checkAndTriggerReceipt(restored.images)
    }

    private fun save() = viewModelScope.launch {
        if (_state.value.isSaving) return@launch
        val saveStartedAtNanos = System.nanoTime()
        val saveMode = PerfFlags.saveLabel
        val current = _state.value
        val amount = parseVndAmount(current.amountText)
        val account = current.accounts.firstOrNull { it.id == current.selectedAccountId }
        val category = current.categories.firstOrNull { it.id == current.selectedCategoryId }
        val zone = current.occurred?.zoneId?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
        val todayEpochDay = Instant.ofEpochMilli(clock.nowEpochMillis()).atZone(zone).toLocalDate().toEpochDay()
        val isFutureDate = current.occurred != null && current.occurred.localDateEpochDay > todayEpochDay
        val errors = buildMap {
            if (amount == null || amount <= 0) put("amount", "Số tiền phải lớn hơn 0")
            if (account == null) put("account", "Hãy chọn tài khoản")
            if (category == null) put("category", "Hãy chọn danh mục phù hợp")
            if (current.occurred == null) put("date", "Ngày giờ không hợp lệ")
            else if (isFutureDate) put("date", "Ngày giao dịch không thể lớn hơn hôm nay.")
            if (current.images.any { it.isMissing }) put("images", "Hãy xóa ảnh bị thiếu trước khi lưu")
        }
        if (errors.isNotEmpty()) {
            _state.value = current.copy(fieldErrors = errors)
            return@launch
        }
        _state.value = current.copy(isSaving = true, fieldErrors = emptyMap())
        val command = CreateTransactionCommand(
            type = current.type,
            amount = Money(requireNotNull(amount), current.currency),
            category = CategoryRef(requireNotNull(category).id, category.type, !category.isArchived),
            account = AccountRef(requireNotNull(account).id, account.type, !account.isArchived, account.openingBalance.currency),
            note = current.note.trim().takeIf(String::isNotEmpty),
            occurred = requireNotNull(current.occurred),
            images = emptyList(),
        )
        val sourceId = current.sourceTransactionId
        val result = PerfTrace.suspending(PerfTrace.SAVE) { if (sourceId == null) {
            val prepared = current.images.mapNotNull(DraftImage::asPrepared)
            createTransaction(command, prepared)
        } else {
            val ordered = current.images.mapNotNull { image ->
                image.asExistingInput()?.let(TransactionMediaUpdate::Existing)
                    ?: image.asPrepared()?.let(TransactionMediaUpdate::Prepared)
            }
            when (val updated = updateTransaction(
                UpdateTransactionCommand(
                    id = sourceId,
                    type = command.type,
                    amount = command.amount,
                    category = command.category,
                    account = command.account,
                    note = command.note,
                    occurred = command.occurred,
                    images = emptyList(),
                ),
                ordered,
            )) {
                is Outcome.Success -> Outcome.Success(sourceId)
                is Outcome.Failure -> updated
            }
        }.also { saved ->
            if (saved is Outcome.Success) {
                val monthStart = YearMonth.from(LocalDate.ofEpochDay(command.occurred.localDateEpochDay)).atDay(1).toEpochDay()
                budgetThresholdScheduler.schedule(monthStart)
            }
        } }
        when (result) {
            is Outcome.Success -> {
                drafts.delete(draftId)
                val elapsedMs = (System.nanoTime() - saveStartedAtNanos) / 1_000_000
                effectChannel.send(TransactionEditorEffect.NavigateDetail(result.value, sourceId != null))
                PerfStats.record("bấm Lưu→chi tiết", saveMode, elapsedMs, current.images.size)
            }
            is Outcome.Failure -> _state.value = _state.value.copy(
                isSaving = false,
                fieldErrors = mapOf("save" to "Không thể lưu giao dịch. Vui lòng thử lại."),
            )
        }
    }

    private fun removeImage(id: String) = viewModelScope.launch {
        val image = _state.value.images.firstOrNull { it.id == id }
        image?.stagedMedia()?.let { mediaStore.discardStaged(it) }
        val remaining = _state.value.images.filterNot { it.id == id }
        mutateNow { copy(images = remaining, fieldErrors = fieldErrors - "images") }
        checkAndTriggerAnalysis(remaining)
        checkAndTriggerReceipt(remaining)
    }

    private fun refreshImages() = viewModelScope.launch {
        drafts.load(draftId)?.let { draft ->
            _state.update { it.copy(images = draft.images, dirty = draft.dirty) }
            checkAndTriggerAnalysis(draft.images)
            checkAndTriggerReceipt(draft.images)
        }
    }

    private fun moveImage(from: Int, to: Int) = viewModelScope.launch {
        val images = _state.value.images
        if (from !in images.indices || to !in images.indices || from == to) return@launch
        val reordered = images.toMutableList().apply { add(to, removeAt(from)) }
        mutateNow { copy(images = reordered) }
        checkAndTriggerAnalysis(reordered)
        checkAndTriggerReceipt(reordered)
    }

    private fun discard() = viewModelScope.launch {
        _state.value.images.mapNotNull(DraftImage::stagedMedia).forEach { mediaStore.discardStaged(it) }
        drafts.delete(draftId)
        effectChannel.send(TransactionEditorEffect.NavigateBack)
    }

    private fun mutate(transform: TransactionEditorState.() -> TransactionEditorState) {
        viewModelScope.launch { mutateNow(transform) }
    }

    private suspend fun mutateNow(transform: TransactionEditorState.() -> TransactionEditorState) {
        val candidate = _state.value.transform()
        val next = candidate.copy(dirty = isFormDirty(candidate))
        _state.value = next
        if (!next.isLoading && next.occurred != null) {
            drafts.save(
                next.toDraft(
                    now = clock.nowEpochMillis(),
                    analyzedImageKey = cachedAnalyzedImageKey,
                    semanticKey = cachedSemanticKey,
                    confidence = cachedConfidence,
                    supportingLabels = cachedSupportingLabels,
                    dismissedImageKey = cachedDismissedImageKey,
                    categoryWasManuallySelected = categoryWasManuallySelected,
                )
            )
        }
    }

    private fun emit(effect: TransactionEditorEffect) {
        viewModelScope.launch { effectChannel.send(effect) }
    }

    private fun newDraft(): TransactionDraft {
        val zone = ZoneId.systemDefault()
        val now = Instant.ofEpochMilli(clock.nowEpochMillis())
        return TransactionDraft(
            id = draftId,
            sourceTransactionId = routeTransactionId,
            occurred = InstantAtZone(now.toEpochMilli(), now.atZone(zone).toLocalDate().toEpochDay(), zone.id),
            updatedAtEpochMillis = now.toEpochMilli(),
            analyzedPrimaryImageKey = cachedAnalyzedImageKey,
            suggestionSemanticKey = cachedSemanticKey,
            suggestionConfidence = cachedConfidence,
            suggestionSupportingLabels = cachedSupportingLabels,
            suggestionDismissedForImageKey = cachedDismissedImageKey,
            categoryWasManuallySelected = false,
        )
    }

    private fun applyCategorySuggestion() {
        val current = _state.value
        val sugg = current.suggestionState
        if (sugg is CategorySuggestionState.Suggested) {
            val currentKey = primaryImageKey(current.images)
            if (currentKey == sugg.imageKey && current.type == TransactionType.EXPENSE) {
                val target = current.categories.firstOrNull {
                    it.id == sugg.resolvedCategoryId && !it.isArchived && it.type == TransactionType.EXPENSE
                }
                if (target != null) {
                    categoryWasManuallySelected = true
                    cachedDismissedImageKey = sugg.imageKey
                    mutate {
                        copy(
                            selectedCategoryId = target.id,
                            fieldErrors = fieldErrors - "category",
                            suggestionState = CategorySuggestionState.Dismissed(sugg.imageKey),
                        )
                    }
                }
            }
        }
    }

    private fun dismissCategorySuggestion() {
        val current = _state.value
        val sugg = current.suggestionState
        if (sugg is CategorySuggestionState.Suggested) {
            val dismissedKey = sugg.imageKey
            cachedDismissedImageKey = dismissedKey
            _state.update { it.copy(suggestionState = CategorySuggestionState.Dismissed(dismissedKey)) }
            viewModelScope.launch {
                drafts.updateCategorySuggestionMetadata(
                    draftId,
                    DraftCategorySuggestionMetadata(
                        analyzedPrimaryImageKey = cachedAnalyzedImageKey,
                        suggestionSemanticKey = cachedSemanticKey,
                        suggestionConfidence = cachedConfidence,
                        suggestionSupportingLabels = cachedSupportingLabels,
                        suggestionDismissedForImageKey = dismissedKey,
                        categoryWasManuallySelected = categoryWasManuallySelected,
                    )
                )
            }
        }
    }

    /**
     * Ask the AI service about the primary photo of a new expense (docs/06-ky-thuat/20 §2.4). Runs at most once
     * per photo; any failure leaves the editor exactly as it works without the service.
     */
    private fun checkAndTriggerReceipt(images: List<DraftImage> = _state.value.images) {
        val current = _state.value
        val primary = images.firstOrNull { !it.isMissing }
        val imageKey = primaryImageKey(images)
        if (current.type != TransactionType.EXPENSE || current.sourceTransactionId != null || primary == null || imageKey == null) {
            receiptJob?.cancel()
            receiptJob = null
            if (current.receiptState !is ReceiptSuggestionState.Idle) {
                _state.update { it.copy(receiptState = ReceiptSuggestionState.Idle) }
            }
            return
        }
        if (current.isLoading || current.categories.isEmpty() || current.receiptState.imageKey == imageKey) return

        receiptJob?.cancel()
        receiptJob = viewModelScope.launch {
            if (!receiptAssistant.isAvailable()) {
                _state.update { it.copy(receiptState = ReceiptSuggestionState.Idle) }
                return@launch
            }
            _state.update { it.copy(receiptState = ReceiptSuggestionState.Reading(imageKey)) }
            val analysis = try {
                // previewUri is readable before saving; mediaUri of a staged photo only exists after promotion.
                receiptAssistant.analyze(imageKey, primary.previewUri, _state.value.categories)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                ReceiptAnalysis.Failed(ReceiptFailure.SERVER)
            }
            if (primaryImageKey(_state.value.images) != imageKey || _state.value.type != TransactionType.EXPENSE) return@launch
            when (analysis) {
                is ReceiptAnalysis.Success -> onReceiptReady(imageKey, analysis.suggestion)
                is ReceiptAnalysis.Failed -> {
                    _state.update {
                        it.copy(receiptState = ReceiptSuggestionState.Failed(imageKey, analysis.failure))
                    }
                    // N1: only fall back to on-device ML Kit when the AI server fails or times out.
                    if (PerfFlags.aiImagePipelineOptimized) {
                        checkAndTriggerAnalysis(_state.value.images, isReceiptFallback = true)
                    }
                }
            }
        }
    }

    private suspend fun onReceiptReady(imageKey: String, suggestion: ReceiptSuggestion) {
        val current = _state.value
        val category = suggestion.categoryId?.let { id ->
            current.categories.firstOrNull { it.id == id && it.type == TransactionType.EXPENSE && !it.isArchived }
        }
        val categoryOffered = category != null && !categoryWasManuallySelected && current.selectedCategoryId != category.id
        val autoFill = suggestion.amount != null && current.amountText.isBlank() && !amountWasEdited
        val ready = ReceiptSuggestionState.Ready(
            imageKey = imageKey,
            suggestion = suggestion,
            amountApplied = autoFill,
            amountAutoFilled = autoFill,
            categoryOffered = categoryOffered,
        )
        if (autoFill) {
            mutateNow { copy(amountText = suggestion.amount.toString(), fieldErrors = fieldErrors - "amount", receiptState = ready) }
        } else {
            _state.update { it.copy(receiptState = ready) }
        }
    }

    // The apply actions read the receipt state inside the transform, so quick successive taps
    // build on each other instead of overwriting one another with a stale snapshot.
    private fun applyReceiptAmount() = mutate {
        val ready = receiptState as? ReceiptSuggestionState.Ready
        val amount = ready?.suggestion?.amount
        if (ready == null || amount == null) {
            this
        } else {
            copy(amountText = amount.toString(), fieldErrors = fieldErrors - "amount", receiptState = ready.copy(amountApplied = true))
        }
    }

    private fun applyReceiptCategory() = mutate {
        val ready = receiptState as? ReceiptSuggestionState.Ready
        val target = categories.firstOrNull {
            it.id == ready?.suggestion?.categoryId && it.type == TransactionType.EXPENSE && !it.isArchived
        }
        if (ready == null || !ready.categoryOffered || type != TransactionType.EXPENSE || target == null) {
            this
        } else {
            categoryWasManuallySelected = true
            cachedDismissedImageKey = ready.imageKey
            copy(
                selectedCategoryId = target.id,
                fieldErrors = fieldErrors - "category",
                suggestionState = CategorySuggestionState.Dismissed(ready.imageKey),
                receiptState = ready.copy(categoryOffered = false, categoryApplied = true),
            )
        }
    }

    private fun applyReceiptNote() = mutate {
        val ready = receiptState as? ReceiptSuggestionState.Ready
        val suggestion = ready?.suggestion?.noteSuggestion
        if (ready == null || suggestion == null || ready.noteApplied) {
            this
        } else {
            copy(note = VoiceNoteTextMerger.merge(note, suggestion), receiptState = ready.copy(noteApplied = true))
        }
    }

    private fun TransactionEditorAction.editsForm(): Boolean = when (this) {
        is TransactionEditorAction.TypeChanged,
        is TransactionEditorAction.AmountChanged,
        is TransactionEditorAction.CategorySelected,
        is TransactionEditorAction.AccountSelected,
        is TransactionEditorAction.NoteChanged,
        is TransactionEditorAction.DateSelected,
        is TransactionEditorAction.TimeSelected,
        TransactionEditorAction.ApplyCategorySuggestion,
        TransactionEditorAction.ApplyReceiptAmount,
        TransactionEditorAction.ApplyReceiptCategory,
        TransactionEditorAction.ApplyReceiptNote,
        -> true
        else -> false
    }

    /** Once the user changes the form by hand, undo would throw their change away, so it goes. */
    private fun lockQuickEntryUndo() {
        if (quickEntryUndo == null) return
        quickEntryUndo = null
        _state.update { current ->
            val applied = current.quickEntryState as? QuickEntryState.Applied
            if (applied != null) current.copy(quickEntryState = applied.copy(canUndo = false)) else current
        }
    }

    /**
     * Rules on the device always run; the AI service adds category, account and a short note when
     * it is enabled and answers. A failed call falls back to the rules without blocking the form.
     */
    private fun startQuickEntry(text: String, source: QuickEntrySource) {
        val sentence = text.trim().take(QUICK_ENTRY_MAX_CHARS)
        if (sentence.isEmpty() || _state.value.isLoading || _state.value.quickEntryState is QuickEntryState.Parsing) return
        quickEntryJob?.cancel()
        quickEntryJob = viewModelScope.launch {
            val startedNanos = System.nanoTime()
            val current = _state.value
            val zone = current.occurred?.zoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()
            val today = Instant.ofEpochMilli(clock.nowEpochMillis()).atZone(zone).toLocalDate()
            val ruleFirst = PerfFlags.quickEntryRuleFirst
            val serverAvailable = quickEntryAssistant.isAvailable()

            if (ruleFirst && serverAvailable) {
                val local = QuickEntryRules.tryParseLocal(sentence, today, current.categories, current.accounts)
                if (local != null) {
                    val fill = QuickEntryFill(
                        type = local.type,
                        amount = local.amount,
                        categoryId = local.categoryId,
                        accountId = local.accountId,
                        date = local.date,
                        note = local.note,
                        amountMismatch = false,
                    )
                    val elapsedMs = (System.nanoTime() - startedNanos) / 1_000_000
                    PerfStats.record("ai.quickEntry", "MỚI(RULE_HIT)", elapsedMs, 1)
                    applyQuickEntry(fill, sentence, source, usedServer = false, failure = null)
                    return@launch
                }
            }

            var failure: ReceiptFailure? = null
            val server = if (serverAvailable) {
                _state.update { it.copy(quickEntryState = QuickEntryState.Parsing(sentence)) }
                val analysis = try {
                    quickEntryAssistant.parse(sentence, today, zone.id, current.categories, current.accounts)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    QuickEntryAnalysis.Failed(ReceiptFailure.SERVER)
                }
                when (analysis) {
                    is QuickEntryAnalysis.Success -> analysis.parse
                    is QuickEntryAnalysis.Failed -> {
                        failure = analysis.failure
                        null
                    }
                }
            } else {
                null
            }
            val latest = _state.value
            val fill = mergeQuickEntry(sentence, today, server, latest.categories, latest.accounts)
            val elapsedMs = (System.nanoTime() - startedNanos) / 1_000_000
            val mode = when {
                !ruleFirst && serverAvailable -> "CŨ(SERVER)"
                ruleFirst && serverAvailable -> "MỚI(SERVER_FALLBACK)"
                else -> "OFFLINE_RULES"
            }
            PerfStats.record("ai.quickEntry", mode, elapsedMs, 1)
            applyQuickEntry(fill, sentence, source, usedServer = server != null, failure = failure)
        }
    }

    private suspend fun applyQuickEntry(
        fill: QuickEntryFill,
        sentence: String,
        source: QuickEntrySource,
        usedServer: Boolean,
        failure: ReceiptFailure?,
    ) {
        val before = _state.value
        val undo = QuickEntryUndo(
            type = before.type,
            amountText = before.amountText,
            categoryId = before.selectedCategoryId,
            accountId = before.selectedAccountId,
            note = before.note,
            occurred = before.occurred,
            amountWasEdited = amountWasEdited,
            categoryWasManuallySelected = categoryWasManuallySelected,
            dismissedImageKey = cachedDismissedImageKey,
        )
        val filled = mutableSetOf<QuickEntryField>()

        val type = fill.type ?: before.type
        if (type != before.type) filled += QuickEntryField.TYPE
        val compatible = before.categories.filter { it.type == type && !it.isArchived }
        val categoryId = fill.categoryId?.takeIf { id -> compatible.any { it.id == id } }
            ?: before.selectedCategoryId?.takeIf { id -> compatible.any { it.id == id } }
            ?: compatible.firstOrNull { it.isDefault }?.id
            ?: compatible.firstOrNull()?.id
        // Only fields whose value actually changes are reported as filled.
        if (fill.categoryId != null && categoryId == fill.categoryId && categoryId != before.selectedCategoryId) {
            filled += QuickEntryField.CATEGORY
        }

        val amountText = fill.amount?.toString() ?: before.amountText
        if (amountText != before.amountText) filled += QuickEntryField.AMOUNT
        val accountId = fill.accountId ?: before.selectedAccountId
        if (accountId != before.selectedAccountId) filled += QuickEntryField.ACCOUNT
        val occurred = fill.date?.let { date -> before.occurred?.withDate(date.toEpochDay()) } ?: before.occurred
        if (occurred != before.occurred) filled += QuickEntryField.DATE
        val note = when {
            // The sentence itself was typed into the note field: replace it with the short note.
            fill.note != null && source == QuickEntrySource.NOTE -> fill.note
            fill.note != null -> VoiceNoteTextMerger.merge(before.note, fill.note)
            source == QuickEntrySource.VOICE -> VoiceNoteTextMerger.merge(before.note, sentence)
            else -> before.note
        }
        if (note != before.note) filled += QuickEntryField.NOTE

        if (fill.amount != null) amountWasEdited = true
        val imageKey = primaryImageKey(before.images)
        if (QuickEntryField.CATEGORY in filled) {
            categoryWasManuallySelected = true
            analysisJob?.cancel()
            analysisJob = null
            if (imageKey != null) cachedDismissedImageKey = imageKey
        } else if (QuickEntryField.TYPE in filled) {
            categoryWasManuallySelected = false
            cachedDismissedImageKey = null
        }
        quickEntryUndo = undo.takeIf { filled.isNotEmpty() }
        mutateNow {
            copy(
                type = type,
                amountText = amountText,
                selectedCategoryId = categoryId,
                selectedAccountId = accountId,
                note = note,
                occurred = occurred,
                fieldErrors = fieldErrors - "amount" - "category" - "account" - "date",
                suggestionState = when {
                    QuickEntryField.CATEGORY in filled && imageKey != null -> CategorySuggestionState.Dismissed(imageKey)
                    QuickEntryField.TYPE in filled -> CategorySuggestionState.NotRequested
                    else -> suggestionState
                },
                receiptState = if (QuickEntryField.CATEGORY in filled) {
                    (receiptState as? ReceiptSuggestionState.Ready)?.copy(categoryOffered = false) ?: receiptState
                } else {
                    receiptState
                },
                quickEntryState = QuickEntryState.Applied(
                    filled = filled,
                    usedServer = usedServer,
                    amountMismatch = fill.amountMismatch,
                    failure = failure,
                    canUndo = filled.isNotEmpty(),
                ),
            )
        }
        if (QuickEntryField.TYPE in filled) {
            checkAndTriggerAnalysis(_state.value.images)
            checkAndTriggerReceipt(_state.value.images)
        }
    }

    private fun undoQuickEntry() {
        val undo = quickEntryUndo ?: return
        quickEntryUndo = null
        amountWasEdited = undo.amountWasEdited
        categoryWasManuallySelected = undo.categoryWasManuallySelected
        cachedDismissedImageKey = undo.dismissedImageKey
        viewModelScope.launch {
            val typeChanged = undo.type != _state.value.type
            mutateNow {
                copy(
                    type = undo.type,
                    amountText = undo.amountText,
                    selectedCategoryId = undo.categoryId,
                    selectedAccountId = undo.accountId,
                    note = undo.note,
                    occurred = undo.occurred,
                    suggestionState = if (typeChanged) CategorySuggestionState.NotRequested else suggestionState,
                    quickEntryState = QuickEntryState.Idle,
                )
            }
            if (typeChanged) {
                checkAndTriggerAnalysis(_state.value.images)
                checkAndTriggerReceipt(_state.value.images)
            }
        }
    }

    private fun primaryImageKey(images: List<DraftImage> = _state.value.images): String? {
        val primary = images.firstOrNull { !it.isMissing } ?: return null
        return "${primary.id}:${primary.checksumSha256 ?: primary.mediaUri}"
    }

    private fun checkAndTriggerAnalysis(
        images: List<DraftImage> = _state.value.images,
        isReceiptFallback: Boolean = false,
    ) {
        val currentType = _state.value.type
        if (currentType != TransactionType.EXPENSE) {
            analysisJob?.cancel()
            analysisJob = null
            _state.update { it.copy(suggestionState = CategorySuggestionState.NotRequested) }
            return
        }

        val primary = images.firstOrNull { !it.isMissing }
        if (primary == null) {
            analysisJob?.cancel()
            analysisJob = null
            _state.update { it.copy(suggestionState = CategorySuggestionState.NotRequested) }
            return
        }

        val imageKey = primaryImageKey(images) ?: return

        val currentSuggestion = _state.value.suggestionState
        when (currentSuggestion) {
            is CategorySuggestionState.Analyzing -> if (currentSuggestion.imageKey == imageKey) return
            is CategorySuggestionState.Suggested -> if (currentSuggestion.imageKey == imageKey) return
            is CategorySuggestionState.Dismissed -> if (currentSuggestion.imageKey == imageKey) return
            is CategorySuggestionState.NoSuggestion -> if (currentSuggestion.imageKey == imageKey) return
            is CategorySuggestionState.Failed -> if (currentSuggestion.imageKey == imageKey) return
            else -> Unit
        }

        if (categoryWasManuallySelected) {
            _state.update { it.copy(suggestionState = CategorySuggestionState.Dismissed(imageKey)) }
            return
        }

        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            if (!isReceiptFallback && PerfFlags.aiImagePipelineOptimized && _state.value.sourceTransactionId == null) {
                val receiptFailedForPhoto = (_state.value.receiptState as? ReceiptSuggestionState.Failed)?.imageKey == imageKey
                if (!receiptFailedForPhoto && receiptAssistant.isAvailable()) {
                    if (_state.value.suggestionState !is CategorySuggestionState.NotRequested) {
                        _state.update { it.copy(suggestionState = CategorySuggestionState.NotRequested) }
                    }
                    return@launch
                }
            }
            val draft = drafts.load(draftId)
            if (draft?.analyzedPrimaryImageKey == imageKey) {
                cachedAnalyzedImageKey = imageKey
                cachedSemanticKey = draft.suggestionSemanticKey
                cachedConfidence = draft.suggestionConfidence
                cachedSupportingLabels = draft.suggestionSupportingLabels
                cachedDismissedImageKey = draft.suggestionDismissedForImageKey

                if (draft.suggestionDismissedForImageKey == imageKey) {
                    _state.update { it.copy(suggestionState = CategorySuggestionState.Dismissed(imageKey)) }
                    return@launch
                }
                val semanticName = draft.suggestionSemanticKey
                val confidence = draft.suggestionConfidence
                if (semanticName != null && confidence != null) {
                    val semanticKey = runCatching { SemanticCategoryKey.valueOf(semanticName) }.getOrNull()
                    if (semanticKey != null) {
                        val resolved = CategoryResolver.resolve(semanticKey, _state.value.categories, _state.value.type)
                        if (resolved != null) {
                            val suggestion = CategorySuggestion(
                                semanticKey = semanticKey,
                                confidence = confidence,
                                supportingLabels = draft.suggestionSupportingLabels,
                            )
                            _state.update { it.copy(suggestionState = CategorySuggestionState.Suggested(imageKey, suggestion, resolved.id)) }
                            return@launch
                        } else if (_state.value.categories.isEmpty()) {
                            return@launch
                        }
                    }
                }
                if (_state.value.categories.isNotEmpty()) {
                    _state.update { it.copy(suggestionState = CategorySuggestionState.NoSuggestion(imageKey)) }
                }
                return@launch
            }

            _state.update { it.copy(suggestionState = CategorySuggestionState.Analyzing(imageKey)) }

            val suggestion = try {
                suggestionEngine.suggest(primary.mediaUri)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }

            if (primaryImageKey(_state.value.images) != imageKey ||
                _state.value.type != TransactionType.EXPENSE ||
                categoryWasManuallySelected ||
                cachedDismissedImageKey == imageKey
            ) {
                return@launch
            }

            cachedAnalyzedImageKey = imageKey
            if (suggestion != null) {
                cachedSemanticKey = suggestion.semanticKey.name
                cachedConfidence = suggestion.confidence
                cachedSupportingLabels = suggestion.supportingLabels

                val cats = _state.value.categories
                val resolved = CategoryResolver.resolve(suggestion.semanticKey, cats, _state.value.type)
                if (resolved != null) {
                    _state.update { it.copy(suggestionState = CategorySuggestionState.Suggested(imageKey, suggestion, resolved.id)) }
                } else if (cats.isNotEmpty()) {
                    _state.update { it.copy(suggestionState = CategorySuggestionState.NoSuggestion(imageKey)) }
                }
                drafts.updateCategorySuggestionMetadata(
                    draftId,
                    DraftCategorySuggestionMetadata(
                        analyzedPrimaryImageKey = imageKey,
                        suggestionSemanticKey = suggestion.semanticKey.name,
                        suggestionConfidence = suggestion.confidence,
                        suggestionSupportingLabels = suggestion.supportingLabels,
                        suggestionDismissedForImageKey = cachedDismissedImageKey,
                        categoryWasManuallySelected = categoryWasManuallySelected,
                    )
                )
            } else {
                cachedSemanticKey = null
                cachedConfidence = null
                cachedSupportingLabels = emptyList()
                _state.update { it.copy(suggestionState = CategorySuggestionState.NoSuggestion(imageKey)) }
                drafts.updateCategorySuggestionMetadata(
                    draftId,
                    DraftCategorySuggestionMetadata(
                        analyzedPrimaryImageKey = imageKey,
                        suggestionSemanticKey = null,
                        suggestionConfidence = null,
                        suggestionSupportingLabels = emptyList(),
                        suggestionDismissedForImageKey = cachedDismissedImageKey,
                        categoryWasManuallySelected = categoryWasManuallySelected,
                    )
                )
            }
        }
    }
}

private const val QUICK_ENTRY_MAX_CHARS = 300

fun parseVndAmount(raw: String): Long? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed.any { !it.isDigit() && it !in " .," }) return null
    val digits = trimmed.filter(Char::isDigit)
    return digits.takeIf(String::isNotEmpty)?.toLongOrNull()
}

private fun InstantAtZone.withDate(epochDay: Long): InstantAtZone {
    val zone = ZoneId.of(zoneId)
    val current = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val changed = LocalDate.ofEpochDay(epochDay).atTime(current.toLocalTime()).atZone(zone)
    return InstantAtZone(changed.toInstant().toEpochMilli(), epochDay, zoneId)
}

private fun InstantAtZone.withTime(hour: Int, minute: Int): InstantAtZone {
    val zone = ZoneId.of(zoneId)
    val changed = LocalDate.ofEpochDay(localDateEpochDay).atTime(hour, minute).atZone(zone)
    return InstantAtZone(changed.toInstant().toEpochMilli(), localDateEpochDay, zoneId)
}

private fun TransactionDetails.toDraft(draftId: DraftId, now: Long) = TransactionDraft(
    id = draftId,
    sourceTransactionId = id,
    type = type,
    amountText = amount.minorUnits.toString(),
    categoryId = categoryId,
    accountId = accountId,
    note = note.orEmpty(),
    occurred = occurred,
    images = images.map(DraftImage::fromPersisted),
    dirty = false,
    updatedAtEpochMillis = now,
    categoryWasManuallySelected = true,
)

private fun TransactionEditorState.toDraft(
    now: Long,
    analyzedImageKey: String? = null,
    semanticKey: String? = null,
    confidence: Float? = null,
    supportingLabels: List<String> = emptyList(),
    dismissedImageKey: String? = null,
    categoryWasManuallySelected: Boolean = false,
) = TransactionDraft(
    id = draftId,
    sourceTransactionId = sourceTransactionId,
    type = type,
    amountText = amountText,
    categoryId = selectedCategoryId,
    accountId = selectedAccountId,
    note = note,
    occurred = requireNotNull(occurred),
    images = images,
    dirty = dirty,
    updatedAtEpochMillis = now,
    analyzedPrimaryImageKey = analyzedImageKey,
    suggestionSemanticKey = semanticKey,
    suggestionConfidence = confidence,
    suggestionSupportingLabels = supportingLabels,
    suggestionDismissedForImageKey = dismissedImageKey,
    categoryWasManuallySelected = categoryWasManuallySelected,
)
