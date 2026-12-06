package com.billlocket.app.feature.sharebill

import com.billlocket.app.data.local.dao.RemoteDao
import com.billlocket.app.data.local.entity.RemoteShareBillWithParticipants
import com.billlocket.app.feature.friends.SyncReport
import com.billlocket.app.network.ListSync
import com.billlocket.app.network.collectAllPages
import com.billlocket.app.perf.PerfFlags.SyncMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ShareBillRepository @Inject constructor(
    private val api: ShareBillApi,
    private val dao: RemoteDao,
) {
    fun observeAll(): Flow<List<RemoteShareBillWithParticipants>> = dao.observeShareBills()

    fun observe(id: String): Flow<RemoteShareBillWithParticipants?> = dao.observeShareBill(id)

    /** Same FULL / SWR / ETAG contract as friends (N3), endpoint `share-bills:all`. */
    suspend fun refresh(mode: SyncMode): SyncReport {
        val etag = if (mode == SyncMode.ETAG) dao.syncState(ENDPOINT_KEY)?.etag else null
        return when (val sync = collectAllPages(ENDPOINT_KEY, mode, etag, api::list)) {
            is ListSync.NotModified -> SyncReport(notModified = true, bodyBytes = sync.bodyBytes, items = 0, pages = sync.pages)
            is ListSync.Fetched -> {
                val (deleted, live) = sync.items.partition { it.deleted }
                val bills = live.map { it.bill }
                if (deleted.isNotEmpty()) dao.deleteShareBillsById(deleted.map { it.bill.bill.id })
                if (mode == SyncMode.FULL) dao.replaceShareBills(bills, sync.syncState) else dao.mergeShareBills(bills, sync.syncState)
                SyncReport(notModified = false, bodyBytes = sync.bodyBytes, items = bills.size, pages = sync.pages)
            }
        }
    }

    suspend fun refreshOne(id: String) = store(api.get(id))

    suspend fun create(request: CreateShareBillRequest, idempotencyKey: String): CreatedShareBill =
        api.create(request, idempotencyKey).also { store(it.dto) }

    suspend fun claimPaid(id: String, idempotencyKey: String) = store(api.claimPaid(id, idempotencyKey))

    suspend fun confirm(id: String, userId: String, idempotencyKey: String) = store(api.confirm(id, userId, idempotencyKey))

    suspend fun cancel(id: String) {
        api.cancel(id)
        dao.deleteShareBillsById(listOf(id))
    }

    private suspend fun store(dto: ShareBillDto): RemoteShareBillWithParticipants {
        if (dto.deleted) dao.deleteShareBillsById(listOf(dto.bill.bill.id)) else dao.upsertShareBills(listOf(dto.bill))
        return dto.bill
    }

    companion object {
        const val ENDPOINT_KEY = "share-bills:all"
    }
}
