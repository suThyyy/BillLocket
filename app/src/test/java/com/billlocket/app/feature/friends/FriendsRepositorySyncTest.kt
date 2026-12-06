package com.billlocket.app.feature.friends

import com.billlocket.app.data.local.dao.RemoteDao
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.data.local.entity.SyncStateEntity
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.perf.PerfFlags.SyncMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendsRepositorySyncTest {
    private val server = MockWebServer().apply { start() }
    private val dao = FakeRemoteDao()
    private val repository = FriendsRepository(FriendsApi(BackendHttp(OkHttpClient()) { server.url("/").toString() }), dao)

    @After
    fun tearDown() = server.shutdown()

    private fun friendJson(id: String, user: String, deleted: Boolean = false) =
        """{"id":"$id","status":"accepted","direction":null,"otherUser":{"userId":"u-$user","userName":"$user","displayName":"${user.uppercase()}"},""" +
            """"createdAt":"2026-12-01T00:00:00Z","respondedAt":"2026-12-02T00:00:00Z","updatedAt":"2026-12-0${id.last()}T00:00:00.123Z","deleted":$deleted}"""

    private fun page(vararg items: String, next: String? = null) =
        MockResponse()
            .setBody("""{"items":[${items.joinToString(",")}],"nextCursor":${next?.let { "\"$it\"" } ?: "null"}}""")
            .setHeader("ETag", "W/\"v1-${items.size}-42\"")
            .setHeader("X-Server-Time", "2026-12-06T08:00:00Z")

    @Test
    fun `etag mode stores the etag, then a 304 skips the database`() = runBlocking {
        server.enqueue(page(friendJson("f1", "an"), friendJson("f2", "binh")))
        val first = repository.refresh(FriendsView.FRIENDS, SyncMode.ETAG)
        assertFalse(first.notModified)
        assertEquals(2, dao.rows.value.size)
        assertEquals("W/\"v1-2-42\"", dao.states["friendships:friends"]!!.etag)
        assertNull(server.takeRequest().getHeader("If-None-Match"))

        server.enqueue(MockResponse().setResponseCode(304))
        val writesBefore = dao.writes
        val second = repository.refresh(FriendsView.FRIENDS, SyncMode.ETAG)
        assertTrue(second.notModified)
        assertEquals(0L, second.bodyBytes)
        assertEquals(writesBefore, dao.writes)
        assertEquals("W/\"v1-2-42\"", server.takeRequest().getHeader("If-None-Match"))
    }

    @Test
    fun `swr never sends If-None-Match and merges removed rows away`() = runBlocking {
        dao.states["friendships:friends"] = SyncStateEntity("friendships:friends", "W/\"old\"", null, 0)
        dao.rows.value = listOf(entity("f9", "old"))
        server.enqueue(page(friendJson("f1", "an"), friendJson("f2", "binh", deleted = true)))

        repository.refresh(FriendsView.FRIENDS, SyncMode.SWR)

        assertNull(server.takeRequest().getHeader("If-None-Match"))
        assertEquals(listOf("f1"), dao.rows.value.map { it.id })
    }

    @Test
    fun `full mode follows every page, replaces the view and keeps no etag`() = runBlocking {
        dao.rows.value = listOf(entity("f9", "old"))
        server.enqueue(page(friendJson("f1", "an"), next = "c2"))
        server.enqueue(page(friendJson("f2", "binh")))

        val report = repository.refresh(FriendsView.FRIENDS, SyncMode.FULL)

        assertEquals(2, report.pages)
        assertEquals(setOf("f1", "f2"), dao.rows.value.map { it.id }.toSet())
        assertNull(dao.states["friendships:friends"]!!.etag)
        assertEquals("2026-12-06T08:00:00Z", dao.states["friendships:friends"]!!.serverTime)
        val firstPath = server.takeRequest().path!!
        val secondPath = server.takeRequest().path!!
        assertTrue(firstPath.startsWith("/api/v1/friendships?view=friends&limit=50"))
        assertTrue(secondPath.contains("cursor=c2"))
        assertEquals(java.time.Instant.parse("2026-12-02T00:00:00.123Z").toEpochMilli(), dao.rows.value.first { it.id == "f2" }.updatedAt)
    }

    @Test
    fun `tombstones with any status are removed by id from every view`() = runBlocking {
        dao.rows.value = listOf(entity("f1", "an"), RemoteFriendshipEntity("p7", "pending", "incoming", "u-x", "x", "x", 0, null, 0))
        val rejectedTombstone = friendJson("p7", "x", deleted = true).replace("\"status\":\"accepted\"", "\"status\":\"rejected\"")
        server.enqueue(page(friendJson("f1", "an"), rejectedTombstone))

        repository.refresh(FriendsView.FRIENDS, SyncMode.ETAG)

        assertEquals(listOf("f1"), dao.rows.value.map { it.id })
    }

    @Test
    fun `iso times with Z or +00 offset parse to the same instant`() {
        assertEquals(parseIsoMillis("2026-12-06T08:00:00Z"), parseIsoMillis("2026-12-06T08:00:00+00:00"))
        assertEquals(parseIsoMillis("2026-12-06T08:00:00.5Z"), parseIsoMillis("2026-12-06T08:00:00.500+00:00"))
        assertNull(parseIsoMillis(null))
        assertNull(parseIsoMillis("garbage"))
    }

    private fun entity(id: String, user: String) = RemoteFriendshipEntity(id, "accepted", null, "u-$user", user, user, 0, null, 0)

    private class FakeRemoteDao : RemoteDao {
        val rows = MutableStateFlow<List<RemoteFriendshipEntity>>(emptyList())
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
    }
}
