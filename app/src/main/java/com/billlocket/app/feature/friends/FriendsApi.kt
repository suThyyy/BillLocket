package com.billlocket.app.feature.friends

import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.network.BackendException
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.network.toHttpException
import com.billlocket.app.network.toJsonBody
import java.time.Instant
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

/** The three lists of `GET /friendships?view=`; [status]/[direction] select the same rows from the Room cache. */
enum class FriendsView(val query: String, val status: String, val direction: String?) {
    FRIENDS("friends", "accepted", null),
    INCOMING("incoming", "pending", "incoming"),
    OUTGOING("outgoing", "pending", "outgoing"),
    ;

    val endpointKey: String get() = "friendships:$query"
}

data class FriendshipDto(
    val id: String,
    val status: String,
    val direction: String?,
    val otherUserId: String,
    val otherUserName: String,
    val otherDisplayName: String,
    val createdAt: Long,
    val respondedAt: Long?,
    val updatedAt: Long,
    val deleted: Boolean,
) {
    fun toEntity() = RemoteFriendshipEntity(
        id = id,
        status = status,
        direction = direction,
        otherUserId = otherUserId,
        otherUserName = otherUserName,
        otherDisplayName = otherDisplayName,
        createdAt = createdAt,
        respondedAt = respondedAt,
        updatedAt = updatedAt,
    )
}

/** Server sends UTC with `Z` (HOP-DONG-API §3.1.8); `+00:00` is accepted too because older Android `Instant.parse` rejects offsets. */
internal fun parseIsoMillis(value: String?): Long? {
    val text = value?.takeIf { it.isNotBlank() && it != "null" } ?: return null
    return runCatching { Instant.parse(text).toEpochMilli() }
        .recoverCatching { OffsetDateTime.parse(text).toInstant().toEpochMilli() }
        .getOrNull()
}

private fun JSONObject.optStringOrNull(name: String): String? =
    if (isNull(name)) null else optString(name).ifBlank { null }

fun parseFriendship(json: JSONObject): FriendshipDto {
    val other = json.getJSONObject("otherUser")
    return FriendshipDto(
        id = json.getString("id"),
        status = json.getString("status"),
        direction = json.optStringOrNull("direction"),
        otherUserId = other.getString("userId"),
        otherUserName = other.optString("userName"),
        otherDisplayName = other.optStringOrNull("displayName") ?: other.optString("userName"),
        createdAt = parseIsoMillis(json.optStringOrNull("createdAt")) ?: 0L,
        respondedAt = parseIsoMillis(json.optStringOrNull("respondedAt")),
        updatedAt = parseIsoMillis(json.optStringOrNull("updatedAt")) ?: 0L,
        deleted = json.optBoolean("deleted", false),
    )
}

sealed interface FriendsPageResult {
    val bodyBytes: Int

    data object NotModified : FriendsPageResult {
        override val bodyBytes: Int = 0
    }

    data class Page(
        val items: List<FriendshipDto>,
        val nextCursor: String?,
        val etag: String?,
        val serverTime: String?,
        override val bodyBytes: Int,
    ) : FriendsPageResult
}

@Singleton
class FriendsApi @Inject constructor(private val http: BackendHttp) {
    /** [ifNoneMatch] is only sent for the first page (HOP-DONG-API §0). */
    suspend fun list(view: FriendsView, cursor: String?, ifNoneMatch: String?): FriendsPageResult {
        val url = http.url("friendships").newBuilder()
            .addQueryParameter("view", view.query)
            .addQueryParameter("limit", PAGE_LIMIT.toString())
            .apply { if (!cursor.isNullOrEmpty()) addQueryParameter("cursor", cursor) }
            .build()
        val request = okhttp3.Request.Builder().url(url).get()
            .apply { if (cursor.isNullOrEmpty() && ifNoneMatch != null) header("If-None-Match", ifNoneMatch) }
            .build()
        val result = http.expectSuccess(request)
        if (result.code == 304) return FriendsPageResult.NotModified
        val json = result.json()
        val array = json.optJSONArray("items")
        val items = (0 until (array?.length() ?: 0)).map { parseFriendship(array!!.getJSONObject(it)) }
        return FriendsPageResult.Page(
            items = items,
            nextCursor = if (json.isNull("nextCursor")) null else json.optString("nextCursor").ifBlank { null },
            etag = result.headers["ETag"],
            serverTime = result.headers["X-Server-Time"],
            bodyBytes = result.body.size,
        )
    }

    suspend fun sendRequest(targetUserId: String): FriendshipDto {
        val body = JSONObject().put("targetUserId", targetUserId).toJsonBody()
        return parseFriendship(http.expectSuccess(http.request("friendships/requests").post(body).build()).json())
    }

    suspend fun accept(id: String): FriendshipDto =
        parseFriendship(http.expectSuccess(http.request("friendships/${id.encoded()}/accept").post(EMPTY_JSON.toJsonBody()).build()).json())

    suspend fun reject(id: String) {
        http.expectSuccess(http.request("friendships/${id.encoded()}/reject").post(EMPTY_JSON.toJsonBody()).build())
    }

    /** Cancel an outgoing request or unfriend. */
    suspend fun delete(id: String) {
        http.expectSuccess(http.request("friendships/${id.encoded()}").delete().build())
    }

    private fun String.encoded(): String = also { require(SAFE_ID.matches(it)) { "Unexpected id" } }

    private companion object {
        const val PAGE_LIMIT = 50
        val EMPTY_JSON = JSONObject()
        val SAFE_ID = Regex("[A-Za-z0-9-]{1,64}")
    }
}

/** `friendshipId` extension of 409 REQUEST_ALREADY_PENDING: the other user already invited us. */
fun BackendException.Http.pendingFriendshipId(): String? =
    problem?.optString("friendshipId")?.ifBlank { null }

/** `direction` extension of 409 REQUEST_ALREADY_PENDING (§3.1.3): `incoming` means they invited us first. */
fun BackendException.Http.pendingDirection(): String? =
    problem?.optString("direction")?.ifBlank { null }
