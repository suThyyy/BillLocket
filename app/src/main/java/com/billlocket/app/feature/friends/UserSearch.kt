package com.billlocket.app.feature.friends

import com.billlocket.app.network.BackendHttp
import com.billlocket.app.network.toHttpException
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

enum class SearchFriendship { FRIENDS, PENDING_OUTGOING, PENDING_INCOMING }

data class UserSearchItem(
    val userId: String,
    val userName: String,
    val displayName: String,
    val friendshipId: String? = null,
    val friendship: SearchFriendship? = null,
)

data class UserSearchResult(val query: String, val items: List<UserSearchItem>, val complete: Boolean)

/** Same normalization as the server (trim + lowercase) so cache keys match what was searched. */
fun normalizeSearchQuery(raw: String): String = raw.trim().lowercase().take(MAX_SEARCH_LENGTH)

const val MIN_SEARCH_LENGTH = 2

/** Server answers 400 outside 2..20 characters after trim (§2, §3.1). */
const val MAX_SEARCH_LENGTH = 20

fun parseUserSearch(query: String, json: JSONObject): UserSearchResult {
    val array = json.optJSONArray("items")
    val items = (0 until (array?.length() ?: 0)).map { index ->
        val item = array!!.getJSONObject(index)
        val friendship = item.optJSONObject("friendship")
        UserSearchItem(
            userId = item.getString("userId"),
            userName = item.optString("userName"),
            displayName = if (item.isNull("displayName")) item.optString("userName") else item.optString("displayName"),
            friendshipId = friendship?.optString("id")?.ifBlank { null },
            friendship = when (friendship?.optString("status")) {
                "friends" -> SearchFriendship.FRIENDS
                "pending_outgoing" -> SearchFriendship.PENDING_OUTGOING
                "pending_incoming" -> SearchFriendship.PENDING_INCOMING
                else -> null
            },
        )
    }
    return UserSearchResult(query, items, json.optBoolean("complete", false))
}

@Singleton
class UserSearchApi @Inject constructor(private val http: BackendHttp) {
    /** [legacy] asks the dev server for the old `LIKE '%q%'` search (HOP-DONG-API §2, N6). */
    suspend fun search(query: String, legacy: Boolean, onCancel: () -> Unit): UserSearchResult {
        val url = http.url("users/search").newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("limit", LIMIT.toString())
            .build()
        val request = okhttp3.Request.Builder().url(url).get()
            .apply { if (legacy) header("X-Perf-Mode", "legacy") }
            .build()
        val result = http.execute(request, onCancel)
        if (!result.isSuccessful) throw result.toHttpException()
        return parseUserSearch(query, result.json())
    }

    private companion object {
        const val LIMIT = 20
    }
}

/**
 * Client prefix cache (N6). A `complete` answer for prefix P holds every user whose name starts with P,
 * so any longer query Q starting with P is answered by filtering P's items in memory.
 */
class SearchPrefixCache(private val maxEntries: Int = 32) {
    private val entries = object : LinkedHashMap<String, UserSearchResult>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, UserSearchResult>?): Boolean = size > maxEntries
    }

    @Synchronized
    fun put(result: UserSearchResult) {
        if (result.complete) entries[normalizeSearchQuery(result.query)] = result
    }

    @Synchronized
    fun lookup(rawQuery: String): UserSearchResult? {
        val query = normalizeSearchQuery(rawQuery)
        val source = entries.entries
            .filter { (key, _) -> query.startsWith(key) }
            .maxByOrNull { it.key.length }
            ?.value ?: return null
        val items = if (normalizeSearchQuery(source.query) == query) source.items
        else source.items.filter { it.userName.lowercase().startsWith(query) }
        return UserSearchResult(rawQuery, items, complete = true)
    }

    @Synchronized
    fun clear() = entries.clear()
}
