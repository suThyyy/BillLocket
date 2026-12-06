package com.billlocket.app.data.local

import com.billlocket.app.data.local.dao.RemoteDao
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.data.local.entity.RemoteNotificationEntity
import com.billlocket.app.data.local.entity.RemoteShareBillEntity
import com.billlocket.app.data.local.entity.RemoteShareBillParticipantEntity
import com.billlocket.app.data.local.entity.RemoteShareBillWithParticipants
import com.billlocket.app.data.local.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [RemoteDao] for JVM tests; the @Transaction default methods of the interface run unchanged on top. */
class FakeRemoteDao : RemoteDao {
    val rows = MutableStateFlow<List<RemoteFriendshipEntity>>(emptyList())
    val bills = MutableStateFlow<List<RemoteShareBillEntity>>(emptyList())
    val participants = MutableStateFlow<List<RemoteShareBillParticipantEntity>>(emptyList())
    val notifications = MutableStateFlow<List<RemoteNotificationEntity>>(emptyList())
    val states = mutableMapOf<String, SyncStateEntity>()
    var writes = 0

    private fun matches(e: RemoteFriendshipEntity, status: String, direction: String?) =
        e.status == status && (direction == null || e.direction == direction)

    override fun observeFriendships(status: String, direction: String?): Flow<List<RemoteFriendshipEntity>> =
        rows.map { list -> list.filter { matches(it, status, direction) } }

    override suspend fun friendshipIds(status: String, direction: String?) = rows.value.filter { matches(it, status, direction) }.map { it.id }

    override suspend fun deleteFriendships(status: String, direction: String?) {
        writes++
        rows.value = rows.value.filterNot { matches(it, status, direction) }
    }

    override suspend fun deleteFriendshipsById(ids: List<String>) {
        writes++
        rows.value = rows.value.filterNot { it.id in ids }
    }

    override suspend fun deleteFriendship(id: String) = deleteFriendshipsById(listOf(id))

    override suspend fun insertFriendships(items: List<RemoteFriendshipEntity>) = upsertFriendships(items)

    override suspend fun upsertFriendships(items: List<RemoteFriendshipEntity>) {
        writes++
        val ids = items.map { it.id }.toSet()
        rows.value = rows.value.filterNot { it.id in ids } + items
    }

    override suspend fun syncState(key: String) = states[key]

    override suspend fun upsertSyncState(state: SyncStateEntity) {
        writes++
        states[state.endpointKey] = state
    }

    override suspend fun deleteSyncState(key: String) {
        states.remove(key)
    }

    override suspend fun clearFriendships() {
        rows.value = emptyList()
    }

    override suspend fun clearSyncState() = states.clear()

    private fun withParticipants(bill: RemoteShareBillEntity) =
        RemoteShareBillWithParticipants(bill, participants.value.filter { it.shareBillId == bill.id }.sortedBy { it.sortOrder })

    override fun observeShareBills(): Flow<List<RemoteShareBillWithParticipants>> =
        bills.map { list -> list.sortedByDescending { it.updatedAt }.map(::withParticipants) }

    override fun observeShareBill(id: String): Flow<RemoteShareBillWithParticipants?> =
        bills.map { list -> list.firstOrNull { it.id == id }?.let(::withParticipants) }

    override suspend fun shareBillIds() = bills.value.map { it.id }

    override suspend fun insertShareBills(items: List<RemoteShareBillEntity>) = upsertShareBillRows(items)

    override suspend fun insertShareBillParticipants(items: List<RemoteShareBillParticipantEntity>) {
        writes++
        val keys = items.map { it.shareBillId to it.userId }.toSet()
        participants.value = participants.value.filterNot { (it.shareBillId to it.userId) in keys } + items
    }

    override suspend fun deleteParticipantsOf(billIds: List<String>) {
        participants.value = participants.value.filterNot { it.shareBillId in billIds }
    }

    override suspend fun deleteShareBillsById(ids: List<String>) {
        writes++
        bills.value = bills.value.filterNot { it.id in ids }
        deleteParticipantsOf(ids)
    }

    override suspend fun clearShareBills() {
        bills.value = emptyList()
        participants.value = emptyList()
    }

    override suspend fun upsertShareBillRows(items: List<RemoteShareBillEntity>) {
        writes++
        val ids = items.map { it.id }.toSet()
        bills.value = bills.value.filterNot { it.id in ids } + items
    }

    override fun observeNotifications(): Flow<List<RemoteNotificationEntity>> =
        notifications.map { list -> list.sortedByDescending { it.createdAt } }

    override fun observeUnreadNotificationCount(): Flow<Int> = notifications.map { list -> list.count { it.readAt == null } }

    override suspend fun notificationIds() = notifications.value.map { it.id }

    override suspend fun notification(id: String) = notifications.value.firstOrNull { it.id == id }

    override suspend fun upsertNotifications(items: List<RemoteNotificationEntity>) {
        writes++
        val ids = items.map { it.id }.toSet()
        notifications.value = notifications.value.filterNot { it.id in ids } + items
    }

    override suspend fun deleteNotificationsById(ids: List<String>) {
        notifications.value = notifications.value.filterNot { it.id in ids }
    }

    override suspend fun markNotificationRead(id: String, readAt: Long) {
        notifications.value = notifications.value.map { if (it.id == id && it.readAt == null) it.copy(readAt = readAt) else it }
    }

    override suspend fun clearNotifications() {
        notifications.value = emptyList()
    }
}
