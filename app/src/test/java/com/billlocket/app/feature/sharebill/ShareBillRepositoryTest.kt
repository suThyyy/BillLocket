package com.billlocket.app.feature.sharebill

import com.billlocket.app.data.local.FakeRemoteDao
import com.billlocket.app.network.BackendException
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.perf.PerfFlags.SyncMode
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ShareBillRepositoryTest {
    private val server = MockWebServer().apply { start() }
    private val dao = FakeRemoteDao()
    private val repository = ShareBillRepository(ShareBillApi(BackendHttp(OkHttpClient()) { server.url("/").toString() }), dao)

    @After
    fun tearDown() = server.shutdown()

    private fun billJson(id: String, deleted: Boolean = false, status: String = "open") = """
        {"id":"$id","title":"Lẩu","currencyCode":"VND","totalAmountMinor":600000,"splitMode":"equal","status":"$status",
         "createdBy":{"userId":"u1","userName":"me","displayName":"Me"},
         "participants":[
           {"userId":"u1","userName":"me","displayName":"Me","shareAmountMinor":200000,"paidStatus":"confirmed","claimedPaidAt":null,"confirmedAt":"2026-12-06T08:00:00Z"},
           {"userId":"u2","userName":"an","displayName":null,"shareAmountMinor":200000,"paidStatus":"unpaid","claimedPaidAt":null,"confirmedAt":null}],
         "clientTransactionId":"t1","createdAt":"2026-12-06T08:00:00Z","updatedAt":"2026-12-06T08:00:0${id.last()}Z","deleted":$deleted}
    """.trimIndent()

    private fun page(vararg items: String) = MockResponse()
        .setBody("""{"items":[${items.joinToString(",")}],"nextCursor":null}""")
        .setHeader("ETag", "W/\"v1-${items.size}-9\"")

    @Test
    fun `etag sync stores bills with participants and a 304 writes nothing`() = runBlocking {
        server.enqueue(page(billJson("b1"), billJson("b2")))
        repository.refresh(SyncMode.ETAG)
        assertEquals(setOf("b1", "b2"), dao.bills.value.map { it.id }.toSet())
        assertEquals(4, dao.participants.value.size)
        assertEquals("an", dao.participants.value.first { it.userId == "u2" }.displayName)
        assertEquals("W/\"v1-2-9\"", dao.states[ShareBillRepository.ENDPOINT_KEY]!!.etag)
        assertTrue(server.takeRequest().path!!.startsWith("/api/v1/share-bills?limit=50"))

        server.enqueue(MockResponse().setResponseCode(304))
        val writes = dao.writes
        assertTrue(repository.refresh(SyncMode.ETAG).notModified)
        assertEquals(writes, dao.writes)
        assertEquals("W/\"v1-2-9\"", server.takeRequest().getHeader("If-None-Match"))
    }

    @Test
    fun `tombstoned and vanished bills leave the cache with their participants`() = runBlocking {
        server.enqueue(page(billJson("b1"), billJson("b2")))
        repository.refresh(SyncMode.SWR)
        server.enqueue(page(billJson("b1", deleted = true, status = "cancelled")))
        repository.refresh(SyncMode.SWR)
        assertTrue(dao.bills.value.isEmpty())
        assertTrue(dao.participants.value.isEmpty())
    }

    @Test
    fun `full mode keeps no etag`() = runBlocking {
        server.enqueue(page(billJson("b1")))
        repository.refresh(SyncMode.FULL)
        assertNull(dao.states[ShareBillRepository.ENDPOINT_KEY]!!.etag)
        assertNull(server.takeRequest().getHeader("If-None-Match"))
    }

    @Test
    fun `create sends the idempotency key and body, reads Server-Timing and replay header`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(billJson("b1"))
                .setHeader("Server-Timing", "app;dur=42.5").setHeader("Idempotent-Replayed", "true"),
        )
        val request = CreateShareBillRequest("Lẩu", 600000, ShareBillSplit.Equal(listOf("u2", "u3"), includeMe = false), "t1")
        val created = repository.create(request, "key-1")

        val recorded = server.takeRequest()
        assertEquals("key-1", recorded.getHeader("Idempotency-Key"))
        val body = JSONObject(recorded.body.readUtf8())
        assertEquals("equal", body.getString("splitMode"))
        assertFalse(body.getBoolean("includeMe"))
        assertEquals("t1", body.getString("clientTransactionId"))
        assertEquals(42.5, created.serverTimingMs!!, 0.0)
        assertTrue(created.replayed)
        assertEquals(listOf("b1"), dao.bills.value.map { it.id })
    }

    @Test
    fun `custom request lists every share and NOT_FRIENDS exposes userIds`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"status":409,"code":"NOT_FRIENDS","userIds":["u3"]}"""))
        val request = CreateShareBillRequest("Lẩu", 100, ShareBillSplit.Custom(listOf("u1" to 60L, "u3" to 40L)), null)
        try {
            repository.create(request, "key-2")
            fail("expected 409")
        } catch (e: BackendException.Http) {
            assertEquals("NOT_FRIENDS", e.code)
            assertEquals(listOf("u3"), e.notFriendUserIds())
        }
        val body = JSONObject(server.takeRequest().body.readUtf8())
        assertEquals("custom", body.getString("splitMode"))
        assertEquals(2, body.getJSONArray("shares").length())
        assertEquals(40, body.getJSONArray("shares").getJSONObject(1).getLong("amountMinor"))
    }

    @Test
    fun `server timing parser`() {
        assertEquals(12.0, parseServerTimingApp("db;dur=3, app;dur=12")!!, 0.0)
        assertNull(parseServerTimingApp(null))
        assertNull(parseServerTimingApp("db;dur=3"))
    }
}
