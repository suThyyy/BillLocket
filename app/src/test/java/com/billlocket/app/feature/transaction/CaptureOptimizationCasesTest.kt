package com.billlocket.app.feature.transaction

import androidx.lifecycle.SavedStateHandle
import com.billlocket.app.domain.model.GeoPoint
import com.billlocket.app.domain.port.Clock
import com.billlocket.app.domain.port.MediaImageId
import com.billlocket.app.domain.port.MediaOperationId
import com.billlocket.app.domain.port.MediaStorePort
import com.billlocket.app.domain.port.NormalizedMedia
import com.billlocket.app.domain.port.StagedMedia
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.feature.capture.CameraCaptureTarget
import com.billlocket.app.feature.capture.CameraLens
import com.billlocket.app.feature.capture.CameraOpenTracker
import com.billlocket.app.feature.capture.CameraPermissionState
import com.billlocket.app.feature.capture.CaptureAction
import com.billlocket.app.feature.capture.CaptureEffect
import com.billlocket.app.feature.capture.CaptureLocationChoice
import com.billlocket.app.feature.capture.CaptureViewModel
import com.billlocket.app.feature.capture.MAX_CAPTURE_IMAGES
import com.billlocket.app.feature.capture.PhotoImportSource
import com.billlocket.app.feature.capture.captureCameraBindKey
import com.billlocket.app.feature.location.DeviceLocationPort
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfStats
import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaptureOptimizationCasesTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val recordedSamples = mutableListOf<PerfStats.Sample>()

    @Before
    fun setUp() {
        recordedSamples.clear()
        PerfStats.listener = { recordedSamples += it }
    }

    @After
    fun tearDown() {
        PerfStats.listener = null
        PerfFlags.overrideCaptureOptimized(true)
        PerfFlags.overrideLocationOptimized(true)
    }

    private class GatedMediaStore : FakeMediaStore() {
        val gate = CompletableDeferred<Unit>()
        override suspend fun normalize(staged: StagedMedia): Outcome.Success<NormalizedMedia> {
            gate.await()
            return super.normalize(staged)
        }
    }

    private suspend fun TestScope.requestCapture(viewModel: CaptureViewModel): StagedMedia {
        val effect = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        viewModel.onAction(CaptureAction.TakePhoto)
        runCurrent()
        return (effect.await() as CaptureEffect.CapturePhoto).staged
    }

    @Test
    fun `legacy 10-photo burst records total after 10th normalize and counts ignored taps`() = runTest {
        PerfFlags.overrideCaptureOptimized(false)
        val viewModel = createTestViewModel(
            locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
        )
        advanceUntilIdle()
        assertFalse(viewModel.state.value.captureOptimized)

        for (index in 1..MAX_CAPTURE_IMAGES) {
            val staged = requestCapture(viewModel)
            assertTrue(viewModel.state.value.isProcessing)
            if (index == 1) repeat(3) { viewModel.onAction(CaptureAction.ShutterTapIgnored) }
            if (index == 2) repeat(2) { viewModel.onAction(CaptureAction.ShutterTapIgnored) }
            viewModel.onAction(CaptureAction.ShutterReleased(staged))
            assertTrue("Legacy mode keeps shutter locked until normalize completes", viewModel.state.value.isProcessing)
            assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: tổng" })
            assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: xử lý xong" })

            viewModel.onAction(CaptureAction.PhotoCaptured(staged))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isProcessing)
        }

        val burstSample = recordedSamples.single { it.operation == "chụp 10 ảnh: tổng" }
        assertEquals("CŨ", burstSample.mode)
        assertEquals(MAX_CAPTURE_IMAGES, burstSample.rows)

        val doneSample = recordedSamples.single { it.operation == "chụp 10 ảnh: xử lý xong" }
        assertEquals("CŨ", doneSample.mode)
        assertEquals(MAX_CAPTURE_IMAGES, doneSample.rows)
        assertEquals(burstSample.millis, doneSample.millis)

        val ignoredSample = recordedSamples.last { it.operation == "bấm bị bỏ qua" }
        assertEquals("CŨ", ignoredSample.mode)
        assertEquals(5, ignoredSample.rows)

        // Removing 1 photo and shooting 1 more should not falsely trigger a new 10-photo burst metric.
        recordedSamples.clear()
        viewModel.onAction(CaptureAction.RemoveImage(viewModel.state.value.images.last().id))
        advanceUntilIdle()
        val extra = requestCapture(viewModel)
        viewModel.onAction(CaptureAction.PhotoCaptured(extra))
        advanceUntilIdle()
        assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: tổng" })
        assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: xử lý xong" })
    }

    @Test
    fun `optimized 10-photo burst records total at 10th shutter unlock before normalization finishes`() = runTest {
        PerfFlags.overrideCaptureOptimized(true)
        val media = GatedMediaStore()
        val viewModel = createTestViewModel(
            media = media,
            locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
        )
        advanceUntilIdle()
        assertTrue(viewModel.state.value.captureOptimized)

        // Ignored tap while unlocked must not be counted.
        viewModel.onAction(CaptureAction.ShutterTapIgnored)

        val stagedList = mutableListOf<StagedMedia>()
        for (index in 1..MAX_CAPTURE_IMAGES) {
            val staged = requestCapture(viewModel)
            stagedList += staged
            assertTrue(viewModel.state.value.isProcessing)
            if (index == 1) viewModel.onAction(CaptureAction.ShutterTapIgnored)
            viewModel.onAction(CaptureAction.ShutterReleased(staged))
            assertFalse(viewModel.state.value.isProcessing)
            viewModel.onAction(CaptureAction.PhotoCaptured(staged))
            runCurrent()
        }

        assertEquals(MAX_CAPTURE_IMAGES, viewModel.state.value.pendingImageCount)
        assertTrue(viewModel.state.value.images.isEmpty())

        val burstSample = recordedSamples.single { it.operation == "chụp 10 ảnh: tổng" }
        assertEquals("MỚI", burstSample.mode)
        assertEquals(MAX_CAPTURE_IMAGES, burstSample.rows)
        assertTrue(
            "Processed-all metric must wait until pendingImageCount reaches 0",
            recordedSamples.none { it.operation == "chụp 10 ảnh: xử lý xong" },
        )

        val ignoredSample = recordedSamples.last { it.operation == "bấm bị bỏ qua" }
        assertEquals("MỚI", ignoredSample.mode)
        assertEquals(1, ignoredSample.rows)

        media.gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(MAX_CAPTURE_IMAGES, viewModel.state.value.images.size)
        assertEquals(0, viewModel.state.value.pendingImageCount)

        val doneSample = recordedSamples.single { it.operation == "chụp 10 ảnh: xử lý xong" }
        assertEquals("MỚI", doneSample.mode)
        assertEquals(MAX_CAPTURE_IMAGES, doneSample.rows)
        assertTrue(doneSample.millis >= burstSample.millis)

        // Removing 1 photo and shooting 1 more should not falsely trigger processed-all again.
        recordedSamples.clear()
        viewModel.onAction(CaptureAction.RemoveImage(viewModel.state.value.images.last().id))
        advanceUntilIdle()
        val extra = requestCapture(viewModel)
        viewModel.onAction(CaptureAction.ShutterReleased(extra))
        viewModel.onAction(CaptureAction.PhotoCaptured(extra))
        advanceUntilIdle()
        assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: tổng" })
        assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: xử lý xong" })
    }

    @Test
    fun `partial burst flushes ignored taps in both modes`() = runTest {
        for ((opt, expectedMode) in listOf(false to "CŨ", true to "MỚI")) {
            recordedSamples.clear()
            PerfFlags.overrideCaptureOptimized(opt)
            val viewModel = createTestViewModel(
                locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
            )
            advanceUntilIdle()

            repeat(2) {
                val staged = requestCapture(viewModel)
                repeat(2) { viewModel.onAction(CaptureAction.ShutterTapIgnored) }
                if (opt) viewModel.onAction(CaptureAction.ShutterReleased(staged))
                viewModel.onAction(CaptureAction.PhotoCaptured(staged))
                advanceUntilIdle()
            }

            val ignored = recordedSamples.last { it.operation == "bấm bị bỏ qua" }
            assertEquals(expectedMode, ignored.mode)
            assertEquals(4, ignored.rows)
            assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: tổng" })
        }
    }

    @Test
    fun `removing all images resets burst tracking for a new 10-photo series`() = runTest {
        PerfFlags.overrideCaptureOptimized(true)
        val viewModel = createTestViewModel(
            locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
        )
        advanceUntilIdle()

        repeat(2) {
            val staged = requestCapture(viewModel)
            viewModel.onAction(CaptureAction.ShutterReleased(staged))
            viewModel.onAction(CaptureAction.PhotoCaptured(staged))
            advanceUntilIdle()
        }
        viewModel.state.value.images.map { it.id }.forEach {
            viewModel.onAction(CaptureAction.RemoveImage(it))
        }
        advanceUntilIdle()
        recordedSamples.clear()

        repeat(MAX_CAPTURE_IMAGES) {
            val staged = requestCapture(viewModel)
            viewModel.onAction(CaptureAction.ShutterReleased(staged))
            viewModel.onAction(CaptureAction.PhotoCaptured(staged))
            advanceUntilIdle()
        }

        val burst = recordedSamples.single { it.operation == "chụp 10 ảnh: tổng" }
        assertEquals("MỚI", burst.mode)
        assertEquals(MAX_CAPTURE_IMAGES, burst.rows)
    }

    @Test
    fun `legacy camera bind key changes on UNKNOWN to GRANTED and records two binds`() {
        val keyFrame1 = captureCameraBindKey(
            captureOptimized = false,
            permission = CameraPermissionState.UNKNOWN,
            hasPermission = true,
        )
        val keyFrame2 = captureCameraBindKey(
            captureOptimized = false,
            permission = CameraPermissionState.GRANTED,
            hasPermission = true,
        )
        assertNotEquals(keyFrame1, keyFrame2)

        val tracker = CameraOpenTracker(modeLabel = "CŨ", enteredAtNanos = 1_000_000_000L, initiallyGranted = true)
        tracker.onBind(1_005_000_000L)
        tracker.onBind(1_020_000_000L)
        assertTrue(tracker.onStreaming(1_450_000_000L))
        assertFalse(tracker.onStreaming(1_600_000_000L))

        val sample = recordedSamples.single { it.operation == "mở camera→khung ngắm" }
        assertEquals("CŨ", sample.mode)
        assertEquals(450L, sample.millis)
        assertEquals(2, sample.rows)
    }

    @Test
    fun `optimized camera bind key stays stable on UNKNOWN to GRANTED and records one bind`() {
        val keyFrame1 = captureCameraBindKey(
            captureOptimized = true,
            permission = CameraPermissionState.UNKNOWN,
            hasPermission = true,
        )
        val keyFrame2 = captureCameraBindKey(
            captureOptimized = true,
            permission = CameraPermissionState.GRANTED,
            hasPermission = true,
        )
        val keyRevoked = captureCameraBindKey(
            captureOptimized = true,
            permission = CameraPermissionState.DENIED,
            hasPermission = false,
        )
        assertEquals(keyFrame1, keyFrame2)
        assertNotEquals(keyFrame2, keyRevoked)

        val tracker = CameraOpenTracker(modeLabel = "MỚI", enteredAtNanos = 2_000_000_000L, initiallyGranted = true)
        tracker.onBind(2_005_000_000L)
        assertTrue(tracker.onStreaming(2_280_000_000L))

        val sample = recordedSamples.single { it.operation == "mở camera→khung ngắm" }
        assertEquals("MỚI", sample.mode)
        assertEquals(280L, sample.millis)
        assertEquals(1, sample.rows)
    }

    @Test
    fun `lens and flash toggle are blocked while capture is in flight in legacy mode`() = runTest {
        PerfFlags.overrideCaptureOptimized(false)
        val viewModel = createTestViewModel(
            locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
        )
        advanceUntilIdle()
        assertTrue(viewModel.state.value.canSwitchCamera)

        val staged = requestCapture(viewModel)
        assertFalse(viewModel.state.value.canSwitchCamera)

        viewModel.onAction(CaptureAction.ToggleLens)
        viewModel.onAction(CaptureAction.ToggleFlash)
        assertEquals(CameraLens.BACK, viewModel.state.value.lens)
        assertFalse(viewModel.state.value.flashEnabled)

        viewModel.onAction(CaptureAction.PhotoCaptured(staged))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.canSwitchCamera)

        viewModel.onAction(CaptureAction.ToggleLens)
        viewModel.onAction(CaptureAction.ToggleFlash)
        assertEquals(CameraLens.FRONT, viewModel.state.value.lens)
        assertTrue(viewModel.state.value.flashEnabled)
    }

    @Test
    fun `lens and flash toggle remain blocked after ShutterReleased until PhotoCaptured in optimized mode`() = runTest {
        PerfFlags.overrideCaptureOptimized(true)
        val viewModel = createTestViewModel(
            locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
        )
        advanceUntilIdle()

        val staged = requestCapture(viewModel)
        viewModel.onAction(CaptureAction.ShutterReleased(staged))
        assertFalse(viewModel.state.value.isProcessing)
        assertFalse(viewModel.state.value.canSwitchCamera)

        viewModel.onAction(CaptureAction.ToggleLens)
        viewModel.onAction(CaptureAction.ToggleFlash)
        assertEquals(CameraLens.BACK, viewModel.state.value.lens)
        assertFalse(viewModel.state.value.flashEnabled)

        viewModel.onAction(CaptureAction.PhotoCaptured(staged))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.canSwitchCamera)

        viewModel.onAction(CaptureAction.ToggleLens)
        assertEquals(CameraLens.FRONT, viewModel.state.value.lens)

        // CaptureFailed must also restore canSwitchCamera.
        val staged2 = requestCapture(viewModel)
        assertFalse(viewModel.state.value.canSwitchCamera)
        viewModel.onAction(CaptureAction.CaptureFailed(staged2))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.canSwitchCamera)
    }

    @Test
    fun `stageCapture failure clears shot state and restores camera switch in both modes`() = runTest {
        for (opt in listOf(false, true)) {
            recordedSamples.clear()
            PerfFlags.overrideCaptureOptimized(opt)
            var failFirst = true
            val media = object : FakeMediaStore() {
                override suspend fun stageCapture(operationId: MediaOperationId, imageId: MediaImageId): Outcome<StagedMedia> {
                    if (failFirst) {
                        failFirst = false
                        return Outcome.Failure(DomainFailure.StorageUnavailable("stage_capture"))
                    }
                    return super.stageCapture(operationId, imageId)
                }
            }
            val viewModel = createTestViewModel(
                media = media,
                locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
            )
            advanceUntilIdle()

            viewModel.onAction(CaptureAction.TakePhoto)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isProcessing)
            assertTrue(viewModel.state.value.canSwitchCamera)
            assertEquals("Không thể chuẩn bị ảnh", viewModel.state.value.errorMessage)
            assertTrue(recordedSamples.none { it.operation == "chụp→sẵn sàng" })

            val staged = requestCapture(viewModel)
            if (opt) viewModel.onAction(CaptureAction.ShutterReleased(staged))
            viewModel.onAction(CaptureAction.PhotoCaptured(staged))
            advanceUntilIdle()
            assertEquals(1, recordedSamples.count { it.operation == "chụp→sẵn sàng" })
        }
    }

    private fun createVmWithMedia(media: MediaStorePort): CaptureViewModel = CaptureViewModel(
        SavedStateHandle(mapOf("draftId" to "draft-1")),
        FakeDraftStore(),
        media,
        CameraCaptureTarget { File("capture.jpg") },
        object : PhotoImportSource {
            override suspend fun stage(uri: String, operationId: MediaOperationId, imageId: MediaImageId) =
                media.stageImport(operationId, imageId, "image/jpeg", ByteArrayInputStream(byteArrayOf(1)))
        },
        object : DeviceLocationPort {
            override suspend fun current() = Outcome.Success(GeoPoint(10.0, 106.0))
        },
        FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED),
        Clock { 1_000L },
    )

    @Test
    fun `normalize failure does not record shot in legacy mode and rolls back burst count in optimized mode`() = runTest {
        // Legacy mode: normalize failure must not record "chụp→sẵn sàng" or count toward 10.
        PerfFlags.overrideCaptureOptimized(false)
        var failLegacy = true
        val delegateLegacy = FakeMediaStore()
        val legacyMedia = object : MediaStorePort by delegateLegacy {
            override suspend fun normalize(staged: StagedMedia): Outcome<NormalizedMedia> {
                if (failLegacy) {
                    failLegacy = false
                    return Outcome.Failure(DomainFailure.StorageUnavailable("normalize_media:out_of_memory"))
                }
                return delegateLegacy.normalize(staged)
            }
        }
        val legacyVm = createVmWithMedia(legacyMedia)
        advanceUntilIdle()
        val failedLegacy = requestCapture(legacyVm)
        legacyVm.onAction(CaptureAction.PhotoCaptured(failedLegacy))
        advanceUntilIdle()
        assertFalse(legacyVm.state.value.isProcessing)
        assertEquals("Ảnh không hợp lệ hoặc quá lớn", legacyVm.state.value.errorMessage)
        assertTrue(recordedSamples.none { it.operation == "chụp→sẵn sàng" })

        // Optimized mode: failing normalize on shot #1 decrements burstReadyCount so burst finishes on 10th valid shot.
        recordedSamples.clear()
        PerfFlags.overrideCaptureOptimized(true)
        var failOpt = true
        val delegateOpt = FakeMediaStore()
        val optMedia = object : MediaStorePort by delegateOpt {
            override suspend fun normalize(staged: StagedMedia): Outcome<NormalizedMedia> {
                if (failOpt) {
                    failOpt = false
                    return Outcome.Failure(DomainFailure.StorageUnavailable("normalize_media:out_of_memory"))
                }
                return delegateOpt.normalize(staged)
            }
        }
        val optVm = createVmWithMedia(optMedia)
        advanceUntilIdle()

        val first = requestCapture(optVm)
        optVm.onAction(CaptureAction.ShutterReleased(first))
        optVm.onAction(CaptureAction.PhotoCaptured(first))
        advanceUntilIdle()
        assertTrue(optVm.state.value.images.isEmpty())

        repeat(MAX_CAPTURE_IMAGES) { i ->
            val s = requestCapture(optVm)
            optVm.onAction(CaptureAction.ShutterReleased(s))
            optVm.onAction(CaptureAction.PhotoCaptured(s))
            advanceUntilIdle()
            if (i < MAX_CAPTURE_IMAGES - 1) {
                assertTrue(recordedSamples.none { it.operation == "chụp 10 ảnh: tổng" })
            }
        }
        assertEquals(MAX_CAPTURE_IMAGES, optVm.state.value.images.size)
        assertEquals(1, recordedSamples.count { it.operation == "chụp 10 ảnh: tổng" })
        assertEquals(1, recordedSamples.count { it.operation == "chụp 10 ảnh: xử lý xong" })
    }

    @Test
    fun `location timing starts at ShutterReleased in both legacy and optimized capture modes`() = runTest {
        for (opt in listOf(false, true)) {
            recordedSamples.clear()
            PerfFlags.overrideCaptureOptimized(opt)
            PerfFlags.overrideLocationOptimized(true)
            val viewModel = createTestViewModel(
                locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.ENABLED),
            )
            advanceUntilIdle()

            val perm = async { viewModel.effects.first { it is CaptureEffect.LaunchLocationPermission } }
            viewModel.onAction(CaptureAction.TakePhoto)
            runCurrent()
            perm.await()

            val cap = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
            viewModel.onAction(CaptureAction.LocationPermissionChanged(true))
            runCurrent()
            val staged = (cap.await() as CaptureEffect.CapturePhoto).staged

            viewModel.onAction(CaptureAction.ShutterReleased(staged))
            assertEquals(!opt, viewModel.state.value.isProcessing)
            Thread.sleep(60)
            viewModel.onAction(CaptureAction.PhotoCaptured(staged))
            advanceUntilIdle()

            val locSample = recordedSamples.single { it.operation == "vị trí: đã gắn" }
            assertTrue(
                "Expected location latency measured from ShutterReleased (>= 40ms) in captureOptimized=$opt, got ${locSample.millis}ms",
                locSample.millis >= 40L,
            )
        }
    }

    @Test
    fun `location timing falls back to PhotoCaptured when ShutterReleased is absent in both modes`() = runTest {
        for (opt in listOf(false, true)) {
            recordedSamples.clear()
            PerfFlags.overrideCaptureOptimized(opt)
            PerfFlags.overrideLocationOptimized(true)
            val viewModel = createTestViewModel(
                locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.ENABLED),
            )
            advanceUntilIdle()

            val perm = async { viewModel.effects.first { it is CaptureEffect.LaunchLocationPermission } }
            viewModel.onAction(CaptureAction.TakePhoto)
            runCurrent()
            perm.await()

            val cap = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
            viewModel.onAction(CaptureAction.LocationPermissionChanged(true))
            runCurrent()
            val staged = (cap.await() as CaptureEffect.CapturePhoto).staged

            viewModel.onAction(CaptureAction.PhotoCaptured(staged))
            advanceUntilIdle()

            assertEquals(1, recordedSamples.count { it.operation == "vị trí: đã gắn" })
        }
    }
}
