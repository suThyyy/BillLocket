package com.billlocket.app.feature.inbox

import com.billlocket.app.data.local.dao.RemoteDao
import com.billlocket.app.data.local.entity.RemoteNotificationEntity
import com.billlocket.app.feature.friends.SyncReport
import com.billlocket.app.feature.friends.parseIsoMillis
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.network.ListSync
import com.billlocket.app.network.PageFetch
import com.billlocket.app.network.collectAllPages
import com.billlocket.app.network.fetchPage
import com.billlocket.app.network.optStringOrNull
import com.billlocket.app.network.toJsonBody
import com.billlocket.app.perf.PerfFlags.SyncMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

object NotificationTypes {
    const val FRIEND_REQUEST = "friend_request"
    const val FRIEND_ACCEPTED = "friend_accepted"
    const val BILL_ADDED = "bill_added"
    const val BILL_CLAIMED_PAID = "bill_claimed_paid"
    const val BILL_CONFIRMED = "bill_confirmed"

    fun isBill(type: String) = type.startsWith("bill_")
    fun isFriend(type: String) = type.startsWith("friend_")
}

fun parseNotification(json: JSONObject) = RemoteNotificationEntity(
    id = json.getString("id"),
    type = json.optString("type"),
    entityId = json.optString("entityId"),
    title = json.optString("title"),
    body = json.optString("body"),
    createdAt = parseIsoMillis(json.optStringOrNull("createdAt")) ?: 0L,
    readAt = parseIsoMillis(json.optStringOrNull("readAt")),
)

@Singleton
class InboxApi @Inject constructor(private val http: BackendHttp) {
    suspend fun list(cursor: String?, ifNoneMatch: String?): PageFetch<RemoteNotificationEntity> =
        http.fetchPage(http.url("notifications"), cursor, ifNoneMatch, ::parseNotification)

    suspend fun markRead(id: String) {
        require(Regex("[A-Za-z0-9-]{1,64}").matches(id)) { "Unexpected id" }
        http.expectSuccess(http.request("notifications/$id/read").post(JSONObject().toJsonBody()).build())
    }
}

data class InboxSync(val report: SyncReport, val newUnread: List<RemoteNotificationEntity>)

@Singleton
class InboxRepository @Inject constructor(
    private val api: InboxApi,
    private val dao: RemoteDao,
) {
    fun observe(): Flow<List<RemoteNotificationEntity>> = dao.observeNotifications()

    fun observeUnreadCount(): Flow<Int> = dao.observeUnreadNotificationCount()

    suspend fun find(id: String): RemoteNotificationEntity? = dao.notification(id)

    /** `notifications:all`; [newUnread] are unread items that were not in the cache before (what polling announces). */
    suspend fun refresh(mode: SyncMode): InboxSync {
        val etag = if (mode == SyncMode.ETAG) dao.syncState(ENDPOINT_KEY)?.etag else null
        return when (val sync = collectAllPages(ENDPOINT_KEY, mode, etag, api::list)) {
            is ListSync.NotModified -> InboxSync(SyncReport(true, sync.bodyBytes, 0, sync.pages), emptyList())
            is ListSync.Fetched -> {
                // The first sync after login only seeds the cache; announcing the whole backlog would spam the user.
                val firstSync = dao.syncState(ENDPOINT_KEY) == null
                val known = dao.notificationIds().toHashSet()
                val fresh = if (firstSync) emptyList() else sync.items.filter { it.id !in known && it.readAt == null }
                if (mode == SyncMode.FULL) dao.replaceNotifications(sync.items, sync.syncState) else dao.mergeNotifications(sync.items, sync.syncState)
                InboxSync(SyncReport(false, sync.bodyBytes, sync.items.size, sync.pages), fresh)
            }
        }
    }

    suspend fun markRead(id: String) {
        dao.markNotificationRead(id, System.currentTimeMillis())
        api.markRead(id)
    }

    companion object {
        const val ENDPOINT_KEY = "notifications:all"
    }
}
