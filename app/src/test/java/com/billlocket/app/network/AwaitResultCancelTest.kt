package com.billlocket.app.network

import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AwaitResultCancelTest {
    @Test
    fun `cancelling the coroutine cancels the OkHttp call`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("{}").setHeadersDelay(5, TimeUnit.SECONDS))
        server.start()
        try {
            val call = OkHttpClient().newCall(Request.Builder().url(server.url("/api/v1/users/search?q=ng")).build())
            val cancelled = AtomicInteger()
            val job = async(Dispatchers.IO) { call.awaitResult { cancelled.incrementAndGet() } }
            delay(200)
            job.cancel()
            assertTrue(call.isCanceled())
            assertEquals(1, cancelled.get())
        } finally {
            server.shutdown()
        }
    }
}
