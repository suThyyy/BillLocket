package com.billlocket.app.network

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

internal const val HEADER_AUTHORIZATION = "Authorization"

internal fun Request.bearerToken(): String? =
    header(HEADER_AUTHORIZATION)?.takeIf { it.startsWith("Bearer ") }?.removePrefix("Bearer ")

internal fun Request.withBearer(token: String): Request =
    newBuilder().header(HEADER_AUTHORIZATION, "Bearer $token").build()

/** Adds the stored access token, except for the anonymous auth endpoints. */
class AuthInterceptor(private val tokens: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(HEADER_AUTHORIZATION) != null || isAnonymous(request)) return chain.proceed(request)
        val token = tokens.accessToken() ?: return chain.proceed(request)
        return chain.proceed(request.withBearer(token))
    }

    private fun isAnonymous(request: Request): Boolean {
        val path = request.url.encodedPath
        return ANONYMOUS_SUFFIXES.any(path::endsWith)
    }

    private companion object {
        val ANONYMOUS_SUFFIXES = listOf("/auth/login", "/auth/register", "/auth/refresh")
    }
}
