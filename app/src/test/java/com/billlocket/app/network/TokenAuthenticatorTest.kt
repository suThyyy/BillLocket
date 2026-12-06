package com.billlocket.app.network

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TokenAuthenticatorTest {
    private val server = MockWebServer()
    private val refreshCalls = AtomicInteger()
    private val expiredArrivals = CountDownLatch(PARALLEL)
    private var refreshResponse: () -> MockResponse = {
        MockResponse().setBody("""{"accessToken":"a2","tokenType":"Bearer","expiresAt":"2026-12-06T10:00:00Z","refreshToken":"r2"}""")
    }

    @Before
    fun setUp() {
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/api/v1/auth/refresh" -> {
                    refreshCalls.incrementAndGet()
                    assertTrue(request.body.readUtf8().contains("\"r1\""))
                    refreshResponse()
                }
                else -> if (request.getHeader("Authorization") == "Bearer a2") {
                    MockResponse().setBody("{}")
                } else {
                    // Hold every stale request until all of them have arrived, so all 20 really get 401 together.
                    expiredArrivals.countDown()
                    expiredArrivals.await(10, TimeUnit.SECONDS)
                    MockResponse().setResponseCode(401)
                }
            }
        }
        server.start()
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `20 parallel 401s trigger exactly one refresh and every request retries with the new token`() {
        val tokens = InMemoryTokenStore(AuthTokens("a1", "r1"))
        val invalidations = AtomicInteger()
        val client = client(tokens) { invalidations.incrementAndGet() }

        val codes = runParallel { client.newCall(Request.Builder().url(server.url("/api/v1/users/me")).build()).execute().use { it.code } }

        assertEquals(List(PARALLEL) { 200 }, codes)
        assertEquals(1, refreshCalls.get())
        assertEquals(0, invalidations.get())
        assertEquals("a2", tokens.accessToken())
        assertEquals("r2", tokens.refreshToken())
    }

    @Test
    fun `rejected refresh signs out once and no request is retried`() {
        refreshResponse = { MockResponse().setResponseCode(401) }
        val tokens = InMemoryTokenStore(AuthTokens("a1", "r1"))
        val invalidations = AtomicInteger()
        val client = client(tokens) {
            invalidations.incrementAndGet()
            tokens.clear()
        }

        val codes = runParallel { client.newCall(Request.Builder().url(server.url("/api/v1/users/me")).build()).execute().use { it.code } }

        assertEquals(List(PARALLEL) { 401 }, codes)
        assertEquals(1, refreshCalls.get())
        assertEquals(1, invalidations.get())
        assertNull(tokens.accessToken())
    }

    @Test
    fun `auth endpoints never carry a bearer token`() {
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse().setBody(request.getHeader("Authorization") ?: "none")
        }
        val client = client(InMemoryTokenStore(AuthTokens("a1", "r1"))) {}
        val login = client.newCall(Request.Builder().url(server.url("/api/v1/auth/login")).build()).execute().use { it.body!!.string() }
        val me = client.newCall(Request.Builder().url(server.url("/api/v1/users/me")).build()).execute().use { it.body!!.string() }
        assertEquals("none", login)
        assertEquals("Bearer a1", me)
    }

    private fun client(tokens: TokenStore, onExpired: () -> Unit): OkHttpClient {
        val dispatcher = Dispatcher().apply {
            maxRequests = PARALLEL * 2
            maxRequestsPerHost = PARALLEL * 2
        }
        val base = OkHttpClient.Builder().dispatcher(dispatcher).build()
        return base.newBuilder()
            .addInterceptor(AuthInterceptor(tokens))
            .authenticator(TokenAuthenticator(tokens, HttpTokenRefresher(base) { server.url("/").toString() }, SessionInvalidator(onExpired)))
            .build()
    }

    private fun <T> runParallel(block: () -> T): List<T> {
        val pool = Executors.newFixedThreadPool(PARALLEL)
        try {
            val start = CountDownLatch(1)
            val futures = List(PARALLEL) { pool.submit<T> { start.await(); block() } }
            start.countDown()
            return futures.map { it.get(30, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
    }

    private companion object {
        const val PARALLEL = 20
    }
}
