package com.billlocket.app.feature.friends

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchStats(
    val sent: Int = 0,
    val cancelled: Int = 0,
    /** Results that reached the UI after a result of a newer request had already been shown. */
    val outOfOrder: Int = 0,
    val cacheHits: Int = 0,
)

data class UserSearchState(
    val query: String = "",
    val shownQuery: String = "",
    val items: List<UserSearchItem> = emptyList(),
    val loading: Boolean = false,
    val error: Throwable? = null,
    val stats: SearchStats = SearchStats(),
)

data class SearchResultEvent(val query: String, val items: Int, val millis: Long, val fromCache: Boolean, val stats: SearchStats)

typealias UserSearchCall = suspend (query: String, legacy: Boolean, onCancel: () -> Unit) -> UserSearchResult

/**
 * N6 find-friends pipeline.
 * - optimized: 300 ms debounce, `flatMapLatest` cancels the running request (and its OkHttp Call), and
 *   queries extending a `complete` prefix are answered from [SearchPrefixCache] without the network.
 * - legacy (CŨ): one request per keystroke, nothing cancelled, every answer is shown when it arrives,
 *   so a slow older answer can overwrite a newer one.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class UserSearchEngine(
    private val scope: CoroutineScope,
    val optimized: Boolean,
    private val search: UserSearchCall,
    private val cache: SearchPrefixCache = SearchPrefixCache(),
    private val debounceMs: Long = DEBOUNCE_MS,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
    private val onResult: (SearchResultEvent) -> Unit = {},
) {
    private val _state = MutableStateFlow(UserSearchState())
    val state: StateFlow<UserSearchState> = _state.asStateFlow()

    private val queries = MutableStateFlow("")
    private var issued = 0L
    private var lastShown = 0L

    init {
        if (optimized) scope.launch { runOptimizedPipeline() }
    }

    fun onQueryChanged(raw: String) {
        _state.update { it.copy(query = raw, error = null) }
        if (optimized) queries.value = raw else searchLegacy(raw)
    }

    /** After a friend action: patch the shown row and drop cached answers that now carry a stale friendship. */
    fun updateItem(userId: String, transform: (UserSearchItem) -> UserSearchItem) {
        cache.clear()
        _state.update { state -> state.copy(items = state.items.map { if (it.userId == userId) transform(it) else it }) }
    }

    private fun searchLegacy(raw: String) {
        val query = normalizeSearchQuery(raw)
        if (query.length < MIN_SEARCH_LENGTH) {
            _state.update { it.copy(items = emptyList(), shownQuery = "", loading = false) }
            return
        }
        val id = ++issued
        _state.update { it.copy(loading = true, stats = it.stats.copy(sent = it.stats.sent + 1)) }
        scope.launch {
            val started = now()
            try {
                val result = search(query, true) {}
                show(id, result, now() - started, fromCache = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = id != issued && it.loading, error = e) }
            }
        }
    }

    private sealed interface Step {
        data object Clear : Step
        data object Loading : Step
        data class Shown(val id: Long, val result: UserSearchResult, val millis: Long, val fromCache: Boolean) : Step
        data class Failed(val error: Throwable) : Step
    }

    private suspend fun runOptimizedPipeline() {
        queries
            .debounce(debounceMs)
            .map(::normalizeSearchQuery)
            .distinctUntilChanged()
            .flatMapLatest { query ->
                flow {
                    if (query.length < MIN_SEARCH_LENGTH) {
                        emit(Step.Clear)
                        return@flow
                    }
                    val cached = cache.lookup(query)
                    if (cached != null) {
                        emit(Step.Shown(++issued, cached, 0, fromCache = true))
                        return@flow
                    }
                    val id = ++issued
                    _state.update { it.copy(stats = it.stats.copy(sent = it.stats.sent + 1)) }
                    emit(Step.Loading)
                    val started = now()
                    val result = try {
                        search(query, false) { _state.update { it.copy(stats = it.stats.copy(cancelled = it.stats.cancelled + 1)) } }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        emit(Step.Failed(e))
                        return@flow
                    }
                    cache.put(result)
                    emit(Step.Shown(id, result, now() - started, fromCache = false))
                }
            }
            .collect { step ->
                when (step) {
                    Step.Clear -> _state.update { it.copy(items = emptyList(), shownQuery = "", loading = false) }
                    Step.Loading -> _state.update { it.copy(loading = true) }
                    is Step.Failed -> _state.update { it.copy(loading = false, error = step.error) }
                    is Step.Shown -> show(step.id, step.result, step.millis, step.fromCache)
                }
            }
    }

    private fun show(id: Long, result: UserSearchResult, millis: Long, fromCache: Boolean) {
        val outOfOrder = id < lastShown
        lastShown = maxOf(lastShown, id)
        _state.update {
            it.copy(
                items = result.items,
                shownQuery = result.query,
                loading = if (optimized) false else id != issued,
                stats = it.stats.copy(
                    outOfOrder = it.stats.outOfOrder + if (outOfOrder) 1 else 0,
                    cacheHits = it.stats.cacheHits + if (fromCache) 1 else 0,
                ),
            )
        }
        onResult(SearchResultEvent(result.query, result.items.size, millis, fromCache, _state.value.stats))
    }

    companion object {
        const val DEBOUNCE_MS = 300L
    }
}
