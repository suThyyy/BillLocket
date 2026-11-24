package com.billlocket.app.perf

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Before/after switch for docs/21-PERFORMANCE-MEASUREMENT-PLAN.md.
 *
 * Release builds always run the optimized paths: nothing in `main` writes `false`, and the only UI that
 * can (PerfControlActivity) exists in the debug/benchmark source sets. Keeping the legacy path lets the
 * same APK be measured and demoed in both modes on the same dataset.
 */
object PerfFlags {
    private const val PREFS = "perf_flags"
    private const val KEY_OPTIMIZED_QUERIES = "optimized_queries"

    /** O1: `page()` filters/sorts/limits in SQL instead of loading every transaction into memory. */
    @Volatile
    var optimizedQueries: Boolean = true
        private set

    fun load(context: Context) {
        optimizedQueries = prefs(context).getBoolean(KEY_OPTIMIZED_QUERIES, true)
    }

    fun setOptimizedQueries(context: Context, enabled: Boolean) {
        optimizedQueries = enabled
        prefs(context).edit().putBoolean(KEY_OPTIMIZED_QUERIES, enabled).apply()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Last measured durations, shown by PerfControlActivity / toasts during demos. In-memory only. */
object PerfStats {
    data class Sample(val operation: String, val optimized: Boolean, val millis: Long, val rows: Int)

    private val _recent = MutableStateFlow<List<Sample>>(emptyList())
    val recent: StateFlow<List<Sample>> = _recent

    /** Optional hook (set by the perf control screen) to surface each sample, e.g. as a toast. */
    @Volatile
    var listener: ((Sample) -> Unit)? = null

    fun record(operation: String, optimized: Boolean, millis: Long, rows: Int) {
        val sample = Sample(operation, optimized, millis, rows)
        _recent.update { (listOf(sample) + it).take(MAX) }
        listener?.invoke(sample)
    }

    private const val MAX = 20
}
