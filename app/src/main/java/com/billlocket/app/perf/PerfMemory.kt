package com.billlocket.app.perf

import android.os.Debug
import android.util.Log
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Duration and native-heap peak of one operation (Bitmap pixels live in the native heap since
 * Android 8). Sampled every 5 ms, so very short spikes can be missed. Logcat tag `PerfCapture`.
 * On the JVM (unit tests) android.os.Debug is a stub, so the block simply runs unmeasured.
 */
object PerfMemory {
    suspend fun <T> measureNative(operation: String, block: suspend () -> T): T {
        val base = runCatching { Debug.getNativeHeapAllocatedSize() }.getOrNull() ?: return block()
        return coroutineScope {
            val peak = AtomicLong(base)
            val sampler = launch(Dispatchers.Default) {
                while (isActive) {
                    peak.accumulateAndGet(Debug.getNativeHeapAllocatedSize(), ::maxOf)
                    delay(5)
                }
            }
            val start = System.nanoTime()
            try {
                block()
            } finally {
                sampler.cancel()
                val millis = (System.nanoTime() - start) / 1_000_000
                val peakMb = ((peak.accumulateAndGet(Debug.getNativeHeapAllocatedSize(), ::maxOf) - base) / (1024 * 1024)).toInt()
                Log.i("PerfCapture", "$operation ms=$millis nativePeakDeltaMb=$peakMb")
                PerfStats.record(operation, "native +$peakMb MB", millis, peakMb)
            }
        }
    }
}
