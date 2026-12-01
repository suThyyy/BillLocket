package com.billlocket.app.media

import com.billlocket.app.domain.model.MediaCompressionPolicy.PRIMARY_LONG_EDGE
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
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

    @Test
    fun prioritizeCaptureSizesPicksSmallestSquareMatchingRmx3370Viewport() {
        val rmx3370RearCamera = listOf(
            PixelSize(2592, 1944),
            PixelSize(3000, 3000),
            PixelSize(3200, 2400),
            PixelSize(3264, 2448),
            PixelSize(3456, 3456),
            PixelSize(3840, 2160),
            PixelSize(4000, 3000),
            PixelSize(4608, 3456),
        )
        val ordered = DecodeSizing.prioritizeCaptureSizes(rmx3370RearCamera, PRIMARY_LONG_EDGE)
        assertEquals(PixelSize(3000, 3000), ordered.first())
        assertTrue(minOf(ordered.first().width, ordered.first().height) >= PRIMARY_LONG_EDGE)
        assertEquals(rmx3370RearCamera.size, ordered.size)
        assertEquals(
            listOf(
                PixelSize(3000, 3000),
                PixelSize(3456, 3456),
                PixelSize(4000, 3000),
                PixelSize(4608, 3456),
                PixelSize(3264, 2448),
                PixelSize(3200, 2400),
                PixelSize(3840, 2160),
                PixelSize(2592, 1944),
            ),
            ordered,
        )
    }

    @Test
    fun prioritizeCaptureSizesHandlesNonSquarePortraitEqualAreaAndLowResFallbacks() {
        val withoutSquare = DecodeSizing.prioritizeCaptureSizes(
            listOf(
                PixelSize(2592, 1944),
                PixelSize(3264, 2448),
                PixelSize(3840, 2160),
                PixelSize(4000, 3000),
                PixelSize(5120, 2880),
                PixelSize(4608, 3456),
            ),
            PRIMARY_LONG_EDGE,
        )
        assertEquals(PixelSize(4000, 3000), withoutSquare.first())

        val equalAreaTie = DecodeSizing.prioritizeCaptureSizes(
            listOf(PixelSize(4000, 2560), PixelSize(3200, 3200)),
            PRIMARY_LONG_EDGE,
        )
        assertEquals(PixelSize(3200, 3200), equalAreaTie.first())

        val portrait = DecodeSizing.prioritizeCaptureSizes(
            listOf(PixelSize(3456, 4608), PixelSize(3000, 4000), PixelSize(1944, 2592)),
            PRIMARY_LONG_EDGE,
        )
        assertEquals(PixelSize(3000, 4000), portrait.first())

        val lowRes = DecodeSizing.prioritizeCaptureSizes(
            listOf(
                PixelSize(640, 480),
                PixelSize(1920, 1080),
                PixelSize(1600, 1200),
                PixelSize(1200, 1200),
                PixelSize(1280, 960),
            ),
            PRIMARY_LONG_EDGE,
        )
        assertEquals(PixelSize(1200, 1200), lowRes.first())
    }

    @Test
    fun runMediaOutcomeCatchesOutOfMemoryErrorAsFailure() = runTest {
        val result = runMediaOutcome<Unit>("normalize_media") { throw OutOfMemoryError("simulated OOM") }
        assertEquals(
            Outcome.Failure(DomainFailure.StorageUnavailable("normalize_media:out_of_memory")),
            result,
        )
    }

    @Test(expected = CancellationException::class)
    fun runMediaOutcomeRethrowsCancellationException() = runTest {
        runMediaOutcome<Unit>("normalize_media") { throw CancellationException("cancelled") }
    }
}
