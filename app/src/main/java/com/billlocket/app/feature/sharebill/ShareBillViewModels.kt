package com.billlocket.app.feature.sharebill

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.data.local.entity.RemoteShareBillWithParticipants
import com.billlocket.app.domain.model.TransactionId
import com.billlocket.app.domain.model.TransactionType
import com.billlocket.app.domain.repository.CategoryRepository
import com.billlocket.app.domain.repository.TransactionRepository
import com.billlocket.app.feature.friends.FriendsRepository
import com.billlocket.app.feature.friends.FriendsView
import com.billlocket.app.network.BackendException
import com.billlocket.app.network.SessionManager
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SplitMode { EQUAL, CUSTOM }

data class SplitPerson(val userId: String, val userName: String, val displayName: String, val isMe: Boolean)

data class SplitRow(val person: SplitPerson, val amount: Long, val locked: Boolean)

data class CreateShareBillState(
    val me: SplitPerson? = null,
    val loading: Boolean = true,
    val notExpense: Boolean = false,
    val title: String = "",
    val totalAmountMinor: Long = 0,
    val transactionId: String? = null,
    val friends: List<RemoteFriendshipEntity> = emptyList(),
    val selected: Set<String> = emptySet(),
    val mode: SplitMode = SplitMode.EQUAL,
    val includeMe: Boolean = true,
    val locked: Map<String, Long> = emptyMap(),
    val busy: Boolean = false,
    val error: Throwable? = null,
    val notFriendIds: Set<String> = emptySet(),
    val createdBillId: String? = null,
) {
    val rows: List<SplitRow> get() = splitRows(this)
    val remaining: Long get() = SplitCalculator.remaining(totalAmountMinor, rows.map { it.amount })
    val peopleCount: Int get() = selected.size + 1
    val canCreate: Boolean
        get() = !busy && title.isNotBlank() && title.length <= 200 &&
            totalAmountMinor in 1..SplitCalculator.MAX_TOTAL_MINOR &&
            selected.isNotEmpty() && peopleCount in SplitCalculator.MIN_PEOPLE..SplitCalculator.MAX_PEOPLE &&
            (mode == SplitMode.EQUAL || (remaining == 0L && rows.all { it.amount >= 0 }))
}

/** Rows sorted by userId (ordinal) like the server, so the equal preview matches what will be stored. */
internal fun splitRows(state: CreateShareBillState): List<SplitRow> {
    val me = state.me
    val people = buildList {
        if (me != null && (state.mode == SplitMode.CUSTOM || state.includeMe)) add(me)
        state.friends.filter { it.otherUserId in state.selected }
            .forEach { add(SplitPerson(it.otherUserId, it.otherUserName, it.otherDisplayName, isMe = false)) }
    }.sortedBy { it.userId }
    if (people.isEmpty()) return emptyList()
    val amounts = when (state.mode) {
        SplitMode.EQUAL -> SplitCalculator.equal(state.totalAmountMinor, people.size)
        SplitMode.CUSTOM -> SplitCalculator.rebalance(
            state.totalAmountMinor,
            people.size,
            people.withIndex().mapNotNull { (i, p) -> state.locked[p.userId]?.let { i to it } }.toMap(),
        )
    }
    return people.mapIndexed { i, p -> SplitRow(p, amounts[i], p.userId in state.locked) }
}

