package com.billlocket.app.feature.transaction.search

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.testing.TestPager
import com.billlocket.app.domain.model.*
import com.billlocket.app.domain.repository.TransactionRepository
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionPagingSourceTest {
    private val config = PagingConfig(pageSize = 50, initialLoadSize = 50, enablePlaceholders = false)

    @Test
    fun appendedPagesCoverEveryRowOnceInKeysetOrder() = runTest {
        // 437 rows over 60 distinct timestamps: most pages end in the middle of an equal-occurred_at run.
        val rows = (0 until 437).map { summary("tx-%04d".format(it), occurredAt = 1_000L + it % 60) }
        val repository = FakeTransactions(rows)
        val pager = TestPager(config, TransactionPagingSource(repository, TransactionFilter()))

        val loaded = mutableListOf<TransactionSummary>()
        var page = pager.refresh() as PagingSource.LoadResult.Page
        loaded += page.data
        while (page.nextKey != null) {
            page = pager.append() as PagingSource.LoadResult.Page
            loaded += page.data
        }

        assertEquals(rows.map { it.id }.toSet().size, loaded.map { it.id }.toSet().size)
        assertEquals(keysetOrder(rows).map { it.id }, loaded.map { it.id })
        assertEquals(9, repository.requests.size)
        assertNull(repository.requests.first().before)
        assertTrue(repository.requests.all { it.limit == 50 })
    }

    @Test
    fun stopsWhenRepositoryHasNoNextPage() = runTest {
        val rows = (0 until 50).map { summary("tx-$it", occurredAt = 5_000L - it) }
        val repository = FakeTransactions(rows)
        val pager = TestPager(config, TransactionPagingSource(repository, TransactionFilter()))

        val page = pager.refresh() as PagingSource.LoadResult.Page
        assertEquals(50, page.data.size)
        assertNull(page.nextKey)
        assertNull(page.prevKey)
        assertNull(pager.append())
        assertEquals(1, repository.requests.size)
    }

    @Test
    fun rowsSharingOneTimestampAreSplitByIdWithoutGapsOrDuplicates() = runTest {
        val rows = (0 until 120).map { summary("same-%03d".format(it), occurredAt = 42L) }
        val pager = TestPager(config, TransactionPagingSource(FakeTransactions(rows), TransactionFilter()))

        val first = pager.refresh() as PagingSource.LoadResult.Page
        val second = pager.append() as PagingSource.LoadResult.Page
        val third = pager.append() as PagingSource.LoadResult.Page

        assertEquals(PageCursor(42L, "same-070"), first.nextKey)
        assertEquals("same-069", second.data.first().id.value)
        assertEquals(listOf(50, 50, 20), listOf(first.data.size, second.data.size, third.data.size))
        assertEquals((119 downTo 0).map { "same-%03d".format(it) }, (first.data + second.data + third.data).map { it.id.value })
        assertNull(third.nextKey)
    }

    @Test
    fun passesFilterThroughAndClampsLoadSizeToRepositoryLimit() = runTest {
        val repository = FakeTransactions((0 until 10).map { summary("tx-$it", occurredAt = it.toLong()) })
        val filter = TransactionFilter(type = TransactionType.EXPENSE, noteQuery = "cafe")
        val source = TransactionPagingSource(repository, filter)

        source.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 600, placeholdersEnabled = false))

        assertEquals(filter, repository.filters.single())
        assertEquals(PageRequest.MAX_LIMIT, repository.requests.single().limit)
    }

    @Test
    fun repositoryFailureBecomesLoadError() = runTest {
        val failure = DomainFailure.DatabaseUnavailable("page_transactions")
        val source = TransactionPagingSource(FakeTransactions(emptyList(), failure = failure), TransactionFilter())

        val result = source.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 50, placeholdersEnabled = false))

        val error = result as PagingSource.LoadResult.Error
        assertEquals(failure, (error.throwable as PageLoadException).reason)
    }

    @Test
    fun emptyResultEndsImmediately() = runTest {
        val pager = TestPager(config, TransactionPagingSource(FakeTransactions(emptyList()), TransactionFilter()))
        val page = pager.refresh() as PagingSource.LoadResult.Page
        assertTrue(page.data.isEmpty())
        assertNull(page.nextKey)
    }

    @Test
    fun refreshAlwaysRestartsFromNewestRow() {
        val source = TransactionPagingSource(FakeTransactions(emptyList()), TransactionFilter())
        val state = PagingState<PageCursor, TransactionSummary>(emptyList(), anchorPosition = 120, config = config, leadingPlaceholderCount = 0)
        assertNull(source.getRefreshKey(state))
    }

    private fun keysetOrder(rows: List<TransactionSummary>) =
        rows.sortedWith(compareByDescending<TransactionSummary> { it.occurred.epochMillis }.thenByDescending { it.id.value })

    private fun summary(id: String, occurredAt: Long) = TransactionSummary(
        id = TransactionId(id),
        type = TransactionType.EXPENSE,
        amount = Money(1_000, CurrencyCode.of("VND")),
        categoryName = "Ăn uống",
        accountName = "Ví",
        note = null,
        occurred = InstantAtZone(occurredAt, 0, "UTC"),
        representativeImageUri = null,
    )

    /** Same keyset contract as TransactionRepositoryImpl.page(): `(occurred_at, id) < cursor`, DESC, limit + next cursor. */
    private inner class FakeTransactions(
        rows: List<TransactionSummary>,
        private val failure: DomainFailure? = null,
    ) : TransactionRepository {
        private val sorted = keysetOrder(rows)
        val requests = mutableListOf<PageRequest>()
        val filters = mutableListOf<TransactionFilter>()

        override suspend fun page(filter: TransactionFilter, page: PageRequest): Outcome<Page<TransactionSummary>> {
            requests += page
            filters += filter
            failure?.let { return Outcome.Failure(it) }
            val after = page.before?.let { cursor ->
                sorted.filter {
                    it.occurred.epochMillis < cursor.epochMillis ||
                        (it.occurred.epochMillis == cursor.epochMillis && it.id.value < cursor.id)
                }
            } ?: sorted
            val selected = after.take(page.limit)
            val next = if (after.size > page.limit) {
                PageRequest(page.limit, PageCursor(selected.last().occurred.epochMillis, selected.last().id.value))
            } else null
            return Outcome.Success(Page(selected, next))
        }

        override fun observe(id: TransactionId): Flow<TransactionDetails?> = flowOf(null)
        override fun observeCalendar(range: DateRange, filter: TransactionFilter): Flow<List<CalendarDaySummary>> = flowOf(emptyList())
        override fun observeRecapTransactions(range: DateRange): Flow<List<TransactionDetails>> = flowOf(emptyList())
        override fun observeMapPhotos(filter: TransactionFilter): Flow<List<MapPhoto>> = flowOf(emptyList())
        override fun observeWidgetPhoto(selection: WidgetSelection): Flow<WidgetPhoto?> = flowOf(null)
        override suspend fun widgetPhotoCandidates(limit: Int): List<WidgetPhoto> = emptyList()
        override suspend fun create(command: CreateTransactionCommand): Outcome<TransactionId> = error("unused")
        override suspend fun update(command: UpdateTransactionCommand): Outcome<Unit> = error("unused")
        override suspend fun markDeleted(id: TransactionId, deletedAt: Long): Outcome<DeletedTransaction> = error("unused")
        override suspend fun restore(id: TransactionId): Outcome<Unit> = error("unused")
        override suspend fun purgeDeleted(id: TransactionId): Outcome<PurgedTransactionMedia> = error("unused")
    }
}
