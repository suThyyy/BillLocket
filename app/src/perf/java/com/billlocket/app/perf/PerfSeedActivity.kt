package com.billlocket.app.perf

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.billlocket.app.data.local.BillLocketDatabase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PerfEntryPoint {
    fun database(): BillLocketDatabase
}

/**
 * Seeds the perf dataset into the app's real database. Registered only in the `benchmark` build type.
 *
 * ```
 * adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity \
 *     --ei count 10000 --el seed 42 --ez confirmWipe true [--ez force true]
 * ```
 * Shows `PERF_SEED_DONE ...` when finished (Macrobenchmark waits for that text).
 * Re-running with the same parameters is a no-op, so it is cheap to call before every benchmark class.
 */
class PerfSeedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val label = TextView(this).apply {
            textSize = 18f
            setPadding(48, 160, 48, 48)
            text = "PERF_SEED_RUNNING"
        }
        setContentView(label)

        if (!intent.getBooleanExtra(EXTRA_CONFIRM_WIPE, false)) {
            label.text = "PERF_SEED_ERROR: pass --ez $EXTRA_CONFIRM_WIPE true (this deletes ALL transactions)"
            return
        }
        val spec = PerfSeedSpec(
            count = intent.getIntExtra(EXTRA_COUNT, 10_000),
            seed = intent.getLongExtra(EXTRA_SEED, 42L),
            months = intent.getIntExtra(EXTRA_MONTHS, PerfSeedSpec.defaultMonths(intent.getIntExtra(EXTRA_COUNT, 10_000))),
        )
        val force = intent.getBooleanExtra(EXTRA_FORCE, false)

        lifecycleScope.launch {
            val message = runCatching {
                withContext(Dispatchers.IO) { ensureSeeded(applicationContext, spec, force) { done -> runOnUiThread { label.text = "PERF_SEED_RUNNING $done/${spec.count}" } } }
            }.fold(
                onSuccess = { "PERF_SEED_DONE count=${it.transactions} images=${it.images} ms=${it.elapsedMillis} skipped=${it.skipped}" },
                onFailure = { "PERF_SEED_ERROR: ${it.message}".also { _ -> Log.e(TAG, "seed failed", it) } },
            )
            Log.i(TAG, message)
            label.text = message
        }
    }

    companion object {
        private const val TAG = "PerfSeed"
        const val EXTRA_COUNT = "count"
        const val EXTRA_SEED = "seed"
        const val EXTRA_MONTHS = "months"
        const val EXTRA_FORCE = "force"
        const val EXTRA_CONFIRM_WIPE = "confirmWipe"
        private const val PREFS = "perf_seed"
        private const val KEY_MARKER = "marker"

        fun ensureSeeded(context: Context, spec: PerfSeedSpec, force: Boolean, onProgress: (Int) -> Unit): PerfSeedResult {
            val database = EntryPointAccessors.fromApplication(context, PerfEntryPoint::class.java).database()
            val db = database.openHelper.writableDatabase
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val existing = db.query("SELECT COUNT(*) FROM transactions WHERE deleted_at IS NULL").use { if (it.moveToFirst()) it.getInt(0) else -1 }
            if (!force && prefs.getString(KEY_MARKER, null) == spec.markerKey && existing == spec.count) {
                return PerfSeedResult(existing, -1, 0, skipped = true)
            }
            prefs.edit().remove(KEY_MARKER).commit()
            val result = PerfDatasetGenerator(context.filesDir).seed(db, spec, onProgress)
            db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            // No ANALYZE on purpose: real users never get sqlite_stat1, so the planner must behave as in the field.
            // Fresh dataset => thumbnails must be decoded again; keep runs comparable.
            File(context.cacheDir, "image_cache").deleteRecursively()
            prefs.edit().putString(KEY_MARKER, spec.markerKey).commit()
            return result
        }
    }
}
