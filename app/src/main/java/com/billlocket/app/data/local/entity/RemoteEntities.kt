package com.billlocket.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** Cache of server friendships (HOP-DONG-API §3). Times are epoch millis UTC. Cleared on logout / user switch. */
@Entity(
    tableName = "remote_friendships",
    indices = [Index(value = ["status", "direction", "updated_at"])],
)
data class RemoteFriendshipEntity(
    @PrimaryKey val id: String,
    val status: String,
    val direction: String?,
    @ColumnInfo(name = "other_user_id") val otherUserId: String,
    @ColumnInfo(name = "other_user_name") val otherUserName: String,
    @ColumnInfo(name = "other_display_name") val otherDisplayName: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "responded_at") val respondedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** Per-endpoint sync cursor: last ETag and `X-Server-Time` of the first page. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey @ColumnInfo(name = "endpoint_key") val endpointKey: String,
    val etag: String?,
    @ColumnInfo(name = "server_time") val serverTime: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** Cache of `ShareBillDto` (HOP-DONG-API §4) without participants. Amounts are VND minor units, times epoch millis UTC. */
@Entity(
    tableName = "remote_share_bills",
    indices = [Index(value = ["updated_at"])],
)
data class RemoteShareBillEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "total_amount_minor") val totalAmountMinor: Long,
    @ColumnInfo(name = "split_mode") val splitMode: String,
    val status: String,
    @ColumnInfo(name = "created_by_user_id") val createdByUserId: String,
    @ColumnInfo(name = "created_by_user_name") val createdByUserName: String,
    @ColumnInfo(name = "created_by_display_name") val createdByDisplayName: String,
    @ColumnInfo(name = "client_transaction_id") val clientTransactionId: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "remote_share_bill_participants",
    primaryKeys = ["share_bill_id", "user_id"],
    foreignKeys = [
        ForeignKey(
            entity = RemoteShareBillEntity::class,
            parentColumns = ["id"],
            childColumns = ["share_bill_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["share_bill_id"])],
)
data class RemoteShareBillParticipantEntity(
    @ColumnInfo(name = "share_bill_id") val shareBillId: String,
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "user_name") val userName: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "share_amount_minor") val shareAmountMinor: Long,
    @ColumnInfo(name = "paid_status") val paidStatus: String,
    @ColumnInfo(name = "claimed_paid_at") val claimedPaidAt: Long?,
    @ColumnInfo(name = "confirmed_at") val confirmedAt: Long?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

data class RemoteShareBillWithParticipants(
    @Embedded val bill: RemoteShareBillEntity,
    @Relation(parentColumn = "id", entityColumn = "share_bill_id")
    val participants: List<RemoteShareBillParticipantEntity>,
)

/** Cache of `GET /notifications` (HOP-DONG-API §5). */
@Entity(
    tableName = "remote_notifications",
    indices = [Index(value = ["created_at"])],
)
data class RemoteNotificationEntity(
    @PrimaryKey val id: String,
    val type: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    val title: String,
    val body: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "read_at") val readAt: Long?,
)
