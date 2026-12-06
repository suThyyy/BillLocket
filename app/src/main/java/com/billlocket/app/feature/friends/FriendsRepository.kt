package com.billlocket.app.feature.friends

import com.billlocket.app.data.local.dao.RemoteDao
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.data.local.entity.SyncStateEntity
import com.billlocket.app.perf.PerfFlags.SyncMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

data class SyncReport(
    val notModified: Boolean,
    val bodyBytes: Long,
    val items: Int,
    val pages: Int,
)

@Singleton
class FriendsRepository @Inject constructor(
    private val api: FriendsApi,
    private val dao: RemoteDao,
) {
    fun observe(view: FriendsView): Flow<List<RemoteFriendshipEntity>> = dao.observeFriendships(view.status, view.direction)

    /**
     * Downloads every page of [view]. FULL (CŨ) rewrites the view's rows; SWR/ETAG merge them.
     * ETAG sends the stored ETag on the first page and stops on 304 without parsing or touching the DB.
     */
    suspend fun refresh(view: FriendsView, mode: SyncMode): SyncReport {
        val ifNoneMatch = if (mode == SyncMode.ETAG) dao.syncState(view.endpointKey)?.etag else null
        var cursor: String? = null
        var bytes = 0L
        var pages = 0
        var etag: String? = null
        var serverTime: String? = null
        val items = ArrayList<RemoteFriendshipEntity>()
        val tombstones = ArrayList<String>()
        do {
            val page = api.list(view, cursor, ifNoneMatch.takeIf { cursor == null })
            pages++
            bytes += page.bodyBytes
            when (page) {
                FriendsPageResult.NotModified -> return SyncReport(notModified = true, bodyBytes = bytes, items = 0, pages = pages)
                is FriendsPageResult.Page -> {
                    if (cursor == null) {
                        etag = page.etag
                        serverTime = page.serverTime
                    }
                    // Tombstones may carry any final status (§3.1.2): drop them from the cache by id, whatever view holds them.
                    page.items.forEach { item ->
                        when {
                            item.deleted -> tombstones += item.id
                            item.status == view.status && (view.direction == null || item.direction == view.direction) -> items += item.toEntity()
                        }
                    }
                    cursor = page.nextCursor
                }
            }
        } while (cursor != null)

        val state = SyncStateEntity(
            endpointKey = view.endpointKey,
            etag = if (mode == SyncMode.FULL) null else etag,
            serverTime = serverTime,
            updatedAt = System.currentTimeMillis(),
        )
        if (tombstones.isNotEmpty()) dao.deleteFriendshipsById(tombstones)
        if (mode == SyncMode.FULL) {
            dao.replaceFriendships(view.status, view.direction, items, state)
        } else {
            dao.mergeFriendships(view.status, view.direction, items, state)
        }
        return SyncReport(notModified = false, bodyBytes = bytes, items = items.size, pages = pages)
    }

    suspend fun accept(id: String): FriendshipDto = api.accept(id).also { dao.upsertFriendships(listOf(it.toEntity())) }

    suspend fun reject(id: String) {
        api.reject(id)
        dao.deleteFriendship(id)
    }

    /** Cancel an outgoing request or unfriend. */
    suspend fun remove(id: String) {
        api.delete(id)
        dao.deleteFriendship(id)
    }

    suspend fun sendRequest(targetUserId: String): FriendshipDto =
        api.sendRequest(targetUserId).also { dao.upsertFriendships(listOf(it.toEntity())) }
}
