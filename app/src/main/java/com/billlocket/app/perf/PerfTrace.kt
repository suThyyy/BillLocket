package com.billlocket.app.perf

import androidx.tracing.trace
import androidx.tracing.traceAsync
import java.util.concurrent.atomic.AtomicInteger

/**
 * Trace sections read by Macrobenchmark `TraceSectionMetric` and visible in Perfetto
 * (docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md). Near-zero cost when tracing is off.
 *
 * - [suspending]: whole suspend operation incl. Room I/O; emitted as an *async* slice because the
 *   coroutine may resume on another thread.
 * - [blocking]: CPU-only work on one thread (mapping/filtering/grouping); a normal slice.
 */
object PerfTrace {
    @PublishedApi internal val cookies = AtomicInteger()

    suspend inline fun <T> suspending(name: String, crossinline block: suspend () -> T): T =
        traceAsync(name, cookies.incrementAndGet()) { block() }

    inline fun <T> blocking(name: String, crossinline block: () -> T): T = trace(name) { block() }

    const val APP_ON_CREATE = "perf.app.onCreate"
    const val PAGE = "perf.page"
    const val PAGE_PROCESS = "perf.page.process"
    const val CALENDAR_PROCESS = "perf.calendar.process"
    const val MAP_PROCESS = "perf.map.process"
    const val WIDGET_PHOTO_PROCESS = "perf.widgetPhoto.process"
    const val WIDGET_CANDIDATES = "perf.widgetCandidates"
    const val PERIOD = "perf.period"
    const val SAVE = "perf.save"
}
