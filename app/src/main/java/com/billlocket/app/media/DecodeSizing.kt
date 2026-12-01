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
     * Orders supported capture sizes for the 1:1 square capture viewport so the post-crop edge
     * (`minOf(width, height)`) reaches [minSquareEdge], picking the smallest total pixel area first
     * (preferring 1:1 over wider ratios to avoid discarded pixels). Falls back to the largest
     * post-crop square edge when no size reaches [minSquareEdge].
     */
    fun prioritizeCaptureSizes(supported: List<PixelSize>, minSquareEdge: Int): List<PixelSize> {
        if (supported.size <= 1 || minSquareEdge <= 0) return supported
        val (meeting, below) = supported.partition { minOf(it.width, it.height) >= minSquareEdge }
        val sortedMeeting = meeting.sortedWith(
            compareBy<PixelSize> { it.width.toLong() * it.height }
                .thenBy { maxOf(it.width, it.height) }
                .thenBy { minOf(it.width, it.height) },
        )
        val sortedBelow = below.sortedWith(
            compareByDescending<PixelSize> { minOf(it.width, it.height) }
                .thenBy { it.width.toLong() * it.height },
        )
        return sortedMeeting + sortedBelow
    }
}
