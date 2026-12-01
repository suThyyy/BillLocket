package com.billlocket.app.perf

import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach

enum class FlowMetric(val label: String) {
    CALENDAR("calendar"),
    WIDGET_PHOTO("widgetPhoto"),
    MAP_PHOTOS("mapPhotos"),
    INSIGHTS_PERIOD("insightsPeriod"),
}

data class FlowEmissionSnapshot(
    val metric: FlowMetric,
    val beforeDistinct: Long,
    val afterDistinct: Long,
) {
    val suppressed: Long get() = (beforeDistinct - afterDistinct).coerceAtLeast(0L)
}

/**
 * Low-overhead atomic counters for S7 (docs/04-do-luong/21): tracks how often repository Flows re-emit
 * upstream vs. reach collectors after `distinctUntilChanged`.
 */
object PerfCounters {
    private class PairCounter {
        val before = AtomicLong(0L)
        val after = AtomicLong(0L)
    }

    private val counters: Map<FlowMetric, PairCounter> =
        FlowMetric.entries.associateWith { PairCounter() }

    fun recordBefore(metric: FlowMetric) {
        counters.getValue(metric).before.incrementAndGet()
    }

    fun recordAfter(metric: FlowMetric) {
        counters.getValue(metric).after.incrementAndGet()
    }

    fun snapshot(metric: FlowMetric): FlowEmissionSnapshot {
        val pair = counters.getValue(metric)
        return FlowEmissionSnapshot(metric, pair.before.get(), pair.after.get())
    }

    fun snapshotAll(): List<FlowEmissionSnapshot> = FlowMetric.entries.map(::snapshot)

    fun reset() {
        counters.values.forEach {
            it.before.set(0L)
            it.after.set(0L)
        }
    }
}

internal fun <T> Flow<T>.countEmissions(
    metric: FlowMetric,
    distinct: Boolean,
): Flow<T> {
    val upstream = onEach { PerfCounters.recordBefore(metric) }
    val filtered = if (distinct) upstream.distinctUntilChanged() else upstream
    return filtered.onEach { PerfCounters.recordAfter(metric) }
}
