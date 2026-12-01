package com.billlocket.app.domain.usecase

import android.util.Log
import com.billlocket.app.di.ApplicationScope
import com.billlocket.app.domain.port.WidgetUpdatePort
import com.billlocket.app.perf.PerfFlags
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Singleton
class WidgetRefreshScheduler @Inject constructor(
    private val widget: WidgetUpdatePort,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val lock = Any()
    private var job: Job? = null
    private var inFlight = false
    private var dirty = false
    private var debounceMs: Long = DEFAULT_DEBOUNCE_MS

    internal constructor(
        widget: WidgetUpdatePort,
        scope: CoroutineScope,
        debounceMs: Long,
    ) : this(widget, scope) {
        this.debounceMs = debounceMs
    }

    suspend fun requestRefresh() {
        if (!PerfFlags.saveOptimized) {
            widget.requestRefresh()
            return
        }
        scheduleBackground()
    }

    private fun scheduleBackground() {
        synchronized(lock) {
            if (inFlight) {
                dirty = true
                return
            }
            job?.cancel()
            job = scope.launch { runDebounced() }
        }
    }

    private suspend fun runDebounced() {
        val self = currentCoroutineContext()[Job]
        while (true) {
            if (debounceMs > 0L) delay(debounceMs)
            val acquired = synchronized(lock) {
                if (job !== self || self?.isActive != true) {
                    false
                } else {
                    inFlight = true
                    dirty = false
                    true
                }
            }
            if (!acquired) return
            var rerun = false
            try {
                widget.requestRefresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                runCatching { Log.w(LOG_TAG, "Background widget refresh failed", error) }
            } finally {
                rerun = synchronized(lock) {
                    inFlight = false
                    if (dirty && job === self && self?.isActive == true) {
                        dirty = false
                        true
                    } else {
                        if (job === self) job = null
                        false
                    }
                }
            }
            if (!rerun) return
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 300L
    }
}

@Singleton
class BudgetThresholdScheduler @Inject constructor(
    private val evaluateBudgetThresholds: EvaluateBudgetThresholds,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val lock = Any()
    private val pendingMonths = linkedSetOf<Long>()
    private var job: Job? = null
    private var inFlight = false
    private var debounceMs: Long = DEFAULT_DEBOUNCE_MS

    internal constructor(
        evaluateBudgetThresholds: EvaluateBudgetThresholds,
        scope: CoroutineScope,
        debounceMs: Long,
    ) : this(evaluateBudgetThresholds, scope) {
        this.debounceMs = debounceMs
    }

    suspend fun schedule(monthStartEpochDay: Long) {
        if (!PerfFlags.saveOptimized) {
            evaluateBudgetThresholds(monthStartEpochDay)
            return
        }
        synchronized(lock) {
            pendingMonths += monthStartEpochDay
            if (inFlight) return
            job?.cancel()
            job = scope.launch { runDebounced() }
        }
    }

    private suspend fun runDebounced() {
        val self = currentCoroutineContext()[Job]
        while (true) {
            if (debounceMs > 0L) delay(debounceMs)
            val monthsToEvaluate = synchronized(lock) {
                if (job !== self || self?.isActive != true || pendingMonths.isEmpty()) {
                    if (job === self) job = null
                    emptyList()
                } else {
                    inFlight = true
                    val batch = pendingMonths.toList()
                    pendingMonths.clear()
                    batch
                }
            }
            if (monthsToEvaluate.isEmpty()) return
            var rerun = false
            try {
                monthsToEvaluate.forEach { monthStart ->
                    try {
                        evaluateBudgetThresholds(monthStart)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Throwable) {
                        runCatching { Log.w(LOG_TAG, "Background budget threshold evaluation failed", error) }
                    }
                }
            } finally {
                rerun = synchronized(lock) {
                    inFlight = false
                    if (pendingMonths.isNotEmpty() && job === self && self?.isActive == true) {
                        true
                    } else {
                        if (job === self) job = null
                        false
                    }
                }
            }
            if (!rerun) return
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 300L
    }
}

private const val LOG_TAG = "BillLocket"
