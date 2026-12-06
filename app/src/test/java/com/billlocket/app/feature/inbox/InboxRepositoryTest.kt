package com.billlocket.app.feature.inbox

import com.billlocket.app.data.local.FakeRemoteDao
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.perf.PerfFlags.SyncMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InboxRepositoryTest {
    private val server = MockWebServer().apply { start() }
    private val dao = FakeRemoteDao()
    private val repository = InboxRepository(InboxApi(BackendHttp(OkHttpClient()) { server.url("/").toString() }), dao)

    @After
    fun tearDown() = server.shutdown()

    private fun item(id: String, created: String, read: Boolean = false) =
        """{"id":"$id","type":"bill_added","entityId":"b1","title":"T$id","body":"B","createdAt":"$created","readAt":${if (read) "\"2026-12-06T09:00:00Z\"" else "null"}}"""

    private fun page(vararg items: String) = MockResponse()
        .setBody("""{"items":[${items.joinToString(",")}],"nextCursor":null}""")
        .setHeader("ETag", "W/\"n-${items.size}\"")

    @Test
    fun `first sync only seeds, later syncs announce new unread items, 304 announces nothing`() = runBlocking {
        server.enqueue(page(item("n1", "2026-12-06T08:00:00Z")))
        assertTrue(repository.refresh(SyncMode.ETAG).newUnread.isEmpty())

        server.enqueue(page(item("n2", "2026-12-06T08:05:00Z"), item("n3", "2026-12-06T08:06:00Z", read = true), item("n1", "2026-12-06T08:00:00Z")))
        assertEquals(listOf("n2"), repository.refresh(SyncMode.ETAG).newUnread.map { it.id })

        server.enqueue(MockResponse().setResponseCode(304))
        val third = repository.refresh(SyncMode.ETAG)
        assertTrue(third.report.notModified)
        assertTrue(third.newUnread.isEmpty())
        server.takeRequest(); server.takeRequest()
        assertEquals("W/\"n-3\"", server.takeRequest().getHeader("If-None-Match"))
    }

    @Test
    fun `list is shown by createdAt desc and markRead updates the cache then posts`() = runBlocking {
        server.enqueue(page(item("old", "2026-12-01T00:00:00Z"), item("new", "2026-12-06T00:00:00Z")))
        repository.refresh(SyncMode.SWR)
        assertEquals(listOf("new", "old"), repository.observe().first().map { it.id })
        assertEquals(2, repository.observeUnreadCount().first())

        server.enqueue(MockResponse().setResponseCode(204))
        repository.markRead("new")
        assertEquals(1, repository.observeUnreadCount().first())
        server.takeRequest()
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/api/v1/notifications/new/read", post.path)
    }
}
