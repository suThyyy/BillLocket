package com.billlocket.app.feature.transaction

import com.billlocket.app.domain.model.DraftId
import com.billlocket.app.domain.model.GeoPoint
import com.billlocket.app.domain.port.NormalizedMedia
import com.billlocket.app.domain.port.StagedMedia
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.feature.capture.CaptureAction
import com.billlocket.app.feature.capture.CaptureEffect
import com.billlocket.app.feature.capture.CaptureLocationChoice
import com.billlocket.app.feature.capture.CaptureLocationStatus
import com.billlocket.app.feature.capture.CaptureViewModel
import com.billlocket.app.feature.location.DeviceLocationPort
import com.billlocket.app.perf.PerfFlags
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CaptureOptimizedFlowTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Before
    fun optimizedMode() {
        PerfFlags.overrideCaptureOptimized(true)
        PerfFlags.overrideLocationOptimized(true)
    }

    @After
    fun restore() {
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

    private suspend fun TestScope.shoot(viewModel: CaptureViewModel): StagedMedia {
        val effect = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        viewModel.onAction(CaptureAction.TakePhoto)
        advanceUntilIdle()
        val pending = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        if (!effect.isCompleted) viewModel.onAction(CaptureAction.LocationPermissionChanged(true))
        advanceUntilIdle()
        val request = (if (effect.isCompleted) effect.await() else pending.await()) as CaptureEffect.CapturePhoto
        pending.cancel()
        viewModel.onAction(CaptureAction.PhotoCaptured(request.staged))
        return request.staged
    }

    @Test
    fun `shutter unlocks before the photo is normalized`() = runTest {
        val media = GatedMediaStore()
        val viewModel = createTestViewModel(media = media, locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()

        shoot(viewModel)
        runCurrent()

        assertFalse(viewModel.state.value.isProcessing)
        assertEquals(1, viewModel.state.value.pendingImageCount)
        assertTrue(viewModel.state.value.images.isEmpty())

        media.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(0, viewModel.state.value.pendingImageCount)
        assertEquals(1, viewModel.state.value.images.size)
    }

    @Test
    fun `shutter unlocks when the sensor capture starts before the file is saved`() = runTest {
        val viewModel = createTestViewModel(locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()
        val effect = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        viewModel.onAction(CaptureAction.TakePhoto)
        advanceUntilIdle()
        val staged = (effect.await() as CaptureEffect.CapturePhoto).staged
        assertTrue(viewModel.state.value.isProcessing)

        viewModel.onAction(CaptureAction.ShutterReleased(staged))
        assertFalse(viewModel.state.value.isProcessing)
        assertEquals(1, viewModel.state.value.pendingImageCount)

        viewModel.onAction(CaptureAction.PhotoCaptured(staged))
        advanceUntilIdle()
        assertEquals(0, viewModel.state.value.pendingImageCount)
        assertEquals(1, viewModel.state.value.images.size)
    }

    @Test
    fun `failed capture after shutter release clears the pending tile`() = runTest {
        val viewModel = createTestViewModel(locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()
        val effect = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        viewModel.onAction(CaptureAction.TakePhoto)
        advanceUntilIdle()
        val staged = (effect.await() as CaptureEffect.CapturePhoto).staged
        viewModel.onAction(CaptureAction.ShutterReleased(staged))
        viewModel.onAction(CaptureAction.CaptureFailed(staged))
        advanceUntilIdle()
        assertEquals(0, viewModel.state.value.pendingImageCount)
        assertTrue(viewModel.state.value.images.isEmpty())
    }

    @Test
    fun `continue waits for background normalization`() = runTest {
        val media = GatedMediaStore()
        val store = FakeDraftStore()
        val viewModel = createTestViewModel(store = store, media = media, locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()
        shoot(viewModel)
        runCurrent()

        val navigation = async { viewModel.effects.first { it is CaptureEffect.NavigateEditor } }
        viewModel.onAction(CaptureAction.Continue)
        runCurrent()
        assertFalse(navigation.isCompleted)

        media.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(DraftId("draft-1"), (navigation.await() as CaptureEffect.NavigateEditor).draftId)
        assertEquals(1, store.value?.images?.size)
    }

    @Test
    fun `failed first fix is retried and backfills the earlier photo`() = runTest {
        var calls = 0
        val location = object : DeviceLocationPort {
            override suspend fun current(): Outcome<GeoPoint> {
                calls++
                return if (calls <= 2) Outcome.Failure(DomainFailure.StorageUnavailable("location_unavailable"))
                else Outcome.Success(GeoPoint(21.0, 105.8))
            }
        }
        val store = FakeDraftStore()
        val viewModel = createTestViewModel(
            store = store,
            locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.ENABLED),
            deviceLocation = location,
        )
        advanceUntilIdle()

        val staged = shoot(viewModel)
        advanceUntilIdle()

        val id = staged.imageId.value
        assertEquals(CaptureLocationStatus.Attached, viewModel.state.value.locationStatusByImageId[id])
        assertEquals(21.0, viewModel.state.value.images.single().confirmedLocation!!.point.latitude, 0.0)
        assertNotNull(store.value?.images?.single()?.confirmedLocation)
    }

    @Test
    fun `next photo in the session reuses the fix without asking again`() = runTest {
        var calls = 0
        val location = object : DeviceLocationPort {
            override suspend fun current(): Outcome<GeoPoint> {
                calls++
                return Outcome.Success(GeoPoint(21.0, 105.8))
            }
        }
        val viewModel = createTestViewModel(
            locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.ENABLED),
            deviceLocation = location,
        )
        advanceUntilIdle()
        shoot(viewModel)
        advanceUntilIdle()
        val callsAfterFirst = calls

        shoot(viewModel)
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.images.size)
        assertTrue(viewModel.state.value.images.all { it.confirmedLocation != null })
        assertTrue(calls <= callsAfterFirst + 1)
    }

    @Test
    fun `location chip re-enables location without taking a photo`() = runTest {
        val preference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED)
        val viewModel = createTestViewModel(locationPreference = preference)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.autoLocationEnabled)

        val permission = async { viewModel.effects.first() }
        viewModel.onAction(CaptureAction.ToggleAutomaticLocation)
        advanceUntilIdle()
        assertEquals(CaptureEffect.LaunchLocationPermission, permission.await())
        assertEquals(CaptureLocationChoice.DISABLED, preference.get())

        val next = async { viewModel.effects.first() }
        viewModel.onAction(CaptureAction.LocationPermissionChanged(true))
        advanceUntilIdle()
        assertFalse(next.isCompleted)
        next.cancel()
        assertEquals(CaptureLocationChoice.ENABLED, preference.get())
        assertTrue(viewModel.state.value.autoLocationEnabled)
        assertFalse(viewModel.state.value.isProcessing)
    }

    @Test
    fun `dismissing the consent dialog does not disable location forever`() = runTest {
        val preference = FakeCaptureLocationPreference(CaptureLocationChoice.UNKNOWN)
        val viewModel = createTestViewModel(locationPreference = preference)
        advanceUntilIdle()

        viewModel.onAction(CaptureAction.TakePhoto)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.showLocationConsent)

        viewModel.onAction(CaptureAction.DismissLocationConsent)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showLocationConsent)
        assertEquals(CaptureLocationChoice.UNKNOWN, preference.get())
    }

    @Test
    fun `chip denied permanently opens settings and keeps location off`() = runTest {
        val preference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED)
        val viewModel = createTestViewModel(locationPreference = preference)
        advanceUntilIdle()
        val permission = async { viewModel.effects.first() }
        viewModel.onAction(CaptureAction.ToggleAutomaticLocation)
        advanceUntilIdle()
        assertEquals(CaptureEffect.LaunchLocationPermission, permission.await())
        val settings = async { viewModel.effects.first() }
        viewModel.onAction(CaptureAction.LocationPermissionChanged(granted = false, permanentlyDenied = true))
        advanceUntilIdle()
        assertEquals(CaptureEffect.OpenAppSettings, settings.await())
        assertEquals(CaptureLocationChoice.DISABLED, preference.get())
        assertFalse(viewModel.state.value.autoLocationEnabled)
    }

    @Test
    fun `turning location off while a fix is pending leaves the photo without location`() = runTest {
        val gate = CompletableDeferred<Outcome<GeoPoint>>()
        val location = object : DeviceLocationPort {
            override suspend fun current(): Outcome<GeoPoint> = gate.await()
        }
        val preference = FakeCaptureLocationPreference(CaptureLocationChoice.ENABLED)
        val viewModel = createTestViewModel(locationPreference = preference, deviceLocation = location)
        advanceUntilIdle()
        viewModel.onAction(CaptureAction.PermissionChanged(true))
        viewModel.onAction(CaptureAction.LocationPermissionChanged(true))
        advanceUntilIdle()
        val staged = shoot(viewModel)
        runCurrent()
        viewModel.onAction(CaptureAction.ToggleAutomaticLocation)
        gate.complete(Outcome.Success(GeoPoint(21.0, 105.8)))
        advanceUntilIdle()

        assertEquals(CaptureLocationChoice.DISABLED, preference.get())
        assertEquals(null, viewModel.state.value.images.single().confirmedLocation)
        assertEquals(CaptureLocationStatus.Unavailable, viewModel.state.value.locationStatusByImageId[staged.imageId.value])
    }

    @Test
    fun `import counts photos still processing toward the limit`() = runTest {
        val media = GatedMediaStore()
        val viewModel = createTestViewModel(media = media, locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()
        repeat(3) { shoot(viewModel); runCurrent() }
        assertEquals(3, viewModel.state.value.pendingImageCount)

        viewModel.onAction(CaptureAction.ImagesPicked((1..10).map { "content://media/import-$it" }))
        runCurrent()
        media.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(10, viewModel.state.value.images.size)
    }

    @Test
    fun `continue tapped twice navigates once and discard cancels it`() = runTest {
        val media = GatedMediaStore()
        val viewModel = createTestViewModel(media = media, locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()
        shoot(viewModel)
        runCurrent()

        val effects = mutableListOf<CaptureEffect>()
        val collector = launch { viewModel.effects.collect { effects += it } }
        viewModel.onAction(CaptureAction.Continue)
        viewModel.onAction(CaptureAction.Continue)
        runCurrent()
        assertTrue(viewModel.state.value.isContinuing)
        viewModel.onAction(CaptureAction.DiscardDraft)
        media.gate.complete(Unit)
        advanceUntilIdle()
        collector.cancel()

        assertTrue(effects.none { it is CaptureEffect.NavigateEditor })
        assertTrue(effects.contains(CaptureEffect.NavigateBack))
    }

    @Test
    fun `failed earlier capture does not unlock the shutter of the next one`() = runTest {
        val viewModel = createTestViewModel(locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()
        val first = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        viewModel.onAction(CaptureAction.TakePhoto)
        advanceUntilIdle()
        val staged1 = (first.await() as CaptureEffect.CapturePhoto).staged
        viewModel.onAction(CaptureAction.ShutterReleased(staged1))

        val second = async { viewModel.effects.first { it is CaptureEffect.CapturePhoto } }
        viewModel.onAction(CaptureAction.TakePhoto)
        advanceUntilIdle()
        second.await()
        assertTrue(viewModel.state.value.isProcessing)

        viewModel.onAction(CaptureAction.CaptureFailed(staged1))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isProcessing)
        assertEquals(0, viewModel.state.value.pendingImageCount)
    }

    @Test
    fun `back with a photo still processing asks before discarding`() = runTest {
        val media = GatedMediaStore()
        val viewModel = createTestViewModel(media = media, locationPreference = FakeCaptureLocationPreference(CaptureLocationChoice.DISABLED))
        advanceUntilIdle()
        shoot(viewModel)
        runCurrent()
        viewModel.onAction(CaptureAction.Back)
        runCurrent()
        assertTrue(viewModel.state.value.showDiscardConfirmation)
        media.gate.complete(Unit)
        advanceUntilIdle()
    }
}
