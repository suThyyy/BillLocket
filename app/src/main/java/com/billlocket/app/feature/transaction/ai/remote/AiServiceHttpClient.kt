package com.billlocket.app.feature.transaction.ai.remote

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownServiceException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.json.JSONObject

sealed interface AiHttpResult {
    data class Ok(val body: String) : AiHttpResult
    data class Error(val status: Int, val code: String?) : AiHttpResult
    /** The request never got an HTTP answer. [cleartextBlocked] means Android refused plain http. */
    data class Network(val cleartextBlocked: Boolean) : AiHttpResult
}

sealed interface MultipartPart {
    val name: String

    data class Field(override val name: String, val value: String) : MultipartPart
    data class File(
        override val name: String,
        val fileName: String,
        val contentType: String,
        val bytes: ByteArray,
    ) : MultipartPart
}

fun buildMultipartBody(boundary: String, parts: List<MultipartPart>): ByteArray {
    val output = ByteArrayOutputStream()
    fun write(text: String) = output.write(text.toByteArray(Charsets.UTF_8))
    for (part in parts) {
        write("--$boundary\r\n")
        when (part) {
            is MultipartPart.Field -> {
                write("Content-Disposition: form-data; name=\"${part.name}\"\r\n")
                write("Content-Type: text/plain; charset=UTF-8\r\n\r\n")
                write(part.value)
            }
            is MultipartPart.File -> {
                write("Content-Disposition: form-data; name=\"${part.name}\"; filename=\"${part.fileName}\"\r\n")
                write("Content-Type: ${part.contentType}\r\n\r\n")
                output.write(part.bytes)
            }
        }
        write("\r\n")
    }
    write("--$boundary--\r\n")
    return output.toByteArray()
}

/** Minimal JSON-over-HTTP client for the AI service, on HttpURLConnection to avoid a new dependency. */
@Singleton
class AiServiceHttpClient @Inject constructor() {
    suspend fun get(url: String, token: String?): AiHttpResult =
        execute(url, "GET", token, contentType = null, body = null, readTimeoutMs = HEALTH_READ_TIMEOUT_MS)

    suspend fun postMultipart(url: String, token: String, parts: List<MultipartPart>): AiHttpResult {
        val boundary = "BillLocket-${UUID.randomUUID()}"
        return execute(
            url,
            "POST",
            token,
            contentType = "multipart/form-data; boundary=$boundary",
            body = buildMultipartBody(boundary, parts),
            readTimeoutMs = ANALYSIS_READ_TIMEOUT_MS,
        )
    }

    suspend fun postJson(url: String, token: String, json: String): AiHttpResult = execute(
        url,
        "POST",
        token,
        contentType = "application/json; charset=UTF-8",
        body = json.toByteArray(Charsets.UTF_8),
        readTimeoutMs = TEXT_READ_TIMEOUT_MS,
    )

    private suspend fun execute(
        url: String,
        method: String,
        token: String?,
        contentType: String?,
        body: ByteArray?,
        readTimeoutMs: Int,
    ): AiHttpResult = runInterruptible(Dispatchers.IO) {
        val connection = try {
            URL(url).openConnection() as HttpURLConnection
        } catch (_: Exception) {
            return@runInterruptible AiHttpResult.Network(cleartextBlocked = false)
        }
        try {
            connection.requestMethod = method
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = readTimeoutMs
            connection.useCaches = false
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("X-Request-Id", UUID.randomUUID().toString())
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", contentType)
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val status = connection.responseCode
            val text = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.use { it.readBounded(MAX_RESPONSE_BYTES) }
                .orEmpty()
            if (status in 200..299) {
                AiHttpResult.Ok(text)
            } else {
                AiHttpResult.Error(status, runCatching { JSONObject(text).optString("error").ifBlank { null } }.getOrNull())
            }
        } catch (exception: UnknownServiceException) {
            AiHttpResult.Network(cleartextBlocked = exception.message.orEmpty().contains("CLEARTEXT", ignoreCase = true))
        } catch (_: IOException) {
            AiHttpResult.Network(cleartextBlocked = false)
        } catch (_: SecurityException) {
            AiHttpResult.Network(cleartextBlocked = false)
        } finally {
            connection.disconnect()
        }
    }

    private fun InputStream.readBounded(limit: Int): String {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(8 * 1024)
        while (buffer.size() < limit) {
            val read = read(chunk)
            if (read < 0) break
            buffer.write(chunk, 0, minOf(read, limit - buffer.size()))
        }
        return buffer.toString(Charsets.UTF_8.name())
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 5_000
        const val HEALTH_READ_TIMEOUT_MS = 10_000
        // The service waits up to 30 s for a model slot and 60 s for the model itself.
        const val ANALYSIS_READ_TIMEOUT_MS = 100_000
        // A sentence is answered in about a second; the user is waiting with the editor open.
        const val TEXT_READ_TIMEOUT_MS = 15_000
        const val MAX_RESPONSE_BYTES = 512 * 1024
    }
}
