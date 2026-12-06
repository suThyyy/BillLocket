package com.billlocket.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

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
