package com.billlocket.app.perf

import android.os.Debug
import android.os.SystemClock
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
 */
object PerfMemory {
    suspend fun <T> measureNative(operation: String, block: suspend () -> T): T = coroutineScope {
        val base = Debug.getNativeHeapAllocatedSize()
        val peak = AtomicLong(base)
        val sampler = launch(Dispatchers.Default) {
            while (isActive) {
                peak.accumulateAndGet(Debug.getNativeHeapAllocatedSize(), ::maxOf)
                delay(5)
            }
        }
        val start = SystemClock.elapsedRealtime()
        try {
            block()
        } finally {
            sampler.cancel()
            val millis = SystemClock.elapsedRealtime() - start
            val peakMb = ((peak.accumulateAndGet(Debug.getNativeHeapAllocatedSize(), ::maxOf) - base) / (1024 * 1024)).toInt()
            Log.i("PerfCapture", "$operation ms=$millis nativePeakDeltaMb=$peakMb")
            PerfStats.record(operation, "native +$peakMb MB", millis, peakMb)
        }
    }
}
