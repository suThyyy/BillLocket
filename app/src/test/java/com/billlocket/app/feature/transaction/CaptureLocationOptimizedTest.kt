package com.billlocket.app.feature.transaction

import androidx.lifecycle.SavedStateHandle
import com.billlocket.app.domain.model.GeoPoint
import com.billlocket.app.domain.port.Clock
import com.billlocket.app.domain.port.MediaImageId
import com.billlocket.app.domain.port.MediaOperationId
import com.billlocket.app.domain.port.StagedMedia
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.domain.result.map
import com.billlocket.app.feature.capture.CameraCaptureTarget
import com.billlocket.app.feature.capture.CaptureAction
import com.billlocket.app.feature.capture.CaptureEffect
import com.billlocket.app.feature.capture.CaptureLocationChoice
import com.billlocket.app.feature.capture.CaptureLocationStatus
import com.billlocket.app.feature.capture.CaptureViewModel
import com.billlocket.app.feature.capture.PhotoImportSource
import com.billlocket.app.feature.capture.formatAccuracyRadius
import com.billlocket.app.feature.location.AndroidDeviceLocationPort
import com.billlocket.app.feature.location.DeviceFix
import com.billlocket.app.feature.location.DeviceLocationPort
import com.billlocket.app.feature.location.correctionThresholdMeters
import com.billlocket.app.feature.location.distanceMeters
import com.billlocket.app.feature.location.isCorrectionFixAcceptable
import com.billlocket.app.perf.PerfFlags
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Vị trí khi chụp: mỗi case chạy cả CŨ (PerfFlags.locationOptimized = false) và MỚI. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CaptureLocationOptimizedTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @After
    fun restore() {
        PerfFlags.overrideCaptureOptimized(true)
        PerfFlags.overrideLocationOptimized(true)
    }

    private fun mode(optimized: Boolean) {
        PerfFlags.overrideCaptureOptimized(true)
        PerfFlags.overrideLocationOptimized(optimized)
    }

    private val hoGuom = GeoPoint(21.028511, 105.854200)
    private val myDinh = GeoPoint(21.028200, 105.778000)
    private var now = 1_000L

    private class ScriptedLocation(var next: () -> Outcome<DeviceFix>) : DeviceLocationPort {
        val requests = mutableListOf<Long?>()
        val settings = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
        override suspend fun current() = currentFix().map { it.point }
        override suspend fun currentFix(maxCacheAgeMillis: Long?): Outcome<DeviceFix> {
            requests += maxCacheAgeMillis
            return next()
        }
        override fun locationSettingsChanges() = settings
    }

    private val disabled = Outcome.Failure(DomainFailure.StorageUnavailable("location_disabled"))

    private fun viewModel(location: DeviceLocationPort, store: FakeDraftStore = FakeDraftStore()): CaptureViewModel {
        val media = FakeMediaStore()
        return CaptureViewModel(
            SavedStateHandle(mapOf("draftId" to "draft-loc")),
            store,
            media,
            CameraCaptureTarget { File("capture.jpg") },
            object : PhotoImportSource {
                override suspend fun stage(uri: String, operationId: MediaOperationId, imageId: MediaImageId) =
                    media.stageImport(operationId, imageId, "image/jpeg", ByteArrayInputStream(byteArrayOf(1)))
            },
            location,
            FakeCaptureLocationPreference(CaptureLocationChoice.ENABLED),
            Clock { now },
        )
    }

    private suspend fun TestScope.shoot(viewModel: CaptureViewModel, settle: Boolean = true): StagedMedia {
        val effect = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        viewModel.onAction(CaptureAction.TakePhoto)
        runCurrent()
        viewModel.onAction(CaptureAction.LocationPermissionChanged(true))
        runCurrent()
        val staged = (effect.await() as CaptureEffect.CapturePhoto).staged
        viewModel.onAction(CaptureAction.PhotoCaptured(staged))
        if (settle) runCurrent()
        return staged
    }

    private fun CaptureViewModel.pointOf(staged: StagedMedia) =
        state.value.images.single { it.id == staged.imageId.value }.confirmedLocation?.point

    // Case 2: chờ ở ViewModel phải dài hơn cửa sổ đua của port, nếu không fix về muộn bị bỏ.
    @Test
    fun `indoor - view model waits longer than the port's race window`() {
        assertTrue(CaptureViewModel.OPTIMIZED_WARMED_LOCATION_TIMEOUT_MILLIS > AndroidDeviceLocationPort.OPTIMIZED_FRESH_REQUEST_TIMEOUT_MS)
    }

    // Case 3: đổi chỗ đột ngột từ Hồ Gươm sang Mỹ Đình giữa hai tấm (màn chụp đã làm nóng vị trí ở A).
    @Test
    fun `move - new mode corrects the second photo to the new place`() = runTest {
        mode(true)
        var here = hoGuom
        val location = ScriptedLocation { Outcome.Success(DeviceFix(here, accuracyMeters = 8.0)) }
        val viewModel = viewModel(location)
        viewModel.onAction(CaptureAction.WarmAutomaticLocation)
        advanceUntilIdle()
        val first = shoot(viewModel)
        advanceUntilIdle()

        now += 20_000
        here = myDinh
        val second = shoot(viewModel)
        advanceUntilIdle()

        assertEquals(hoGuom, viewModel.pointOf(first))
        assertEquals(myDinh, viewModel.pointOf(second))
        assertTrue(second.imageId.value in viewModel.state.value.locationUpdatedImageIds)
        assertFalse(first.imageId.value in viewModel.state.value.locationUpdatedImageIds)
        assertEquals(CaptureViewModel.LOCATION_VERIFY_MAX_CACHE_AGE_MILLIS, location.requests.last())
    }

    @Test
    fun `move - legacy mode keeps the old place on the second photo`() = runTest {
        mode(false)
        var here = hoGuom
        val location = ScriptedLocation { Outcome.Success(DeviceFix(here, accuracyMeters = 8.0)) }
        val viewModel = viewModel(location)
        viewModel.onAction(CaptureAction.WarmAutomaticLocation)
        advanceUntilIdle()
        val first = shoot(viewModel)
        advanceUntilIdle()

        now += 20_000
        here = myDinh
        val second = shoot(viewModel)
        advanceUntilIdle()

        assertEquals(hoGuom, viewModel.pointOf(first))
        assertEquals(hoGuom, viewModel.pointOf(second))
        assertTrue(viewModel.state.value.locationUpdatedImageIds.isEmpty())
    }

    @Test
    fun `move - session fix ages from when the device measured it`() = runTest {
        mode(true)
        val location = ScriptedLocation { Outcome.Success(DeviceFix(hoGuom, accuracyMeters = 8.0, ageMillis = 40_000L)) }
        val viewModel = viewModel(location)
        viewModel.onAction(CaptureAction.WarmAutomaticLocation)
        advanceUntilIdle()
        shoot(viewModel)
        advanceUntilIdle()
        // A 40 s old cached fix is re-checked in the background instead of being trusted for 45 s more.
        assertTrue(location.requests.contains(CaptureViewModel.LOCATION_VERIFY_MAX_CACHE_AGE_MILLIS))
    }

    @Test
    fun `move - nearby fresh fix does not rewrite the photo`() = runTest {
        mode(true)
        var here = hoGuom
        val location = ScriptedLocation { Outcome.Success(DeviceFix(here, accuracyMeters = 8.0)) }
        val viewModel = viewModel(location)
        viewModel.onAction(CaptureAction.WarmAutomaticLocation)
        advanceUntilIdle()
        shoot(viewModel)
        advanceUntilIdle()
        now += 20_000
        here = GeoPoint(hoGuom.latitude + 0.0003, hoGuom.longitude)
        val second = shoot(viewModel)
        advanceUntilIdle()
        assertEquals(hoGuom, viewModel.pointOf(second))
        assertTrue(viewModel.state.value.locationUpdatedImageIds.isEmpty())
    }

    // Review TB2: đứng yên trong nhà, fix network ±400 m lệch 300 m không được dời ảnh GPS ±10 m.
    @Test
    fun `move - standing still a rough network fix does not move a precise photo`() = runTest {
        mode(true)
        var next = DeviceFix(hoGuom, accuracyMeters = 10.0, provider = "gps")
        val location = ScriptedLocation { Outcome.Success(next) }
        val viewModel = viewModel(location)
        viewModel.onAction(CaptureAction.WarmAutomaticLocation)
        advanceUntilIdle()
        shoot(viewModel)
        advanceUntilIdle()
        now += 20_000
        next = DeviceFix(GeoPoint(hoGuom.latitude + 0.0027, hoGuom.longitude), accuracyMeters = 400.0, provider = "network")
        val second = shoot(viewModel)
        advanceUntilIdle()
        assertTrue(location.requests.contains(CaptureViewModel.LOCATION_VERIFY_MAX_CACHE_AGE_MILLIS))
        assertEquals(hoGuom, viewModel.pointOf(second))
        assertTrue(viewModel.state.value.locationUpdatedImageIds.isEmpty())
    }

    @Test
    fun `move - correction acceptance rules`() {
        assertFalse(isCorrectionFixAcceptable(10.0, 400.0))
        assertTrue(isCorrectionFixAcceptable(10.0, 35.0))
        assertTrue(isCorrectionFixAcceptable(2_000.0, 2_000.0))
        assertEquals(410.0, correctionThresholdMeters(10.0, 400.0), 0.0)
        assertEquals(100.0, correctionThresholdMeters(8.0, 8.0), 0.0)
        assertTrue(distanceMeters(hoGuom, myDinh) > correctionThresholdMeters(8.0, 8.0))
    }

    // Lỗi trên RMX3370: làm nóng A lúc mở màn, ảnh 1 sau 5 s (kiểm chứng ra A), nguồn chuyển B, ảnh 2 sau 7 s.
    // Kiểm chứng của ảnh 1 đã xong trước khi chụp ảnh 2 nên không được dùng lại cho ảnh 2.
    @Test
    fun `move - device log scenario corrects the second photo only in new mode`() = runTest {
        for (optimized in listOf(true, false)) {
            mode(optimized)
            val samples = mutableListOf<com.billlocket.app.perf.PerfStats.Sample>()
            com.billlocket.app.perf.PerfStats.listener = { samples += it }
            try {
                var here = hoGuom
                val location = ScriptedLocation { Outcome.Success(DeviceFix(here, accuracyMeters = 8.0, provider = "fused")) }
                val viewModel = viewModel(location)
                viewModel.onAction(CaptureAction.WarmAutomaticLocation)
                advanceUntilIdle()
                now += 5_041
                val first = shoot(viewModel)
                advanceUntilIdle()
                here = myDinh
                now += 7_000
                val second = shoot(viewModel)
                advanceUntilIdle()

                assertEquals(hoGuom, viewModel.pointOf(first))
                val corrections = samples.filter { it.operation == "vị trí: đã sửa" }
                if (optimized) {
                    assertEquals(myDinh, viewModel.pointOf(second))
                    assertEquals(1, corrections.size)
                    assertTrue(corrections.single().rows in 7_800..8_000)
                    assertEquals(2, location.requests.count { it == CaptureViewModel.LOCATION_VERIFY_MAX_CACHE_AGE_MILLIS })
                } else {
                    assertEquals(hoGuom, viewModel.pointOf(second))
                    assertTrue(corrections.isEmpty())
                }
            } finally {
                com.billlocket.app.perf.PerfStats.listener = null
            }
        }
    }

    // Review T3: cả loạt ảnh dùng chung một lần lấy fix kiểm chứng.
    @Test
    fun `move - a burst of photos shares one verification request`() = runTest {
        for (optimized in listOf(true, false)) {
            mode(optimized)
            var here = hoGuom
            val location = ScriptedLocation { Outcome.Success(DeviceFix(here, accuracyMeters = 8.0)) }
            val viewModel = viewModel(location)
            viewModel.onAction(CaptureAction.WarmAutomaticLocation)
            advanceUntilIdle()
            shoot(viewModel)
            advanceUntilIdle()
            now += 20_000
            here = myDinh
            val burst = List(3) { shoot(viewModel) }
            advanceUntilIdle()
            val verifyCalls = location.requests.count { it == CaptureViewModel.LOCATION_VERIFY_MAX_CACHE_AGE_MILLIS }
            assertEquals(if (optimized) 1 else 0, verifyCalls)
            burst.forEach { assertEquals(if (optimized) myDinh else hoGuom, viewModel.pointOf(it)) }
        }
    }

    // Case 4: chỉ có quyền vị trí gần đúng.
    @Test
    fun `coarse - new mode stores the approximate accuracy`() = runTest {
        mode(true)
        val location = ScriptedLocation { Outcome.Success(DeviceFix(hoGuom, accuracyMeters = 2_000.0, provider = "network")) }
        val store = FakeDraftStore()
        val viewModel = viewModel(location, store)
        advanceUntilIdle()
        val staged = shoot(viewModel)
        advanceUntilIdle()
        val image = viewModel.state.value.images.single { it.id == staged.imageId.value }
        assertEquals(2_000.0, image.confirmedLocation?.accuracyMeters ?: 0.0, 0.0)
        assertEquals(2_000.0, store.value?.images?.single()?.confirmedLocation?.accuracyMeters ?: 0.0, 0.0)
        assertEquals("2 km", formatAccuracyRadius(2_000.0, Locale.US))
        assertEquals("1.5 km", formatAccuracyRadius(1_480.0, Locale.US))
        assertEquals("800 m", formatAccuracyRadius(803.0, Locale.US))
    }

    @Test
    fun `coarse - legacy mode does not store accuracy`() = runTest {
        mode(false)
        val location = ScriptedLocation { Outcome.Success(DeviceFix(hoGuom, accuracyMeters = 30.0)) }
        val viewModel = viewModel(location)
        advanceUntilIdle()
        val staged = shoot(viewModel)
        advanceUntilIdle()
        assertNull(viewModel.state.value.images.single { it.id == staged.imageId.value }.confirmedLocation?.accuracyMeters)
    }

    @Test
    fun `coarse - permission denied is not retried in new mode`() = runTest {
        mode(true)
        val location = ScriptedLocation { Outcome.Failure(DomainFailure.PermissionDenied("location", false)) }
        val viewModel = viewModel(location)
        advanceUntilIdle()
        val staged = shoot(viewModel)
        advanceTimeBy(60_000)
        runCurrent()
        assertTrue("calls=${location.requests.size}", location.requests.size <= 3)
        assertEquals(CaptureLocationStatus.Unavailable, viewModel.state.value.locationStatusByImageId[staged.imageId.value])
    }

    @Test
    fun `coarse - legacy mode also stops after the first failure`() = runTest {
        mode(false)
        val location = ScriptedLocation { Outcome.Failure(DomainFailure.PermissionDenied("location", false)) }
        val viewModel = viewModel(location)
        advanceUntilIdle()
        val staged = shoot(viewModel)
        advanceUntilIdle()
        assertEquals(CaptureLocationStatus.Unavailable, viewModel.state.value.locationStatusByImageId[staged.imageId.value])
    }

    // Case 5: tắt định vị, chụp, rồi bật lại muộn (sau khi 8 lần thử nhanh đã hết).
    @Test
    fun `late enable - new mode attaches as soon as location is turned back on`() = runTest {
        mode(true)
        var enabled = false
        val location = ScriptedLocation { if (enabled) Outcome.Success(DeviceFix(hoGuom, 20.0)) else disabled }
        val viewModel = viewModel(location)
        viewModel.onAction(CaptureAction.WarmAutomaticLocation)
        advanceUntilIdle()
        val first = shoot(viewModel)
        val second = shoot(viewModel)
        advanceTimeBy(40_000)
        runCurrent()
        assertEquals(CaptureLocationStatus.Unavailable, viewModel.state.value.locationStatusByImageId[first.imageId.value])

        enabled = true
        location.settings.emit(Unit)
        runCurrent()

        assertEquals(hoGuom, viewModel.pointOf(first))
        assertEquals(hoGuom, viewModel.pointOf(second))
        assertEquals(CaptureLocationStatus.Attached, viewModel.state.value.locationStatusByImageId[second.imageId.value])
        viewModel.onAction(CaptureAction.ToggleAutomaticLocation)
        runCurrent()
    }

    @Test
    fun `late enable - legacy mode leaves the photos without location`() = runTest {
        mode(false)
        var enabled = false
        val location = ScriptedLocation { if (enabled) Outcome.Success(DeviceFix(hoGuom, 20.0)) else disabled }
        val viewModel = viewModel(location)
        viewModel.onAction(CaptureAction.WarmAutomaticLocation)
        advanceUntilIdle()
        val first = shoot(viewModel)
        val second = shoot(viewModel)
        advanceTimeBy(40_000)
        runCurrent()

        enabled = true
        location.settings.emit(Unit)
        advanceUntilIdle()

        assertNull(viewModel.pointOf(first))
        assertNull(viewModel.pointOf(second))
        assertEquals(CaptureLocationStatus.Unavailable, viewModel.state.value.locationStatusByImageId[second.imageId.value])
    }

    @Test
    fun `late enable - tapping the unavailable row retries in new mode only`() = runTest {
        for (optimized in listOf(true, false)) {
            mode(optimized)
            var enabled = false
            val location = ScriptedLocation { if (enabled) Outcome.Success(DeviceFix(hoGuom, 20.0)) else disabled }
            val viewModel = viewModel(location)
            advanceUntilIdle()
            val staged = shoot(viewModel)
            advanceTimeBy(40_000)
            runCurrent()
            assertEquals(optimized, viewModel.state.value.canRetryLocation)
            enabled = true
            viewModel.onAction(CaptureAction.RetryLocation(staged.imageId.value))
            runCurrent()
            if (optimized) assertEquals(hoGuom, viewModel.pointOf(staged)) else assertNull(viewModel.pointOf(staged))
            viewModel.onAction(CaptureAction.ToggleAutomaticLocation)
            runCurrent()
        }
    }

    @Test
    fun `resume with revoked permission turns the chip off in new mode only`() = runTest {
        for (optimized in listOf(true, false)) {
            mode(optimized)
            val viewModel = viewModel(ScriptedLocation { Outcome.Success(DeviceFix(hoGuom, 8.0)) })
            advanceUntilIdle()
            assertTrue(viewModel.state.value.autoLocationEnabled)
            viewModel.onAction(CaptureAction.LocationPermissionRechecked(false))
            runCurrent()
            assertEquals(!optimized, viewModel.state.value.autoLocationEnabled)
        }
    }
}
