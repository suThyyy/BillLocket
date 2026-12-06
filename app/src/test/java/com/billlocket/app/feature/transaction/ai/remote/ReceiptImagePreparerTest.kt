package com.billlocket.app.feature.transaction.ai.remote

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptImagePreparerTest {
    @Test
    fun `4000x3000 decodes at sample 2 for 1600 target vs sample 1 for legacy 2048`() {
        assertEquals(1, ReceiptImageSizing.computeLegacySampleSize(4000, 3000))
        assertEquals(2, ReceiptImageSizing.computeOptimalSampleSize(4000, 3000, 1600))
        assertEquals(2, ReceiptImageSizing.computeOptimalSampleSize(3000, 4000, 1600))
    }

    @Test
    fun `optimal sample size is always power of two keeping long edge at least target`() {
        val cases = listOf(
            1600 to 1200,
            2400 to 1800,
            3199 to 2400,
            3200 to 2400,
            4000 to 3000,
            4608 to 3456,
            6400 to 4800,
            8000 to 6000,
            12000 to 9000,
        )
        for ((w, h) in cases) {
            val sample = ReceiptImageSizing.computeOptimalSampleSize(w, h, ReceiptImageSizing.OPT_MAX_EDGE)
            assertEquals("power of two for ${w}x$h", 0, sample and (sample - 1))
            val longEdge = maxOf(w, h)
            assertTrue("longEdge/sample >= 1600 for ${w}x$h", longEdge / sample >= ReceiptImageSizing.OPT_MAX_EDGE)
            assertTrue("longEdge/(2*sample) < 1600 for ${w}x$h", longEdge / (sample * 2) < ReceiptImageSizing.OPT_MAX_EDGE)
        }
    }

    @Test
    fun `fitLongEdge scales 4000x3000 to 1600x1200 and never upscales smaller images`() {
        assertEquals(ImageDimensions(1600, 1200), ReceiptImageSizing.fitLongEdge(4000, 3000, 1600))
        assertEquals(ImageDimensions(1200, 1600), ReceiptImageSizing.fitLongEdge(3000, 4000, 1600))
        assertEquals(ImageDimensions(1200, 900), ReceiptImageSizing.fitLongEdge(1200, 900, 1600))
        assertEquals(ImageDimensions(1600, 1600), ReceiptImageSizing.fitLongEdge(1600, 1600, 1600))
    }

    @Test
    fun `exif orientation tag maps rotation and mirror accurately`() {
        assertEquals(0 to false, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_NORMAL))
        assertEquals(90 to false, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(180 to false, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(270 to false, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_ROTATE_270))
        assertEquals(0 to true, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_FLIP_HORIZONTAL))
        assertEquals(180 to true, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_FLIP_VERTICAL))
        assertEquals(90 to true, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_TRANSPOSE))
        assertEquals(270 to true, ReceiptImageSizing.decodeExifTransform(ExifInterface.ORIENTATION_TRANSVERSE))
    }
}