@HiltViewModel
class CreateShareBillViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val friendsRepository: FriendsRepository,
    private val repository: ShareBillRepository,
    session: SessionManager,
) : ViewModel() {
    private val transactionId: String? = savedStateHandle.get<String>("transactionId")
    private val me = SplitPerson(session.currentUserId() ?: "me", "", "", isMe = true)
    private val _state = MutableStateFlow(CreateShareBillState(me = me, transactionId = transactionId))
    val state: StateFlow<CreateShareBillState> = _state.asStateFlow()

    /** One key per distinct request body: a retry of the same content reuses it, any edit gets a new one (§4.1.6). */
    private var pendingKey: Pair<String, String>? = null

    init {
        viewModelScope.launch { loadTransaction() }
        viewModelScope.launch {
            friendsRepository.observe(FriendsView.FRIENDS).collect { list ->
                _state.update { s -> s.copy(friends = list, selected = s.selected.filterTo(HashSet()) { id -> list.any { it.otherUserId == id } }) }
            }
        }
        viewModelScope.launch { runCatching { friendsRepository.refresh(FriendsView.FRIENDS, PerfFlags.syncMode) } }
    }

    private suspend fun loadTransaction() {
        val id = transactionId ?: run {
            _state.update { it.copy(loading = false) }
            return
        }
        val transaction = transactions.observe(TransactionId(id)).first()
        if (transaction == null || transaction.type != TransactionType.EXPENSE) {
            _state.update { it.copy(loading = false, notExpense = true) }
            return
        }
        val categoryName = runCatching { categories.observe(null, true).first().firstOrNull { it.id == transaction.categoryId }?.name }.getOrNull()
        val title = transaction.note?.trim()?.takeIf { it.isNotEmpty() } ?: categoryName.orEmpty()
        _state.update { it.copy(loading = false, title = title.take(200), totalAmountMinor = transaction.amount.minorUnits) }
    }

    fun onTitle(value: String) = edit { it.copy(title = value.take(200)) }

    fun toggleFriend(userId: String) = edit {
        val selected = if (userId in it.selected) it.selected - userId else it.selected + userId
        it.copy(selected = selected, locked = it.locked - userId, notFriendIds = it.notFriendIds - userId)
    }

    fun setMode(mode: SplitMode) = edit { it.copy(mode = mode, locked = emptyMap()) }

    fun setIncludeMe(value: Boolean) = edit { it.copy(includeMe = value) }

    fun onAmount(userId: String, raw: String) {
        val digits = raw.filter(Char::isDigit).take(10)
        edit { it.copy(locked = it.locked + (userId to (digits.toLongOrNull() ?: 0L))) }
    }

    fun unlock(userId: String) = edit { it.copy(locked = it.locked - userId) }

    fun resetSplit() = edit { it.copy(locked = emptyMap()) }

    fun clearError() = _state.update { it.copy(error = null) }

    private fun edit(transform: (CreateShareBillState) -> CreateShareBillState) = _state.update { transform(it).copy(error = null) }

    fun create() {
        val s = _state.value
        if (!s.canCreate) return
        val split = when (s.mode) {
            SplitMode.EQUAL -> ShareBillSplit.Equal(s.selected.sorted(), includeMe = s.includeMe)
            SplitMode.CUSTOM -> ShareBillSplit.Custom(s.rows.map { it.person.userId to it.amount })
        }
        val request = CreateShareBillRequest(s.title.trim(), s.totalAmountMinor, split, s.transactionId)
        val body = request.toJson().toString()
        val key = pendingKey?.takeIf { it.first == body }?.second ?: UUID.randomUUID().toString()
        pendingKey = body to key
        _state.update { it.copy(busy = true, error = null, notFriendIds = emptySet()) }
        viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            try {
                val created = repository.create(request, key)
                pendingKey = null
                PerfStats.record(
                    "chia bill: tạo ${s.peopleCount} người${if (created.replayed) " (replay)" else ""} server=${created.serverTimingMs ?: "?"} ms",
                    s.mode.name,
                    SystemClock.elapsedRealtime() - started,
                    s.peopleCount,
                )
                _state.update { it.copy(busy = false, createdBillId = created.dto.bill.bill.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val notFriends = (e as? BackendException.Http)?.takeIf { it.code == "NOT_FRIENDS" }?.notFriendUserIds().orEmpty()
                _state.update { it.copy(busy = false, error = e, notFriendIds = notFriends.toSet()) }
            }
        }
    }
}

data class ShareBillListState(
    val items: List<RemoteShareBillWithParticipants> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: Throwable? = null,
    val myUserId: String? = null,
)

@HiltViewModel
class ShareBillListViewModel @Inject constructor(
    private val repository: ShareBillRepository,
    session: SessionManager,
) : ViewModel() {
    private val mode = PerfFlags.syncMode
    private val _state = MutableStateFlow(ShareBillListState(myUserId = session.currentUserId()))
    val state: StateFlow<ShareBillListState> = _state.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    fun refresh() {
        viewModelScope.launch { sync() }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    /** Same FULL / SWR / ETAG behaviour and TTFD measurement as the Friends screen (N3). */
    private suspend fun load() {
        val openedAt = SystemClock.elapsedRealtime()
        var firstShown = false
        var refreshDone = false
        fun shown(rows: Int) {
            if (firstShown) return
            firstShown = true
            PerfStats.record("chia bill: TTFD", PerfFlags.syncModeLabel(mode), SystemClock.elapsedRealtime() - openedAt, rows)
        }
        if (mode == PerfFlags.SyncMode.FULL) {
            sync()
            refreshDone = true
        } else {
            viewModelScope.launch {
                sync()
                refreshDone = true
                if (!firstShown) {
                    shown(_state.value.items.size)
                    _state.update { it.copy(loading = false) }
                }
            }
        }
        repository.observeAll().collect { list ->
            val canShow = list.isNotEmpty() || refreshDone
            _state.update { it.copy(items = list, loading = !canShow) }
            if (canShow) shown(list.size)
        }
    }

    private suspend fun sync() {
        _state.update { it.copy(refreshing = true) }
        val started = SystemClock.elapsedRealtime()
        try {
            val report = repository.refresh(mode)
            PerfStats.record(
                "chia bill: tải [${if (report.notModified) "304" else "200"}] ${report.bodyBytes} B",
                PerfFlags.syncModeLabel(mode),
                SystemClock.elapsedRealtime() - started,
                report.bodyBytes.toInt(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = e) }
        } finally {
            _state.update { it.copy(refreshing = false) }
        }
    }
}

data class ShareBillDetailState(
    val bill: RemoteShareBillWithParticipants? = null,
    val loading: Boolean = true,
    val missing: Boolean = false,
    val busy: Set<String> = emptySet(),
    val error: Throwable? = null,
    val myUserId: String? = null,
    val closed: Boolean = false,
) {
    val isOwner: Boolean get() = bill != null && bill.bill.createdByUserId == myUserId
    val isOpen: Boolean get() = bill?.bill?.status == "open"
}

@HiltViewModel
class ShareBillDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ShareBillRepository,
    session: SessionManager,
) : ViewModel() {
    private val billId: String = checkNotNull(savedStateHandle["shareBillId"])
    private val _state = MutableStateFlow(ShareBillDetailState(myUserId = session.currentUserId()))
    val state: StateFlow<ShareBillDetailState> = _state.asStateFlow()

    /** Keys survive a failed attempt so "retry" replays instead of duplicating (only 2xx are stored server side). */
    private val pendingKeys = HashMap<String, String>()

    init {
        viewModelScope.launch {
            repository.observe(billId).collect { bill -> _state.update { it.copy(bill = bill, loading = bill == null && it.loading) } }
        }
        viewModelScope.launch {
            try {
                repository.refreshOne(billId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackendException.Http) {
                if (e.status == 404) _state.update { it.copy(missing = true) } else _state.update { it.copy(error = e) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e) }
            } finally {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    fun claimPaid() = act("claim") { key -> repository.claimPaid(billId, key) }

    fun confirm(userId: String) = act("confirm:$userId") { key -> repository.confirm(billId, userId, key) }

    fun cancelBill() = act("cancel") {
        repository.cancel(billId)
        _state.update { it.copy(closed = true) }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    private fun act(action: String, block: suspend (key: String) -> Unit) {
        if (action in _state.value.busy) return
        val key = pendingKeys.getOrPut(action) { UUID.randomUUID().toString() }
        _state.update { it.copy(busy = it.busy + action, error = null) }
        viewModelScope.launch {
            try {
                block(key)
                pendingKeys.remove(action)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is BackendException.Http) pendingKeys.remove(action)
                _state.update { it.copy(error = e) }
            } finally {
                _state.update { it.copy(busy = it.busy - action) }
            }
        }
    }
}
