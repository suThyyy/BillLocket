package com.billlocket.app.feature.transaction.search

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.billlocket.app.domain.model.PageCursor
import com.billlocket.app.domain.model.PageRequest
import com.billlocket.app.domain.model.TransactionFilter
import com.billlocket.app.domain.model.TransactionSummary
import com.billlocket.app.domain.repository.TransactionRepository
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome

/**
 * Keyset paging over [TransactionRepository.page] (`occurred_at DESC, id DESC`), instead of Room's
 * generated PagingSource which pages with OFFSET. The key is the cursor of the last loaded row;
 * `null` means "from the newest transaction".
 */
class TransactionPagingSource(
    private val repository: TransactionRepository,
    private val filter: TransactionFilter,
) : PagingSource<PageCursor, TransactionSummary>() {

    override suspend fun load(params: LoadParams<PageCursor>): LoadResult<PageCursor, TransactionSummary> {
        // The keyset query only walks towards older rows; nothing is ever prepended.
        if (params is LoadParams.Prepend) return LoadResult.Page(emptyList(), prevKey = null, nextKey = null)
        val request = PageRequest(params.loadSize.coerceIn(1, PageRequest.MAX_LIMIT), params.key)
        return when (val result = repository.page(filter, request)) {
            is Outcome.Success -> LoadResult.Page(
                data = result.value.items,
                prevKey = null,
                nextKey = result.value.next?.before,
            )
            is Outcome.Failure -> LoadResult.Error(PageLoadException(result.reason))
        }
    }

    /**
     * A keyset cursor can only resume *after* a row, so restarting at the anchor would drop every row
     * above it (no prevKey to load backwards). Refresh therefore always restarts from the newest row.
     */
    override fun getRefreshKey(state: PagingState<PageCursor, TransactionSummary>): PageCursor? = null
}

class PageLoadException(val reason: DomainFailure) : RuntimeException(reason.toString())
