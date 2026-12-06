package com.billlocket.app.perf

import android.content.Context
import com.billlocket.app.di.PerfNetworkInterceptors
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.buffer

/** Simulated slow network for demos/measurements (debug/benchmark/before only). Off by default. */
data class NetworkThrottleConfig(
    val enabled: Boolean = false,
    val rttMs: Long = 200,
    val downKbps: Long = 3_000,
    val upKbps: Long = 1_500,
) {
    companion object {
        val PRESET_3G = NetworkThrottleConfig(enabled = true, rttMs = 200, downKbps = 3_000, upKbps = 1_500)
    }
}

object NetworkThrottle {
    private const val PREFS = "perf_flags"
    private const val KEY_ENABLED = "net_throttle_enabled"
    private const val KEY_RTT = "net_throttle_rtt_ms"
    private const val KEY_DOWN = "net_throttle_down_kbps"
    private const val KEY_UP = "net_throttle_up_kbps"

    @Volatile
    var config: NetworkThrottleConfig = NetworkThrottleConfig()
        private set

    @Volatile
    private var loaded = false

    fun load(context: Context): NetworkThrottleConfig {
        if (!loaded) {
            val p = prefs(context)
            val d = NetworkThrottleConfig()
            config = NetworkThrottleConfig(
                enabled = p.getBoolean(KEY_ENABLED, d.enabled),
                rttMs = p.getLong(KEY_RTT, d.rttMs),
                downKbps = p.getLong(KEY_DOWN, d.downKbps),
                upKbps = p.getLong(KEY_UP, d.upKbps),
            )
            loaded = true
        }
        return config
    }

    fun set(context: Context, value: NetworkThrottleConfig) {
        val sane = value.copy(rttMs = value.rttMs.coerceIn(0, 10_000), downKbps = value.downKbps.coerceIn(8, 1_000_000), upKbps = value.upKbps.coerceIn(8, 1_000_000))
        config = sane
        loaded = true
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, sane.enabled)
            .putLong(KEY_RTT, sane.rttMs)
            .putLong(KEY_DOWN, sane.downKbps)
            .putLong(KEY_UP, sane.upKbps)
            .apply()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/**
 * Network interceptor: waits one RTT plus the upload time of the request body before sending, then
 * releases the response body at [NetworkThrottleConfig.downKbps]. Sleeps in short slices so an OkHttp
 * `Call.cancel()` (N6) still ends the call promptly.
 */
class NetworkThrottleInterceptor(private val config: () -> NetworkThrottleConfig) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val c = config()
        if (!c.enabled) return chain.proceed(chain.request())
        val call = chain.call()
        val uploadBytes = chain.request().body?.contentLength()?.coerceAtLeast(0) ?: 0
        pause(c.rttMs + bytesToMillis(uploadBytes, c.upKbps)) { call.isCanceled() }
        val response = chain.proceed(chain.request())
        val body = response.body ?: return response
        return response.newBuilder().body(ThrottledBody(body, c.downKbps) { call.isCanceled() }).build()
    }

    private class ThrottledBody(private val delegate: ResponseBody, private val kbps: Long, private val canceled: () -> Boolean) : ResponseBody() {
        private val source = object : ForwardingSource(delegate.source()) {
            override fun read(sink: Buffer, byteCount: Long): Long {
                val read = super.read(sink, minOf(byteCount, CHUNK_BYTES))
                if (read > 0) pause(bytesToMillis(read, kbps), canceled)
                return read
            }
        }.buffer()

        override fun contentType() = delegate.contentType()
        override fun contentLength() = delegate.contentLength()
        override fun source() = source
        override fun close() = delegate.close()
    }

    private companion object {
        const val CHUNK_BYTES = 8L * 1024
        const val SLICE_MS = 20L

        fun bytesToMillis(bytes: Long, kbps: Long): Long = if (kbps <= 0) 0 else bytes * 8 / kbps

        fun pause(millis: Long, canceled: () -> Boolean) {
            var left = millis
            while (left > 0) {
                if (canceled()) throw IOException("Canceled")
                val slice = minOf(left, SLICE_MS)
                try {
                    Thread.sleep(slice)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw IOException("Interrupted", e)
                }
                left -= slice
            }
            if (canceled()) throw IOException("Canceled")
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkPerfModule {
    @Provides
    @IntoSet
    @PerfNetworkInterceptors
    fun provideThrottle(@ApplicationContext context: Context): Interceptor {
        NetworkThrottle.load(context)
        return NetworkThrottleInterceptor { NetworkThrottle.config }
    }
}
