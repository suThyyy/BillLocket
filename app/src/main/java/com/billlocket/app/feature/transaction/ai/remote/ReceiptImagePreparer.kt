package com.billlocket.app.feature.transaction.ai.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.exifinterface.media.ExifInterface
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImageDimensions(val width: Int, val height: Int)

data class PreparedReceiptImage(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val elapsedMs: Long,
    val modeLabel: String,
    val sourceOpens: Int,
    val nativeHeapBeforeBytes: Long,
    val nativeHeapPeakBytes: Long,
    val nativeHeapAfterBytes: Long,
) {
    val nativeHeapPeakDeltaBytes: Long
        get() = (nativeHeapPeakBytes - nativeHeapBeforeBytes).coerceAtLeast(0L)
}

object ReceiptImageSizing {
    const val LEGACY_MAX_EDGE = 2048
    const val LEGACY_JPEG_QUALITY = 90
    const val OPT_MAX_EDGE = 1600

    /** Largest power-of-two inSampleSize such that longEdge / sample >= targetMaxEdge. */
    fun computeOptimalSampleSize(width: Int, height: Int, targetMaxEdge: Int = OPT_MAX_EDGE): Int {
        val longEdge = maxOf(width, height)
        if (longEdge <= 0 || targetMaxEdge <= 0) return 1
        var sample = 1
        while (longEdge / (sample * 2) >= targetMaxEdge) {
            sample *= 2
        }
        return sample
    }

    /** Preserves the legacy 2048-px threshold for baseline comparison. */
    fun computeLegacySampleSize(width: Int, height: Int): Int =
        computeOptimalSampleSize(width, height, LEGACY_MAX_EDGE)

    /** Fits (width, height) inside [maxEdge] preserving aspect ratio without upscaling. */
    fun fitLongEdge(width: Int, height: Int, maxEdge: Int): ImageDimensions {
        if (width <= 0 || height <= 0 || maxEdge <= 0) return ImageDimensions(width, height)
        val longEdge = maxOf(width, height)
        if (longEdge <= maxEdge) return ImageDimensions(width, height)
        val scale = maxEdge.toDouble() / longEdge
        return ImageDimensions(
            width = (width * scale).toInt().coerceAtLeast(1),
            height = (height * scale).toInt().coerceAtLeast(1),
        )
    }

    fun decodeExifTransform(orientationTag: Int): Pair<Int, Boolean> = when (orientationTag) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90 to false
        ExifInterface.ORIENTATION_ROTATE_180 -> 180 to false
        ExifInterface.ORIENTATION_ROTATE_270 -> 270 to false
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> 0 to true
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180 to true
        ExifInterface.ORIENTATION_TRANSPOSE -> 90 to true
        ExifInterface.ORIENTATION_TRANSVERSE -> 270 to true
        else -> 0 to false
    }
}

/**
 * Prepares a photo for upload to `/v1/receipts/extract` while stripping EXIF/GPS metadata.
 * Supports both legacy (CŨ) and optimized (MỚI) paths behind [PerfFlags.aiImagePipelineOptimized].
 */
