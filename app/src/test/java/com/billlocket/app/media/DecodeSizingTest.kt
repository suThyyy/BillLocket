package com.billlocket.app.media

import com.billlocket.app.domain.model.MediaCompressionPolicy.PRIMARY_LONG_EDGE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DecodeSizingTest {
    @Test
    fun sampleSizeKeepsLongEdgeAtLeastPrimary() {
        assertEquals(1, DecodeSizing.sampleSizeKeepingLongEdge(4608, 3456, PRIMARY_LONG_EDGE))
        assertEquals(1, DecodeSizing.sampleSizeKeepingLongEdge(3456, 4608, PRIMARY_LONG_EDGE))
        assertEquals(2, DecodeSizing.sampleSizeKeepingLongEdge(5120, 3840, PRIMARY_LONG_EDGE))
        assertEquals(2, DecodeSizing.sampleSizeKeepingLongEdge(8160, 6120, PRIMARY_LONG_EDGE))
        assertEquals(4, DecodeSizing.sampleSizeKeepingLongEdge(12000, 9000, PRIMARY_LONG_EDGE))
        assertEquals(1, DecodeSizing.sampleSizeKeepingLongEdge(1200, 1600, PRIMARY_LONG_EDGE))
    }

    @Test
    fun sampleSizeIsPowerOfTwoAndNeverDropsBelowTarget() {
        listOf(2560 to 1920, 2561 to 1, 5119 to 3000, 5120 to 1, 5121 to 4000, 9248 to 6936, 16000 to 6000).forEach { (w, h) ->
            val sample = DecodeSizing.sampleSizeKeepingLongEdge(w, h, PRIMARY_LONG_EDGE)
            assertEquals(0, sample and (sample - 1))
            assertTrue(maxOf(w, h) / sample >= PRIMARY_LONG_EDGE)
            assertTrue(maxOf(w, h) / (sample * 2) < PRIMARY_LONG_EDGE)
        }
    }

    @Test
    fun sampleSizeHandlesInvalidInput() {
        assertEquals(1, DecodeSizing.sampleSizeKeepingLongEdge(0, 0, PRIMARY_LONG_EDGE))
        assertEquals(1, DecodeSizing.sampleSizeKeepingLongEdge(-5, 100, PRIMARY_LONG_EDGE))
        assertEquals(1, DecodeSizing.sampleSizeKeepingLongEdge(4000, 3000, 0))
    }

    @Test
    fun fitLongEdgeMatchesPreviousScaleFormula() {
        assertEquals(PixelSize(2560, 1920), DecodeSizing.fitLongEdge(4608, 3456, PRIMARY_LONG_EDGE))
        assertEquals(PixelSize(1920, 2560), DecodeSizing.fitLongEdge(3456, 4608, PRIMARY_LONG_EDGE))
        assertEquals(PixelSize(2560, 1706), DecodeSizing.fitLongEdge(6000, 4000, PRIMARY_LONG_EDGE))
        assertEquals(PixelSize(1920, 2560), DecodeSizing.fitLongEdge(6936, 9248, PRIMARY_LONG_EDGE))
        assertEquals(PixelSize(2048, 1536), DecodeSizing.fitLongEdge(2560, 1920, 2048))
        assertEquals(PixelSize(2560, 1), DecodeSizing.fitLongEdge(20000, 3, PRIMARY_LONG_EDGE))
    }

    @Test
    fun fitLongEdgeNeverUpscales() {
        assertEquals(PixelSize(1200, 1600), DecodeSizing.fitLongEdge(1200, 1600, PRIMARY_LONG_EDGE))
        assertEquals(PixelSize(2560, 2560), DecodeSizing.fitLongEdge(2560, 2560, PRIMARY_LONG_EDGE))
    }

    @Test
    fun scaleThenRotateGivesSameSizeAsRotateThenScale() {
        val (w, h) = 4608 to 3456
        val scaledThenRotated = DecodeSizing.fitLongEdge(w, h, PRIMARY_LONG_EDGE).let { PixelSize(it.height, it.width) }
        val rotatedThenScaled = DecodeSizing.fitLongEdge(h, w, PRIMARY_LONG_EDGE)
        assertEquals(rotatedThenScaled, scaledThenRotated)
    }

    @Test
    fun detectsWhetherDecoderAppliedRotation() {
        assertTrue(DecodeSizing.decoderAppliedOrientation(4608, 3456, 90, 3456, 4608))
        assertFalse(DecodeSizing.decoderAppliedOrientation(4608, 3456, 90, 4608, 3456))
        assertTrue(DecodeSizing.decoderAppliedOrientation(4608, 3456, 270, 3456, 4608))
        assertTrue(DecodeSizing.decoderAppliedOrientation(4608, 3456, 0, 4608, 3456))
        assertTrue(DecodeSizing.decoderAppliedOrientation(4608, 3456, 180, 4608, 3456))
    }
}
