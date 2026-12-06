package com.billlocket.app.network

import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import org.json.JSONObject

sealed interface RefreshOutcome {
    data class Success(val tokens: AuthTokens) : RefreshOutcome
    /** The server answered and refused the refresh token: the session is over. */
    data object Rejected : RefreshOutcome
    /** No usable answer (offline, timeout, 5xx): keep the session and let the caller fail. */
    data object Unavailable : RefreshOutcome
}

fun interface TokenRefresher {
    fun refresh(refreshToken: String): RefreshOutcome
}

fun interface SessionInvalidator {
    fun onSessionExpired()
}

/**
 * Refresh tokens are single-use: reusing an old one revokes the whole family (HOP-DONG-API §1), so all
 * 401s are serialized behind one Mutex and only the first caller whose token is still current refreshes.
 */
class TokenAuthenticator(
    private val tokens: TokenStore,
    private val refresher: TokenRefresher,
    private val invalidator: SessionInvalidator,
) : Authenticator {
    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        val failedToken = response.request.bearerToken() ?: return null
        if (response.priorResponseCount() >= MAX_RETRIES) return null
        return runBlocking {
            mutex.withLock {
                val current = tokens.accessToken() ?: return@withLock null
                if (current != failedToken) return@withLock response.request.withBearer(current)
                val refreshToken = tokens.refreshToken() ?: return@withLock null
                when (val outcome = refresher.refresh(refreshToken)) {
                    is RefreshOutcome.Success -> {
                        tokens.save(outcome.tokens)
                        response.request.withBearer(outcome.tokens.accessToken)
                    }
                    RefreshOutcome.Rejected -> {
                        invalidator.onSessionExpired()
                        null
                    }
                    RefreshOutcome.Unavailable -> null
                }
            }
        }
    }

    private fun Response.priorResponseCount(): Int {
        var count = 0
        var prior = priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private companion object {
        const val MAX_RETRIES = 2
    }
}

/** Calls `/auth/refresh` on a client without [TokenAuthenticator] so a failed refresh cannot recurse. */
class HttpTokenRefresher(
    private val client: OkHttpClient,
    private val baseUrl: () -> String,
) : TokenRefresher {
    override fun refresh(refreshToken: String): RefreshOutcome {
        val body = JSONObject().put("refreshToken", refreshToken).toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder().url(apiUrl(baseUrl(), "auth/refresh")).post(body).build()
        return try {
            client.newCall(request).execute().use { response ->
                when {
                    response.isSuccessful -> runCatching { RefreshOutcome.Success(parseAuthTokens(response.body!!.string())) }
                        .getOrElse { RefreshOutcome.Unavailable }
                    response.code in 400..499 -> RefreshOutcome.Rejected
                    else -> RefreshOutcome.Unavailable
                }
            }
        } catch (_: IOException) {
            RefreshOutcome.Unavailable
        }
    }
}