@Singleton
class ReceiptImagePreparer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun prepare(
        imageUri: String,
        optimized: Boolean = PerfFlags.aiImagePipelineOptimized,
        useWebp: Boolean = PerfFlags.aiImageUseWebp,
        quality: Int = PerfFlags.aiImageQuality,
    ): PreparedReceiptImage? = withContext(Dispatchers.IO) {
        val uri = parseUri(imageUri) ?: return@withContext null
        val clampedQuality = quality.coerceIn(50, 100)
        val modeLabel = when {
            !optimized -> "CŨ"
            useWebp -> "MỚI(WebP q$clampedQuality)"
            else -> "MỚI(JPEG q$clampedQuality)"
        }

        val nativeBefore = nativeHeapAllocated()
        val nativePeak = AtomicLong(nativeBefore)
        val startedNanos = System.nanoTime()

        val raw = coroutineScope {
            val sampler = launch(Dispatchers.Default) {
                while (isActive) {
                    nativePeak.accumulateAndGet(nativeHeapAllocated(), ::maxOf)
                    delay(HEAP_SAMPLE_INTERVAL_MS)
                }
            }
            try {
                if (!optimized) {
                    prepareLegacy(uri)
                } else {
                    prepareOptimized(uri, useWebp, clampedQuality)
                }
            } finally {
                sampler.cancel()
                nativePeak.accumulateAndGet(nativeHeapAllocated(), ::maxOf)
            }
        } ?: return@withContext null

        val elapsedMs = (System.nanoTime() - startedNanos) / 1_000_000
        val nativeAfter = nativeHeapAllocated()
        val peak = maxOf(nativePeak.get(), nativeAfter)
        val prepared = PreparedReceiptImage(
            bytes = raw.bytes,
            mimeType = raw.mimeType,
            fileName = raw.fileName,
            sourceWidth = raw.sourceWidth,
            sourceHeight = raw.sourceHeight,
            outputWidth = raw.outputWidth,
            outputHeight = raw.outputHeight,
            elapsedMs = elapsedMs,
            modeLabel = modeLabel,
            sourceOpens = raw.sourceOpens,
            nativeHeapBeforeBytes = nativeBefore,
            nativeHeapPeakBytes = peak,
            nativeHeapAfterBytes = nativeAfter,
        )
        recordStats(prepared)
        prepared
    }

    /** Exact legacy path kept intact for N1 baseline measurement. */
    private fun prepareLegacy(uri: Uri): RawPrepared? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = open(uri) ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= ReceiptImageSizing.LEGACY_MAX_EDGE) {
            sample *= 2
        }
        val decoded = open(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val rotation = open(uri)?.use { exifStream ->
            runCatching { ExifInterface(exifStream).rotationDegrees }.getOrNull()
        } ?: 0
        val scale = minOf(1f, ReceiptImageSizing.LEGACY_MAX_EDGE.toFloat() / maxOf(decoded.width, decoded.height))
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(rotation.toFloat())
        }
        val output = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        return try {
            val outW = output.width
            val outH = output.height
            ByteArrayOutputStream().use { buffer ->
                output.compress(Bitmap.CompressFormat.JPEG, ReceiptImageSizing.LEGACY_JPEG_QUALITY, buffer)
                val bytes = buffer.toByteArray().takeIf { it.size <= MAX_UPLOAD_BYTES } ?: return null
                RawPrepared(
                    bytes = bytes,
                    mimeType = JPEG_MIME,
                    fileName = JPEG_FILE_NAME,
                    sourceWidth = bounds.outWidth,
                    sourceHeight = bounds.outHeight,
                    outputWidth = outW,
                    outputHeight = outH,
                    sourceOpens = 3,
                )
            }
        } finally {
            if (output !== decoded) output.recycle()
            decoded.recycle()
        }
    }

    private fun prepareOptimized(uri: Uri, useWebp: Boolean, quality: Int): RawPrepared? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching { decodeWithImageDecoder(uri) }.getOrNull()
            if (decoded != null) {
                return encodeAndRecycle(
                    bitmap = decoded.bitmap,
                    sourceWidth = decoded.sourceWidth,
                    sourceHeight = decoded.sourceHeight,
                    sourceOpens = 1,
                    useWebp = useWebp,
                    quality = quality,
                )
            }
        }
        val decoded = decodeWithBitmapFactorySingleOpen(uri) ?: return null
        return encodeAndRecycle(
            bitmap = decoded.bitmap,
            sourceWidth = decoded.sourceWidth,
            sourceHeight = decoded.sourceHeight,
            sourceOpens = decoded.sourceOpens,
            useWebp = useWebp,
            quality = quality,
        )
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(uri: Uri): DecodedResult {
        val source = if (uri.scheme == "file" && uri.path != null) {
            ImageDecoder.createSource(File(uri.path!!))
        } else {
            ImageDecoder.createSource(context.contentResolver, uri)
        }
        var srcWidth = 0
        var srcHeight = 0
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            srcWidth = info.size.width
            srcHeight = info.size.height
            val target = ReceiptImageSizing.fitLongEdge(srcWidth, srcHeight, ReceiptImageSizing.OPT_MAX_EDGE)
            if (target.width != srcWidth || target.height != srcHeight) {
                decoder.setTargetSize(target.width, target.height)
            }
        }
        return DecodedResult(bitmap, srcWidth, srcHeight, sourceOpens = 1)
    }

    /** API 26–27 fallback (or ImageDecoder fallback): opens the source once via FileDescriptor or byte buffer. */
    private fun decodeWithBitmapFactorySingleOpen(uri: Uri): DecodedResult? {
        val pfd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
        if (pfd != null) {
            pfd.use { descriptor ->
                val fd = descriptor.fileDescriptor
                val orientationTag = runCatching {
                    ExifInterface(fd).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                if (!rewind(fd)) return decodeFromBufferedStream(uri)

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFileDescriptor(fd, null, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
                if (!rewind(fd)) return decodeFromBufferedStream(uri)

                val sample = ReceiptImageSizing.computeOptimalSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    ReceiptImageSizing.OPT_MAX_EDGE,
                )
                val decoded = BitmapFactory.decodeFileDescriptor(
                    fd,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                ) ?: return null
                val finalBitmap = scaleAndOrient(decoded, orientationTag)
                return DecodedResult(finalBitmap, bounds.outWidth, bounds.outHeight, sourceOpens = 1)
            }
        }
        return decodeFromBufferedStream(uri)
    }

    private fun decodeFromBufferedStream(uri: Uri): DecodedResult? {
        val rawBytes = open(uri)?.use { readBounded(it, MAX_SOURCE_BYTES) } ?: return null
        val orientationTag = runCatching {
            ExifInterface(ByteArrayInputStream(rawBytes))
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = ReceiptImageSizing.computeOptimalSampleSize(
            bounds.outWidth,
            bounds.outHeight,
            ReceiptImageSizing.OPT_MAX_EDGE,
        )
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null
        val finalBitmap = scaleAndOrient(decoded, orientationTag)
        return DecodedResult(finalBitmap, bounds.outWidth, bounds.outHeight, sourceOpens = 1)
    }

    private fun scaleAndOrient(decoded: Bitmap, orientationTag: Int): Bitmap {
        val (rotation, mirrored) = ReceiptImageSizing.decodeExifTransform(orientationTag)
        val scale = minOf(1f, ReceiptImageSizing.OPT_MAX_EDGE.toFloat() / maxOf(decoded.width, decoded.height))
        if (scale >= 1f && rotation == 0 && !mirrored) return decoded
        val matrix = Matrix().apply {
            if (mirrored) postScale(-1f, 1f)
            if (scale < 1f) postScale(scale, scale)
            if (rotation != 0) postRotate(rotation.toFloat())
        }
        val transformed = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (transformed !== decoded) decoded.recycle()
        return transformed
    }

    private fun encodeAndRecycle(
        bitmap: Bitmap,
        sourceWidth: Int,
        sourceHeight: Int,
        sourceOpens: Int,
        useWebp: Boolean,
        quality: Int,
    ): RawPrepared? = try {
        val outW = bitmap.width
        val outH = bitmap.height
        val format = resolveCompressFormat(useWebp)
        val mime = if (useWebp) WEBP_MIME else JPEG_MIME
        val fileName = if (useWebp) WEBP_FILE_NAME else JPEG_FILE_NAME
        ByteArrayOutputStream().use { buffer ->
            if (!bitmap.compress(format, quality, buffer)) return null
            val bytes = buffer.toByteArray().takeIf { it.size <= MAX_UPLOAD_BYTES } ?: return null
            RawPrepared(
                bytes = bytes,
                mimeType = mime,
                fileName = fileName,
                sourceWidth = sourceWidth,
                sourceHeight = sourceHeight,
                outputWidth = outW,
                outputHeight = outH,
                sourceOpens = sourceOpens,
            )
        }
    } finally {
        if (!bitmap.isRecycled) bitmap.recycle()
    }

    private fun resolveCompressFormat(useWebp: Boolean): Bitmap.CompressFormat = when {
        !useWebp -> Bitmap.CompressFormat.JPEG
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> Bitmap.CompressFormat.WEBP_LOSSY
        else -> @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
    }

    private fun rewind(fd: java.io.FileDescriptor): Boolean =
        runCatching { Os.lseek(fd, 0L, OsConstants.SEEK_SET) == 0L }.getOrDefault(false)

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read < 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun parseUri(imageUri: String): Uri? =
        runCatching { Uri.parse(imageUri).takeIf { it.scheme != null } ?: Uri.fromFile(File(imageUri)) }.getOrNull()

    private fun open(uri: Uri): InputStream? =
        runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()

    private fun nativeHeapAllocated(): Long =
        runCatching { Debug.getNativeHeapAllocatedSize() }.getOrDefault(0L)

    private fun recordStats(p: PreparedReceiptImage) {
        val peakDeltaKb = p.nativeHeapPeakDeltaBytes / 1024
        runCatching {
            Log.i(
                "PerfStats",
                "ai.prepareUpload mode=${p.modeLabel} ms=${p.elapsedMs} bytes=${p.bytes.size} " +
                    "src=${p.sourceWidth}x${p.sourceHeight} out=${p.outputWidth}x${p.outputHeight} " +
                    "opens=${p.sourceOpens} nativeBeforeKb=${p.nativeHeapBeforeBytes / 1024} " +
                    "nativePeakDeltaKb=$peakDeltaKb nativeAfterKb=${p.nativeHeapAfterBytes / 1024}",
            )
        }
        PerfStats.record(
            operation = "ai.prepareUpload",
            mode = "${p.modeLabel} ${p.sourceWidth}x${p.sourceHeight}->${p.outputWidth}x${p.outputHeight}",
            millis = p.elapsedMs,
            rows = p.bytes.size,
        )
    }

    private data class DecodedResult(
        val bitmap: Bitmap,
        val sourceWidth: Int,
        val sourceHeight: Int,
        val sourceOpens: Int,
    )

    private data class RawPrepared(
        val bytes: ByteArray,
        val mimeType: String,
        val fileName: String,
        val sourceWidth: Int,
        val sourceHeight: Int,
        val outputWidth: Int,
        val outputHeight: Int,
        val sourceOpens: Int,
    )

    companion object {
        const val MAX_UPLOAD_BYTES = 8 * 1024 * 1024
        private const val MAX_SOURCE_BYTES = 32 * 1024 * 1024
        private const val HEAP_SAMPLE_INTERVAL_MS = 2L
        const val JPEG_MIME = "image/jpeg"
        const val JPEG_FILE_NAME = "photo.jpg"
        const val WEBP_MIME = "image/webp"
        const val WEBP_FILE_NAME = "photo.webp"
    }
}
