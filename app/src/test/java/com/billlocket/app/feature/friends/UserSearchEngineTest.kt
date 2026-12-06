package com.billlocket.app.feature.friends

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UserSearchEngineTest {
    private val users = listOf("nga", "ngoc", "nguyen_a", "nguyen_b", "nguyet", "thao").map {
        UserSearchItem(userId = "id-$it", userName = it, displayName = it)
    }

    /** Fake server: prefix match, `complete` when fewer than [limit] results, configurable latency per query. */
    private inner class FakeServer(private val limit: Int = 20, private val latency: (String) -> Long = { 100 }) {
        val requests = mutableListOf<Pair<String, Boolean>>()
        val cancelled = mutableListOf<String>()

        val call: UserSearchCall = { query, legacy, onCancel ->
            requests += query to legacy
            try {
                delay(latency(query))
            } catch (e: CancellationException) {
                cancelled += query
                onCancel()
                throw e
            }
            val matches = users.filter { it.userName.startsWith(query) }
            UserSearchResult(query, matches.take(limit), complete = matches.size < limit)
        }
    }

    private fun TestScope.engine(optimized: Boolean, server: FakeServer) =
        UserSearchEngine(backgroundScope, optimized, server.call, now = { testScheduler.currentTime })

    /** backgroundScope work is not drained by advanceUntilIdle, so move the virtual clock explicitly. */
    private fun TestScope.settle() {
        advanceTimeBy(10_000)
        runCurrent()
    }

    private suspend fun TestScope.type(engine: UserSearchEngine, text: String, gapMs: Long) {
        for (end in 1..text.length) {
            engine.onQueryChanged(text.substring(0, end))
            advanceTimeBy(gapMs)
        }
    }

    @Test
    fun `optimized - fast typing sends one request for the final query`() = runTest {
        val server = FakeServer()
        val engine = engine(optimized = true, server)
        runCurrent()
        type(engine, "nguyen", gapMs = 80)
        settle()

        assertEquals(listOf("nguyen" to false), server.requests)
        assertEquals(listOf("nguyen_a", "nguyen_b"), engine.state.value.items.map { it.userName })
        assertEquals(1, engine.state.value.stats.sent)
        assertEquals(0, engine.state.value.stats.outOfOrder)
        assertFalse(engine.state.value.loading)
    }

    @Test
    fun `optimized - a newer query cancels the in-flight call`() = runTest {
        val server = FakeServer(latency = { 1_000 })
        val engine = engine(optimized = true, server)
        runCurrent()
        engine.onQueryChanged("ng")
        advanceTimeBy(500)
        engine.onQueryChanged("th")
        settle()

        assertEquals(listOf("ng", "th"), server.requests.map { it.first })
        assertEquals(listOf("ng"), server.cancelled)
        assertEquals(1, engine.state.value.stats.cancelled)
        assertEquals(listOf("thao"), engine.state.value.items.map { it.userName })
        assertEquals("th", engine.state.value.shownQuery)
    }

    @Test
    fun `optimized - extending a complete prefix is answered from memory`() = runTest {
        val server = FakeServer()
        val engine = engine(optimized = true, server)
        runCurrent()
        engine.onQueryChanged("ng")
        settle()
        engine.onQueryChanged("ngu")
        settle()
        engine.onQueryChanged("nguyet")
        settle()

        assertEquals(listOf("ng"), server.requests.map { it.first })
        assertEquals(listOf("nguyet"), engine.state.value.items.map { it.userName })
        assertEquals(2, engine.state.value.stats.cacheHits)
    }

    @Test
    fun `optimized - an incomplete prefix still goes to the network`() = runTest {
        val server = FakeServer(limit = 2)
        val engine = engine(optimized = true, server)
        runCurrent()
        engine.onQueryChanged("ng")
        settle()
        engine.onQueryChanged("ngu")
        settle()

        assertEquals(listOf("ng", "ngu"), server.requests.map { it.first })
        assertEquals(0, engine.state.value.stats.cacheHits)
    }

    @Test
    fun `legacy - one request per keystroke and a slow old answer overwrites the newer one`() = runTest {
        // Shorter (broader) queries are slower, as with LIKE '%q%' on the server.
        val server = FakeServer(latency = { q -> if (q == "ng") 900 else 100 })
        val engine = engine(optimized = false, server)
        engine.onQueryChanged("n")
        engine.onQueryChanged("ng")
        advanceTimeBy(50)
        engine.onQueryChanged("ngu")
        settle()

        assertEquals(listOf("ng" to true, "ngu" to true), server.requests)
        assertEquals(2, engine.state.value.stats.sent)
        assertEquals(0, engine.state.value.stats.cancelled)
        assertEquals(1, engine.state.value.stats.outOfOrder)
        assertEquals("ngu", engine.state.value.query)
        assertEquals("ng", engine.state.value.shownQuery)
        assertEquals(5, engine.state.value.items.size)
    }

    @Test
    fun `legacy - answers arriving in order are not counted as out of order`() = runTest {
        val server = FakeServer(latency = { 100 })
        val engine = engine(optimized = false, server)
        type(engine, "nguy", gapMs = 10)
        settle()

        assertEquals(3, engine.state.value.stats.sent)
        assertEquals(0, engine.state.value.stats.outOfOrder)
        assertEquals("nguy", engine.state.value.shownQuery)
        assertFalse(engine.state.value.loading)
    }
}
