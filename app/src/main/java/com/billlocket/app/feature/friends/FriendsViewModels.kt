package com.billlocket.app.feature.friends

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.network.BackendException
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FriendsUiState(
    val tab: FriendsView = FriendsView.FRIENDS,
    val items: List<RemoteFriendshipEntity> = emptyList(),
    /** Nothing to show yet: FULL always, SWR/ETAG only while the cache is empty and the first refresh runs. */
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val busyIds: Set<String> = emptySet(),
    val error: Throwable? = null,
    val mode: PerfFlags.SyncMode = PerfFlags.SyncMode.ETAG,
)

@HiltViewModel
class FriendsViewModel @Inject constructor(private val repository: FriendsRepository) : ViewModel() {
    private val mode = PerfFlags.syncMode
    private val _state = MutableStateFlow(FriendsUiState(mode = mode))
    val state: StateFlow<FriendsUiState> = _state.asStateFlow()
    private var tabJob: Job? = null

    init {
        selectTab(FriendsView.FRIENDS)
    }

    fun selectTab(view: FriendsView) {
        if (tabJob != null && _state.value.tab == view) return
        tabJob?.cancel()
        _state.update { FriendsUiState(tab = view, mode = mode, busyIds = it.busyIds) }
        tabJob = viewModelScope.launch { load(view) }
    }

    fun refresh() {
        val view = _state.value.tab
        viewModelScope.launch { sync(view) }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    /** An accepted request leaves incoming/outgoing without a tombstone and reappears under friends (§3.1.2). */
    fun accept(id: String) = act(id) {
        repository.accept(id)
        val current = _state.value.tab
        viewModelScope.launch {
            sync(current)
            if (current != FriendsView.FRIENDS) syncQuietly(FriendsView.FRIENDS)
        }
    }

    private suspend fun syncQuietly(view: FriendsView) {
        try {
            repository.refresh(view, mode)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun reject(id: String) = act(id) { repository.reject(id) }

    /** Cancel an outgoing request or unfriend: both are DELETE /friendships/{id}. */
    fun remove(id: String) = act(id) { repository.remove(id) }

    private suspend fun load(view: FriendsView) = coroutineScope {
        val openedAt = SystemClock.elapsedRealtime()
        var firstShown = false
        var refreshDone = false
        if (mode == PerfFlags.SyncMode.FULL) {
            sync(view)
            refreshDone = true
        } else {
            launch {
                sync(view)
                refreshDone = true
                if (!firstShown) {
                    firstShown = true
                    recordTtfd(view, openedAt, _state.value.items.size)
                    _state.update { it.copy(loading = false) }
                }
            }
        }
        repository.observe(view).collect { list ->
            val canShow = list.isNotEmpty() || refreshDone
            _state.update { it.copy(items = list, loading = !canShow) }
            if (canShow && !firstShown) {
                firstShown = true
                recordTtfd(view, openedAt, list.size)
            }
        }
    }

    private suspend fun sync(view: FriendsView) {
        _state.update { it.copy(refreshing = true) }
        val started = SystemClock.elapsedRealtime()
        try {
            val report = repository.refresh(view, mode)
            val status = if (report.notModified) "304" else "200"
            PerfStats.record(
                "bạn bè: tải ${view.query} [$status] ${report.bodyBytes} B",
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

    private fun recordTtfd(view: FriendsView, openedAt: Long, rows: Int) {
        PerfStats.record("bạn bè: TTFD ${view.query}", PerfFlags.syncModeLabel(mode), SystemClock.elapsedRealtime() - openedAt, rows)
    }

    private fun act(id: String, block: suspend () -> Unit) {
        if (id in _state.value.busyIds) return
        _state.update { it.copy(busyIds = it.busyIds + id) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e) }
                if (e is BackendException.Http && e.code == "REQUEST_NOT_PENDING") launch { sync(_state.value.tab) }
            } finally {
                _state.update { it.copy(busyIds = it.busyIds - id) }
            }
        }
    }
}

data class FindFriendsUiState(
    val search: UserSearchState = UserSearchState(),
    val busyUserIds: Set<String> = emptySet(),
    val error: Throwable? = null,
    val optimized: Boolean = true,
)

@HiltViewModel
class FindFriendsViewModel @Inject constructor(
    api: UserSearchApi,
    private val repository: FriendsRepository,
) : ViewModel() {
    private val engine = UserSearchEngine(
        scope = viewModelScope,
        optimized = PerfFlags.searchCancelCache,
        search = { query, legacy, onCancel -> api.search(query, legacy, onCancel) },
        onResult = { event ->
            val s = event.stats
            PerfStats.record(
                "tìm bạn: \"${event.query}\"${if (event.fromCache) " (RAM)" else ""} gửi=${s.sent} hủy=${s.cancelled} lệch=${s.outOfOrder}",
                PerfFlags.searchLabel,
                event.millis,
                event.items,
            )
        },
    )
    private val actionState = MutableStateFlow(FindFriendsUiState(optimized = engine.optimized))
    val actions: StateFlow<FindFriendsUiState> = actionState.asStateFlow()
    val search: StateFlow<UserSearchState> = engine.state

    fun onQueryChanged(value: String) = engine.onQueryChanged(value.take(MAX_SEARCH_LENGTH + 2))

    fun clearError() = actionState.update { it.copy(error = null) }

    fun sendRequest(item: UserSearchItem) = act(item.userId) {
        try {
            val created = repository.sendRequest(item.userId)
            engine.updateItem(item.userId) { it.copy(friendship = SearchFriendship.PENDING_OUTGOING, friendshipId = created.id) }
        } catch (e: BackendException.Http) {
            when (e.code) {
                "REQUEST_ALREADY_PENDING" -> {
                    val incomingId = e.pendingFriendshipId()
                    if (incomingId != null && e.pendingDirection() != "outgoing") {
                        engine.updateItem(item.userId) { it.copy(friendship = SearchFriendship.PENDING_INCOMING, friendshipId = incomingId) }
                    } else {
                        engine.updateItem(item.userId) { it.copy(friendship = SearchFriendship.PENDING_OUTGOING) }
                    }
                }
                "ALREADY_FRIENDS" -> engine.updateItem(item.userId) { it.copy(friendship = SearchFriendship.FRIENDS) }
                else -> throw e
            }
        }
    }

    fun accept(item: UserSearchItem) {
        val friendshipId = item.friendshipId ?: return
        act(item.userId) {
            repository.accept(friendshipId)
            engine.updateItem(item.userId) { it.copy(friendship = SearchFriendship.FRIENDS) }
        }
    }

    private fun act(userId: String, block: suspend () -> Unit) {
        if (userId in actionState.value.busyUserIds) return
        actionState.update { it.copy(busyUserIds = it.busyUserIds + userId) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                actionState.update { it.copy(error = e) }
            } finally {
                actionState.update { it.copy(busyUserIds = it.busyUserIds - userId) }
            }
        }
    }
}
