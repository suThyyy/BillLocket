package com.billlocket.app.network

import com.billlocket.app.data.local.entity.SyncStateEntity
import com.billlocket.app.perf.PerfFlags.SyncMode
import okhttp3.HttpUrl
import okhttp3.Request
import org.json.JSONObject

/** One page of a keyset list (HOP-DONG-API §0); [NotModified] only for the first page with `If-None-Match`. */
sealed interface PageFetch<out T> {
    val bodyBytes: Int

    data object NotModified : PageFetch<Nothing> {
        override val bodyBytes: Int = 0
    }

    data class Page<T>(
        val items: List<T>,
        val nextCursor: String?,
        val etag: String?,
        val serverTime: String?,
        override val bodyBytes: Int,
    ) : PageFetch<T>
}

/** Result of walking every page of an [ETag] list. */
sealed interface ListSync<out T> {
    val bodyBytes: Long
    val pages: Int

    data class NotModified(override val bodyBytes: Long, override val pages: Int) : ListSync<Nothing>

    data class Fetched<T>(
        val items: List<T>,
        val syncState: SyncStateEntity,
        override val bodyBytes: Long,
        override val pages: Int,
    ) : ListSync<T>
}

/** GET [url] with `limit` fixed (the ETag of page one ignores limit, §3.1.6) and parse `items` with [parse]. */
suspend fun <T> BackendHttp.fetchPage(url: HttpUrl, cursor: String?, ifNoneMatch: String?, parse: (JSONObject) -> T): PageFetch<T> {
    val pageUrl = url.newBuilder()
        .addQueryParameter("limit", PAGE_LIMIT.toString())
        .apply { if (!cursor.isNullOrEmpty()) addQueryParameter("cursor", cursor) }
        .build()
    val request = Request.Builder().url(pageUrl).get()
        .apply { if (cursor.isNullOrEmpty() && ifNoneMatch != null) header("If-None-Match", ifNoneMatch) }
        .build()
    val result = expectSuccess(request)
    if (result.code == 304) return PageFetch.NotModified
    val json = result.json()
    val array = json.optJSONArray("items")
    return PageFetch.Page(
        items = List(array?.length() ?: 0) { parse(array!!.getJSONObject(it)) },
        nextCursor = if (json.isNull("nextCursor")) null else json.optString("nextCursor").ifBlank { null },
        etag = result.headers["ETag"],
        serverTime = result.headers["X-Server-Time"],
        bodyBytes = result.body.size,
    )
}

/** Walks all pages; only the first sends [ifNoneMatch]. FULL never stores an ETag so the old path stays ETag-free. */
suspend fun <T> collectAllPages(
    endpointKey: String,
    mode: SyncMode,
    ifNoneMatch: String?,
    fetch: suspend (cursor: String?, ifNoneMatch: String?) -> PageFetch<T>,
): ListSync<T> {
    var cursor: String? = null
    var bytes = 0L
    var pages = 0
    var etag: String? = null
    var serverTime: String? = null
    val items = ArrayList<T>()
    do {
        val page = fetch(cursor, ifNoneMatch.takeIf { cursor == null })
        pages++
        bytes += page.bodyBytes
        when (page) {
            PageFetch.NotModified -> return ListSync.NotModified(bytes, pages)
            is PageFetch.Page -> {
                if (cursor == null) {
                    etag = page.etag
                    serverTime = page.serverTime
                }
                items += page.items
                cursor = page.nextCursor
            }
        }
    } while (cursor != null)
    val state = SyncStateEntity(endpointKey, if (mode == SyncMode.FULL) null else etag, serverTime, System.currentTimeMillis())
    return ListSync.Fetched(items, state, bytes, pages)
}

const val PAGE_LIMIT = 50

fun JSONObject.optStringOrNull(name: String): String? = if (!has(name) || isNull(name)) null else optString(name).ifBlank { null }
