package com.billlocket.app.network

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject

val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

fun JSONObject.toJsonBody(): RequestBody = toString().toRequestBody(JSON_MEDIA_TYPE)

class HttpResult(val code: Int, val headers: Headers, val body: ByteArray) {
    val isSuccessful: Boolean get() = code in 200..299
    fun text(): String = body.toString(Charsets.UTF_8)
    fun json(): JSONObject = JSONObject(text())
}

sealed class BackendException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** Error answer; [code] is the problem+json `code` (HOP-DONG-API §0), null when absent. */
    class Http(val status: Int, val code: String?, val problem: JSONObject?) :
        BackendException("HTTP $status ${code.orEmpty()}")

    class Network(cause: IOException) : BackendException(cause.message ?: "network", cause)
}

fun HttpResult.toHttpException(): BackendException.Http {
    val problem = runCatching { json() }.getOrNull()
    return BackendException.Http(code, problem?.optString("code")?.ifBlank { null }, problem)
}

/**
 * Runs the call asynchronously and reads the whole body on OkHttp's thread. Cancelling the coroutine
 * cancels the [Call] itself (socket closed), not just the continuation; [onCancel] lets callers count it.
 */
suspend fun Call.awaitResult(onCancel: (() -> Unit)? = null): HttpResult = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation {
        if (!isCanceled()) {
            cancel()
            onCancel?.invoke()
        }
    }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (continuation.isActive) continuation.resumeWithException(BackendException.Network(e))
        }

        override fun onResponse(call: Call, response: Response) {
            val result = try {
                response.use { HttpResult(it.code, it.headers, it.body?.bytes() ?: ByteArray(0)) }
            } catch (e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(BackendException.Network(e))
                return
            }
            if (continuation.isActive) continuation.resume(result)
        }
    })
}

/** Thin request helper over the shared [OkHttpClient]; the base URL is read per call so Settings changes apply at once. */
@Singleton
class BackendHttp(
    val client: OkHttpClient,
    private val baseUrl: () -> String,
) {
    @Inject
    constructor(client: OkHttpClient, settings: BackendSettingsStore) : this(client, settings::currentBaseUrl)

    fun url(path: String): HttpUrl = apiUrl(baseUrl(), path).toHttpUrl()

    fun request(path: String): Request.Builder = Request.Builder().url(url(path))

    fun newCall(request: Request): Call = client.newCall(request)

    suspend fun execute(request: Request, onCancel: (() -> Unit)? = null): HttpResult =
        client.newCall(request).awaitResult(onCancel)

    /** Executes and throws [BackendException.Http] for non-2xx (304 is returned, not thrown). */
    suspend fun expectSuccess(request: Request): HttpResult {
        val result = execute(request)
        if (!result.isSuccessful && result.code != 304) throw result.toHttpException()
        return result
    }
}
