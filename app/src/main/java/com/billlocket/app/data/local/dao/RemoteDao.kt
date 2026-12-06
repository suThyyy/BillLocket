package com.billlocket.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.data.local.entity.RemoteNotificationEntity
import com.billlocket.app.data.local.entity.RemoteShareBillEntity
import com.billlocket.app.data.local.entity.RemoteShareBillParticipantEntity
import com.billlocket.app.data.local.entity.RemoteShareBillWithParticipants
import com.billlocket.app.data.local.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RemoteDao {
    @Query(
        "SELECT * FROM remote_friendships WHERE status = :status AND ((:direction IS NULL) OR direction = :direction) " +
            "ORDER BY updated_at DESC, id DESC",
    )
    fun observeFriendships(status: String, direction: String?): Flow<List<RemoteFriendshipEntity>>

    @Query(
        "SELECT id FROM remote_friendships WHERE status = :status AND ((:direction IS NULL) OR direction = :direction)",
    )
    suspend fun friendshipIds(status: String, direction: String?): List<String>

    @Query("DELETE FROM remote_friendships WHERE status = :status AND ((:direction IS NULL) OR direction = :direction)")
    suspend fun deleteFriendships(status: String, direction: String?)

    @Query("DELETE FROM remote_friendships WHERE id IN (:ids)")
    suspend fun deleteFriendshipsById(ids: List<String>)

    @Query("DELETE FROM remote_friendships WHERE id = :id")
    suspend fun deleteFriendship(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriendships(items: List<RemoteFriendshipEntity>)

    @Upsert
    suspend fun upsertFriendships(items: List<RemoteFriendshipEntity>)

    @Query("SELECT * FROM sync_state WHERE endpoint_key = :key")
    suspend fun syncState(key: String): SyncStateEntity?

    @Upsert
    suspend fun upsertSyncState(state: SyncStateEntity)

    @Query("DELETE FROM sync_state WHERE endpoint_key = :key")
    suspend fun deleteSyncState(key: String)

    /** FULL (CŨ): drop the view's rows then write the fresh list, in one transaction. */
    @Transaction
    suspend fun replaceFriendships(status: String, direction: String?, items: List<RemoteFriendshipEntity>, syncState: SyncStateEntity?) {
        deleteFriendships(status, direction)
        insertFriendships(items)
        syncState?.let { upsertSyncState(it) }
    }

    /** SWR/ETAG: upsert what came back and delete only rows the server no longer lists for this view. */
    @Transaction
    suspend fun mergeFriendships(status: String, direction: String?, items: List<RemoteFriendshipEntity>, syncState: SyncStateEntity?) {
        val keep = items.mapTo(HashSet()) { it.id }
        val stale = friendshipIds(status, direction).filterNot(keep::contains)
        if (stale.isNotEmpty()) deleteFriendshipsById(stale)
        upsertFriendships(items)
        syncState?.let { upsertSyncState(it) }
    }

    @Query("DELETE FROM remote_friendships")
    suspend fun clearFriendships()

    // --- share bills ---

    @Transaction
    @Query("SELECT * FROM remote_share_bills ORDER BY updated_at DESC, id DESC")
    fun observeShareBills(): Flow<List<RemoteShareBillWithParticipants>>

    @Transaction
    @Query("SELECT * FROM remote_share_bills WHERE id = :id")
    fun observeShareBill(id: String): Flow<RemoteShareBillWithParticipants?>

    @Query("SELECT id FROM remote_share_bills")
    suspend fun shareBillIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShareBills(items: List<RemoteShareBillEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShareBillParticipants(items: List<RemoteShareBillParticipantEntity>)

    @Query("DELETE FROM remote_share_bill_participants WHERE share_bill_id IN (:billIds)")
    suspend fun deleteParticipantsOf(billIds: List<String>)

    @Query("DELETE FROM remote_share_bills WHERE id IN (:ids)")
    suspend fun deleteShareBillsById(ids: List<String>)

    @Query("DELETE FROM remote_share_bills")
    suspend fun clearShareBills()

    /** Replaces bills and their participant rows (participants are always rewritten whole for the given bills). */
    @Transaction
    suspend fun upsertShareBills(bills: List<RemoteShareBillWithParticipants>) {
        if (bills.isEmpty()) return
        deleteParticipantsOf(bills.map { it.bill.id })
        upsertShareBillRows(bills.map { it.bill })
        insertShareBillParticipants(bills.flatMap { it.participants })
    }

    @Upsert
    suspend fun upsertShareBillRows(items: List<RemoteShareBillEntity>)

    /** FULL (CŨ): wipe every bill (participants cascade) and write the downloaded list. */
    @Transaction
    suspend fun replaceShareBills(bills: List<RemoteShareBillWithParticipants>, syncState: SyncStateEntity?) {
        clearShareBills()
        insertShareBills(bills.map { it.bill })
        insertShareBillParticipants(bills.flatMap { it.participants })
        syncState?.let { upsertSyncState(it) }
    }

    /** SWR/ETAG: upsert what came back, drop bills the server no longer lists. */
    @Transaction
    suspend fun mergeShareBills(bills: List<RemoteShareBillWithParticipants>, syncState: SyncStateEntity?) {
        val keep = bills.mapTo(HashSet()) { it.bill.id }
        val stale = shareBillIds().filterNot(keep::contains)
        if (stale.isNotEmpty()) deleteShareBillsById(stale)
        upsertShareBills(bills)
        syncState?.let { upsertSyncState(it) }
    }

    // --- notifications ---

    @Query("SELECT * FROM remote_notifications ORDER BY created_at DESC, id DESC")
    fun observeNotifications(): Flow<List<RemoteNotificationEntity>>

    @Query("SELECT COUNT(*) FROM remote_notifications WHERE read_at IS NULL")
    fun observeUnreadNotificationCount(): Flow<Int>

    @Query("SELECT id FROM remote_notifications")
    suspend fun notificationIds(): List<String>

    @Query("SELECT * FROM remote_notifications WHERE id = :id")
    suspend fun notification(id: String): RemoteNotificationEntity?

    @Upsert
    suspend fun upsertNotifications(items: List<RemoteNotificationEntity>)

    @Query("DELETE FROM remote_notifications WHERE id IN (:ids)")
    suspend fun deleteNotificationsById(ids: List<String>)

    @Query("UPDATE remote_notifications SET read_at = :readAt WHERE id = :id AND read_at IS NULL")
    suspend fun markNotificationRead(id: String, readAt: Long)

    @Query("DELETE FROM remote_notifications")
    suspend fun clearNotifications()

    @Transaction
    suspend fun replaceNotifications(items: List<RemoteNotificationEntity>, syncState: SyncStateEntity?) {
        clearNotifications()
        upsertNotifications(items)
        syncState?.let { upsertSyncState(it) }
    }

    @Transaction
    suspend fun mergeNotifications(items: List<RemoteNotificationEntity>, syncState: SyncStateEntity?) {
        val keep = items.mapTo(HashSet()) { it.id }
        val stale = notificationIds().filterNot(keep::contains)
        if (stale.isNotEmpty()) deleteNotificationsById(stale)
        upsertNotifications(items)
        syncState?.let { upsertSyncState(it) }
    }

    @Query("DELETE FROM sync_state")
    suspend fun clearSyncState()

    /** Logout / user switch: every `remote_*` table and `sync_state` go together. Add new remote tables here. */
    @Transaction
    suspend fun clearAllRemote() {
        clearFriendships()
        clearShareBills()
        clearNotifications()
        clearSyncState()
    }
}
