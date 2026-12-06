package com.billlocket.app.feature.transaction.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billlocket.app.feature.transaction.ai.remote.ReceiptImagePreparer
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AiImagePipelineTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preparer = ReceiptImagePreparer(context)
    private val testDir by lazy { File(context.cacheDir, "ai_pipeline_test").apply { mkdirs() } }

    @Before
    fun setUp() {
        testDir.listFiles()?.forEach { it.delete() }
    }

    @Test
    fun prepareUploadOptimized4000x3000CapsEdgeAppliesExifAndStripsMetadata() = runBlocking {
        val source = create4000x3000ReceiptWithExif("receipt_4000x3000_rot90.jpg")
        val uri = Uri.fromFile(source).toString()

        val optJpeg = preparer.prepare(uri, optimized = true, useWebp = false, quality = 85)
        assertNotNull(optJpeg)
        optJpeg!!

        assertEquals("image/jpeg", optJpeg.mimeType)
        assertEquals(1, optJpeg.sourceOpens)
        assertTrue("Long edge must be <= 1600, was ${optJpeg.outputWidth}x${optJpeg.outputHeight}", maxOf(optJpeg.outputWidth, optJpeg.outputHeight) <= 1600)
        // 4000x3000 with EXIF ROTATE_90 becomes portrait 3000x4000 -> 1200x1600.
        assertEquals(1200, optJpeg.outputWidth)
        assertEquals(1600, optJpeg.outputHeight)

        val decodedOut = BitmapFactory.decodeByteArray(optJpeg.bytes, 0, optJpeg.bytes.size)
        assertNotNull(decodedOut)
        assertEquals(1200, decodedOut.width)
        assertEquals(1600, decodedOut.height)
        decodedOut.recycle()

        val outFile = File(testDir, "out_opt.jpg").apply { writeBytes(optJpeg.bytes) }
        val outExif = ExifInterface(outFile)
        val outOrientation = outExif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
        assertTrue(
            "Output must not carry an unapplied EXIF orientation, was $outOrientation",
            outOrientation == ExifInterface.ORIENTATION_UNDEFINED || outOrientation == ExifInterface.ORIENTATION_NORMAL,
        )
        assertNull("Output must strip GPS metadata", outExif.latLong)

        val optWebp = preparer.prepare(uri, optimized = true, useWebp = true, quality = 85)
        assertNotNull(optWebp)
        optWebp!!
        assertEquals("image/webp", optWebp.mimeType)
        assertEquals(1200, optWebp.outputWidth)
        assertEquals(1600, optWebp.outputHeight)

        val legacy = preparer.prepare(uri, optimized = false)
        assertNotNull(legacy)
        legacy!!
        assertEquals(3, legacy.sourceOpens)
        assertEquals(1536, legacy.outputWidth)
        assertEquals(2048, legacy.outputHeight)
        assertTrue(
            "Optimized upload (${optJpeg.bytes.size} B) should be smaller than legacy (${legacy.bytes.size} B)",
            optJpeg.bytes.size < legacy.bytes.size,
        )
    }

    /**
     * Opt-in folder benchmark for N1:
     * ```
     * ./gradlew :app:connectedDebugAndroidTest \
     *   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.feature.transaction.ai.AiImagePipelineTest \
     *   -Pandroid.testInstrumentationRunnerArguments.n1Bench=true \
     *   -Pandroid.testInstrumentationRunnerArguments.n1Iterations=10
     * ```
     */
    @Test
    fun benchmarkPrepareUploadOptIn() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue("pass n1Bench=true to run", args.getString("n1Bench") == "true")

        val iterations = args.getString("n1Iterations")?.toIntOrNull()?.coerceIn(1, 50) ?: 10
        val quality = args.getString("n1Quality")?.toIntOrNull()?.coerceIn(50, 100) ?: 85
        val inputDirArg = args.getString("n1InputDir")
        val inputFiles = inputDirArg?.let(::File)
            ?.takeIf { it.isDirectory }
            ?.listFiles()
            ?.filter { it.isFile && it.extension.lowercase(Locale.ROOT) in setOf("jpg", "jpeg", "png", "webp") }
            ?.sortedBy { it.name }
            .orEmpty()
            .ifEmpty { listOf(create4000x3000ReceiptWithExif("synthetic_4000x3000.jpg")) }

        val rows = mutableListOf(
            "file,mode,iteration,elapsed_ms,upload_bytes,src_w,src_h,out_w,out_h,opens,native_before_kb,native_peak_delta_kb,native_after_kb",
        )
        val modes = listOf(
            Triple("old", false, false),
            Triple("new_jpeg", true, false),
            Triple("new_webp", true, true),
        )
        for ((mode, optimized, useWebp) in modes) {
            preparer.prepare(Uri.fromFile(inputFiles.first()).toString(), optimized = optimized, useWebp = useWebp, quality = quality)
            for (file in inputFiles) {
                val uri = Uri.fromFile(file).toString()
                for (iter in 1..iterations) {
                    val p = checkNotNull(preparer.prepare(uri, optimized = optimized, useWebp = useWebp, quality = quality))
                    val row = "${file.name},$mode,$iter,${p.elapsedMs},${p.bytes.size},${p.sourceWidth},${p.sourceHeight},${p.outputWidth},${p.outputHeight},${p.sourceOpens},${p.nativeHeapBeforeBytes / 1024},${p.nativeHeapPeakDeltaBytes / 1024},${p.nativeHeapAfterBytes / 1024}"
                    rows += row
                    Log.i("PerfN1", row)
                }
            }
        }
        val outDir = File(context.getExternalFilesDir(null), "perf").apply { mkdirs() }
        val out = File(outDir, "n1_prepare_upload.csv")
        out.writeText(rows.joinToString("\n"))
        Log.i("PerfN1", "wrote ${out.absolutePath}")
        assertTrue(out.length() > 0)
    }

    private fun create4000x3000ReceiptWithExif(name: String): File {
        val file = File(testDir, name)
        val bitmap = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 72f
            }
            for (i in 0 until 24) {
                canvas.drawText("MAT HANG ${i + 1}    2 x 50.000 = 100.000 VND", 200f, 200f + i * 100f, paint)
            }
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
        } finally {
            bitmap.recycle()
        }
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            setLatLong(10.762622, 106.660172)
            saveAttributes()
        }
        return file
    }
}
