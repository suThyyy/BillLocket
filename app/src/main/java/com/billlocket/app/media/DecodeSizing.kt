package com.billlocket.app.media

internal data class PixelSize(val width: Int, val height: Int)

internal object DecodeSizing {
    /** Largest power-of-two inSampleSize whose decoded long edge still reaches [minLongEdge]. */
    fun sampleSizeKeepingLongEdge(width: Int, height: Int, minLongEdge: Int): Int {
        val edge = maxOf(width, height)
        if (edge <= 0 || minLongEdge <= 0) return 1
        var sample = 1
        while (edge / (sample * 2) >= minLongEdge) sample *= 2
        return sample
    }

    fun fitLongEdge(width: Int, height: Int, maxLongEdge: Int): PixelSize {
        val edge = maxOf(width, height)
        if (edge <= maxLongEdge) return PixelSize(width, height)
        val scale = maxLongEdge.toDouble() / edge
        return PixelSize((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
    }

    fun swapsAxes(orientationDegrees: Int): Boolean = orientationDegrees == 90 || orientationDegrees == 270

    /**
     * ImageDecoder applies EXIF orientation itself. For a 90/270 source this is visible as swapped
     * dimensions; if they are not swapped the caller must still rotate.
     */
    fun decoderAppliedOrientation(
        rawWidth: Int,
        rawHeight: Int,
        orientationDegrees: Int,
        decodedWidth: Int,
        decodedHeight: Int,
    ): Boolean {
        if (!swapsAxes(orientationDegrees)) return true
        return decodedWidth == rawHeight && decodedHeight == rawWidth
    }

    /**
     * Orders supported capture sizes so the smallest standard-ratio size reaching [minLongEdge]
     * comes first, falling back to non-standard ratios meeting [minLongEdge] and then the largest
     * available size when the camera cannot reach [minLongEdge].
     */
    fun prioritizeCaptureSizes(supported: List<PixelSize>, minLongEdge: Int): List<PixelSize> {
        if (supported.size <= 1 || minLongEdge <= 0) return supported
        fun isPreferredPhotoRatio(size: PixelSize): Boolean {
            val longEdge = maxOf(size.width, size.height)
            val shortEdge = minOf(size.width, size.height)
            if (shortEdge <= 0) return false
            val ratio = longEdge.toDouble() / shortEdge
            return ratio in 1.2..1.55
        }
        val (meeting, below) = supported.partition { maxOf(it.width, it.height) >= minLongEdge }
        val sortedMeeting = meeting.sortedWith(
            compareBy<PixelSize> { if (isPreferredPhotoRatio(it)) 0 else 1 }
                .thenBy { maxOf(it.width, it.height) }
                .thenBy { it.width.toLong() * it.height },
        )
        val sortedBelow = below.sortedWith(
            compareByDescending<PixelSize> { maxOf(it.width, it.height) }
                .thenByDescending { it.width.toLong() * it.height },
        )
        return sortedMeeting + sortedBelow
    }
}
