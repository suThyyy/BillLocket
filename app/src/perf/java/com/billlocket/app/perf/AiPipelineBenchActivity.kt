package com.billlocket.app.perf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.lifecycleScope
import com.billlocket.app.feature.transaction.ai.remote.ReceiptImagePreparer
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Repeatable N1 image pipeline benchmark (debug/benchmark only).
 *
 * Runs [ReceiptImagePreparer.prepare] in CŨ and MỚI (JPEG/WebP) modes across all images in a folder
 * and writes CSV metrics to `<externalFilesDir>/perf/n1_prepare_upload.csv` + logcat tag `PerfN1`.
 *
 * ```
 * adb shell am start -W -n com.billlocket.app/.perf.AiPipelineBenchActivity \
 *     --es inputDir /sdcard/Android/data/com.billlocket.app/files/n1-input \
 *     --ei iterations 10 --ei quality 85 --es modes old,new_jpeg,new_webp
 * ```
 */
class AiPipelineBenchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val label = TextView(this).apply {
            textSize = 16f
            setPadding(48, 160, 48, 48)
            text = "PERF_N1_RUNNING"
        }
        setContentView(label)

        val requestedDir = intent.getStringExtra(EXTRA_INPUT_DIR)
        val iterations = intent.getIntExtra(EXTRA_ITERATIONS, DEFAULT_ITERATIONS).coerceIn(1, 100)
        val quality = intent.getIntExtra(EXTRA_QUALITY, PerfFlags.DEFAULT_AI_IMAGE_QUALITY).coerceIn(50, 100)
        val modes = (intent.getStringExtra(EXTRA_MODES) ?: DEFAULT_MODES)
            .split(',')
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
        val synthetic = intent.getBooleanExtra(EXTRA_SYNTHETIC, false)

        lifecycleScope.launch {
            val summary = runCatching {
                withContext(Dispatchers.IO) {
                    runBenchmark(requestedDir, iterations, quality, modes, synthetic) { progress ->
                        runOnUiThread { label.text = progress }
                    }
                }
            }.fold(
                onSuccess = { it },
                onFailure = { error ->
                    Log.e(TAG, "N1 benchmark failed", error)
                    "PERF_N1_ERROR: ${error.message}"
                },
            )
            Log.i(TAG, summary)
            label.text = summary
        }
    }

    private suspend fun runBenchmark(
        requestedDir: String?,
        iterations: Int,
        quality: Int,
        modes: List<String>,
        synthetic: Boolean,
        onProgress: (String) -> Unit,
    ): String {
        val images = resolveInputImages(requestedDir, synthetic)
        if (images.isEmpty()) {
            val appInputDir = File(getExternalFilesDir(null), DEFAULT_APP_INPUT_SUBDIR).absolutePath
            return "PERF_N1_ERROR: no images found in ${requestedDir ?: DEFAULT_DOWNLOAD_DIR} or $appInputDir (or pass --ez synthetic true)"
        }

        val preparer = ReceiptImagePreparer(applicationContext)
        val rows = mutableListOf(CSV_HEADER)
        val byModeMs = LinkedHashMap<String, MutableList<Long>>()
        val byModeBytes = LinkedHashMap<String, MutableList<Int>>()
        val byModePeakKb = LinkedHashMap<String, MutableList<Long>>()

        var done = 0
        val totalRuns = images.size * modes.size * iterations
        for (mode in modes) {
            val (optimized, useWebp) = when (mode) {
                "old", "legacy" -> false to false
                "new_webp", "webp" -> true to true
                else -> true to false
            }
            // Warm-up run per mode (not recorded) so JIT / decoder init does not skew iteration 1.
            preparer.prepare(Uri.fromFile(images.first()).toString(), optimized = optimized, useWebp = useWebp, quality = quality)
            for (file in images) {
                val uri = Uri.fromFile(file).toString()
                for (iter in 1..iterations) {
                    val prepared = preparer.prepare(uri, optimized = optimized, useWebp = useWebp, quality = quality)
                        ?: continue
                    val peakDeltaKb = prepared.nativeHeapPeakDeltaBytes / 1024
                    val csvRow = listOf(
                        file.name,
                        mode,
                        iter.toString(),
                        prepared.elapsedMs.toString(),
                        prepared.bytes.size.toString(),
                        prepared.sourceWidth.toString(),
                        prepared.sourceHeight.toString(),
                        prepared.outputWidth.toString(),
                        prepared.outputHeight.toString(),
                        prepared.sourceOpens.toString(),
                        (prepared.nativeHeapBeforeBytes / 1024).toString(),
                        peakDeltaKb.toString(),
                        (prepared.nativeHeapAfterBytes / 1024).toString(),
                    ).joinToString(",")
                    rows += csvRow
                    Log.i(TAG, csvRow)
                    byModeMs.getOrPut(mode) { mutableListOf() }.add(prepared.elapsedMs)
                    byModeBytes.getOrPut(mode) { mutableListOf() }.add(prepared.bytes.size)
                    byModePeakKb.getOrPut(mode) { mutableListOf() }.add(peakDeltaKb)
                    done++
                    if (done % 5 == 0 || done == totalRuns) {
                        onProgress("PERF_N1_RUNNING $done/$totalRuns ($mode)")
                    }
                }
            }
        }

        val outDir = File(getExternalFilesDir(null), "perf").apply { mkdirs() }
        val outFile = File(outDir, OUTPUT_FILE_NAME)
        outFile.writeText(rows.joinToString("\n"))

        val modeSummaries = modes.mapNotNull { mode ->
            val ms = byModeMs[mode]?.sorted() ?: return@mapNotNull null
            val bytes = byModeBytes[mode]?.sorted() ?: return@mapNotNull null
            val peak = byModePeakKb[mode]?.sorted() ?: return@mapNotNull null
            val medMs = ms[ms.size / 2]
            val p95Ms = ms[((ms.size - 1) * 0.95).toInt()]
            val medKb = bytes[bytes.size / 2] / 1024
            val medPeakKb = peak[peak.size / 2]
            "$mode: med=${medMs}ms p95=${p95Ms}ms size=${medKb}KB peakDelta=${medPeakKb}KB"
        }.joinToString(" | ")

        return "PERF_N1_DONE images=${images.size} iter=$iterations csv=${outFile.absolutePath}\n$modeSummaries"
    }

    private fun resolveInputImages(requestedDir: String?, synthetic: Boolean): List<File> {
        val candidates = listOfNotNull(
            requestedDir?.let(::File),
            File(DEFAULT_DOWNLOAD_DIR),
            File(getExternalFilesDir(null), DEFAULT_APP_INPUT_SUBDIR),
        )
        for (dir in candidates) {
            val found = listImages(dir)
            if (found.isNotEmpty()) return found
        }
        if (!synthetic) return emptyList()
        return createSyntheticSamples(File(cacheDir, "n1-synthetic"))
    }

    private fun listImages(dir: File): List<File> {
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase(Locale.ROOT) in IMAGE_EXTENSIONS }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    private fun createSyntheticSamples(dir: File): List<File> {
        dir.mkdirs()
        val sample = File(dir, "synthetic_4000x3000_rot90.jpg")
        if (sample.isFile && sample.length() > 0) return listOf(sample)
        val bitmap = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 72f
            }
            for (line in 0 until 32) {
                canvas.drawText("HOA DON BAN LE MON ${line + 1}   1 x 45.000 = 45.000 VND", 180f, 160f + line * 85f, paint)
            }
            FileOutputStream(sample).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
        } finally {
            bitmap.recycle()
        }
        runCatching {
            ExifInterface(sample).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                setLatLong(10.762622, 106.660172)
                saveAttributes()
            }
        }
        return listOf(sample)
    }

    companion object {
        private const val TAG = "PerfN1"
        const val EXTRA_INPUT_DIR = "inputDir"
        const val EXTRA_ITERATIONS = "iterations"
        const val EXTRA_QUALITY = "quality"
        const val EXTRA_MODES = "modes"
        const val EXTRA_SYNTHETIC = "synthetic"
        const val DEFAULT_DOWNLOAD_DIR = "/sdcard/Download/billlocket-n1"
        const val DEFAULT_APP_INPUT_SUBDIR = "n1-input"
        const val DEFAULT_ITERATIONS = 10
        const val DEFAULT_MODES = "old,new_jpeg,new_webp"
        const val OUTPUT_FILE_NAME = "n1_prepare_upload.csv"
        const val CSV_HEADER =
            "file,mode,iteration,elapsed_ms,upload_bytes,src_w,src_h,out_w,out_h,opens,native_before_kb,native_peak_delta_kb,native_after_kb"
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    }
}
