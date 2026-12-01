package com.billlocket.app.feature.capture

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billlocket.app.domain.model.DraftId
import com.billlocket.app.perf.PerfFlags
import com.billlocket.app.perf.PerfMemory
import com.billlocket.app.perf.PerfStats
import com.billlocket.app.domain.port.MediaImageId
import com.billlocket.app.domain.port.MediaOperationId
import com.billlocket.app.domain.port.MediaStorePort
import com.billlocket.app.domain.port.StagedMedia
import com.billlocket.app.domain.model.LocationSource
import com.billlocket.app.domain.model.PhotoLocation
import com.billlocket.app.domain.port.Clock
import com.billlocket.app.domain.result.DomainFailure
import com.billlocket.app.domain.result.Outcome
import com.billlocket.app.domain.result.map
import com.billlocket.app.feature.transaction.draft.DraftImage
import com.billlocket.app.feature.transaction.draft.TransactionDraft
import com.billlocket.app.feature.transaction.draft.TransactionDraftStore
import com.billlocket.app.feature.location.DeviceLocationPort
import com.billlocket.app.feature.location.correctionThresholdMeters
import com.billlocket.app.feature.location.distanceMeters
import com.billlocket.app.feature.location.isCorrectionFixAcceptable
import com.billlocket.app.feature.location.logPerfLocation
import com.billlocket.app.domain.model.GeoPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

internal const val MAX_CAPTURE_IMAGES = 10

enum class CameraPermissionState { UNKNOWN, GRANTED, DENIED, DENIED_PERMANENTLY }
enum class CameraLens { BACK, FRONT }

sealed interface CaptureLocationStatus {
    data object NotRequested : CaptureLocationStatus
    data object Resolving : CaptureLocationStatus
    data object Attached : CaptureLocationStatus
    data object Unavailable : CaptureLocationStatus
}

data class CaptureState(
    val draftId: DraftId,
    val permission: CameraPermissionState = CameraPermissionState.UNKNOWN,
    val cameraAvailable: Boolean = true,
    val frontCameraAvailable: Boolean = true,
    val flashAvailable: Boolean = true,
    val lens: CameraLens = CameraLens.BACK,
    val flashEnabled: Boolean = false,
    val zoomLinear: Float = 0f,
    val images: List<DraftImage> = emptyList(),
    val isProcessing: Boolean = false,
    val pendingImageCount: Int = 0,
    val isContinuing: Boolean = false,
    val canSwitchCamera: Boolean = true,
    val captureOptimized: Boolean = true,
    val errorMessage: String? = null,
    val showDiscardConfirmation: Boolean = false,
    val showLocationConsent: Boolean = false,
    val autoLocationEnabled: Boolean = false,
    val locationStatusByImageId: Map<String, CaptureLocationStatus> = emptyMap(),
    val locationPermissionDeniedNotice: Boolean = false,
    val locationUpdatedImageIds: Set<String> = emptySet(),
    val canRetryLocation: Boolean = false,
)

sealed interface CaptureAction {
    data class PermissionChanged(val granted: Boolean, val permanentlyDenied: Boolean = false) : CaptureAction
    data class CapabilitiesChanged(
        val cameraAvailable: Boolean,
        val frontCameraAvailable: Boolean,
        val flashAvailable: Boolean,
    ) : CaptureAction
    data object RequestCameraPermission : CaptureAction
    data object PickImages : CaptureAction
    data class ImagesPicked(val uris: List<String>) : CaptureAction
    data object TakePhoto : CaptureAction
    data object ShutterTapIgnored : CaptureAction
    data object EnableAutomaticLocation : CaptureAction
    data object DisableAutomaticLocation : CaptureAction
    data object WarmAutomaticLocation : CaptureAction
    data class LocationPermissionChanged(val granted: Boolean, val permanentlyDenied: Boolean = false) : CaptureAction
    data class LocationPermissionRechecked(val granted: Boolean) : CaptureAction
    data class RetryLocation(val imageId: String) : CaptureAction
    data class ShutterReleased(val staged: StagedMedia) : CaptureAction
    data class PhotoCaptured(val staged: StagedMedia) : CaptureAction
    data class CaptureFailed(val staged: StagedMedia) : CaptureAction
    data object ToggleLens : CaptureAction
    data object ToggleFlash : CaptureAction
    data class ZoomChanged(val value: Float) : CaptureAction
    data class RemoveImage(val id: String) : CaptureAction
    data class MoveImage(val from: Int, val to: Int) : CaptureAction
    data object Continue : CaptureAction
    data object Back : CaptureAction
    data object KeepDraft : CaptureAction
    data object DiscardDraft : CaptureAction
    data object DismissLocationNotice : CaptureAction
    data object DismissLocationConsent : CaptureAction
    data object ToggleAutomaticLocation : CaptureAction
}

sealed interface CaptureEffect {
    data object LaunchCameraPermission : CaptureEffect
    data object OpenAppSettings : CaptureEffect
    data object LaunchPhotoPicker : CaptureEffect
    data object LaunchLocationPermission : CaptureEffect
    data class CapturePhoto(val staged: StagedMedia, val output: File) : CaptureEffect
    data class NavigateEditor(val draftId: DraftId) : CaptureEffect
    data object NavigateBack : CaptureEffect
}

@HiltViewModel
class CaptureViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val draftStore: TransactionDraftStore,
    private val mediaStore: MediaStorePort,
    private val captureTarget: CameraCaptureTarget,
    private val photoImportSource: PhotoImportSource,
    private val deviceLocation: DeviceLocationPort,
    private val locationPreference: CaptureLocationPreference,
    private val clock: Clock,
) : ViewModel() {
    private val draftId = DraftId(checkNotNull(savedStateHandle["draftId"]))
    private val optimized = PerfFlags.captureOptimized
    private val modeLabel = if (optimized) "MỚI" else "CŨ"
    private val locationOptimized = PerfFlags.locationOptimized
    private val locationMode = if (locationOptimized) "MỚI" else "CŨ"
    private val _state = MutableStateFlow(CaptureState(draftId, canRetryLocation = locationOptimized, captureOptimized = optimized))
    val state = _state.asStateFlow()
    private val effectChannel = Channel<CaptureEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val draft = draftStore.load(draftId) ?: newDraft()
            val verified = draft.images.map { image ->
                val staged = image.stagedMedia()
                if (staged != null && mediaStore.inspectDraft(staged) is Outcome.Failure) image.copy(isMissing = true) else image
            }
            val restored = draft.copy(images = verified)
            draftStore.save(restored)
            val initialStatusMap = restored.images.associate { image ->
                image.id to if (image.confirmedLocation != null) CaptureLocationStatus.Attached else CaptureLocationStatus.NotRequested
            }
            _state.update { current ->
                current.copy(
                    images = restored.images,
                    autoLocationEnabled = locationPreference.get() == CaptureLocationChoice.ENABLED,
                    locationStatusByImageId = initialStatusMap,
                )
            }
        }
    }

    fun onAction(action: CaptureAction) {
        when (action) {
            is CaptureAction.PermissionChanged -> _state.update {
                it.copy(
                    permission = when {
                        action.granted -> CameraPermissionState.GRANTED
                        action.permanentlyDenied -> CameraPermissionState.DENIED_PERMANENTLY
                        else -> CameraPermissionState.DENIED
                    },
                )
            }
            is CaptureAction.CapabilitiesChanged -> _state.update {
                it.copy(
                    cameraAvailable = action.cameraAvailable,
                    frontCameraAvailable = action.frontCameraAvailable,
                    flashAvailable = action.flashAvailable,
                    lens = if (action.frontCameraAvailable) it.lens else CameraLens.BACK,
                    flashEnabled = it.flashEnabled && action.flashAvailable,
                )
            }
            CaptureAction.RequestCameraPermission -> emit(
                if (_state.value.permission == CameraPermissionState.DENIED_PERMANENTLY) {
                    CaptureEffect.OpenAppSettings
                } else CaptureEffect.LaunchCameraPermission,
            )
            CaptureAction.PickImages -> if (canAddImages()) emit(CaptureEffect.LaunchPhotoPicker)
            is CaptureAction.ImagesPicked -> importImages(action.uris)
            CaptureAction.TakePhoto -> if (canAddImages()) {
                when (locationPreference.get()) {
                    CaptureLocationChoice.UNKNOWN -> {
                        captureAfterLocationPermission = true
                        _state.update { it.copy(showLocationConsent = true) }
                    }
                    CaptureLocationChoice.ENABLED -> {
                        captureAfterLocationPermission = true
                        emit(CaptureEffect.LaunchLocationPermission)
                    }
                    CaptureLocationChoice.DISABLED -> prepareCapture()
                }
            }
            CaptureAction.ShutterTapIgnored -> recordIgnoredShutterTap()
            CaptureAction.DismissLocationConsent -> {
                captureAfterLocationPermission = false
                _state.update { it.copy(showLocationConsent = false) }
            }
            CaptureAction.ToggleAutomaticLocation -> if (_state.value.autoLocationEnabled) {
                locationPreference.set(CaptureLocationChoice.DISABLED)
                stopLocationWork()
                _state.update { it.copy(autoLocationEnabled = false) }
            } else {
                captureAfterLocationPermission = false
                enableLocationAfterPermission = true
                _state.update { it.copy(locationPermissionDeniedNotice = false) }
                emit(CaptureEffect.LaunchLocationPermission)
            }
            CaptureAction.EnableAutomaticLocation -> {
                captureAfterLocationPermission = true
                locationPreference.set(CaptureLocationChoice.ENABLED)
                _state.update { it.copy(showLocationConsent = false, autoLocationEnabled = true, locationPermissionDeniedNotice = false) }
                emit(CaptureEffect.LaunchLocationPermission)
            }
            CaptureAction.DisableAutomaticLocation -> {
                locationPreference.set(CaptureLocationChoice.DISABLED)
                stopLocationWork()
                _state.update { it.copy(showLocationConsent = false, autoLocationEnabled = false) }
                prepareCapture()
            }
            CaptureAction.WarmAutomaticLocation -> warmAutomaticLocation()
            is CaptureAction.LocationPermissionChanged -> {
                if (enableLocationAfterPermission) {
                    enableLocationAfterPermission = false
                    if (action.granted) locationPreference.set(CaptureLocationChoice.ENABLED)
                    else if (action.permanentlyDenied) emit(CaptureEffect.OpenAppSettings)
                }
                if (!action.granted) {
                    locationPreference.set(CaptureLocationChoice.DISABLED)
                    stopLocationWork()
                    _state.update { it.copy(autoLocationEnabled = false, locationPermissionDeniedNotice = true) }
                } else {
                    _state.update {
                        it.copy(
                            locationPermissionDeniedNotice = false,
                            autoLocationEnabled = locationPreference.get() == CaptureLocationChoice.ENABLED,
                        )
                    }
                    if (locationPreference.get() == CaptureLocationChoice.ENABLED) {
                        warmAutomaticLocation()
                    }
                }
                if (captureAfterLocationPermission) {
                    captureAfterLocationPermission = false
                    prepareCapture()
                }
            }
            is CaptureAction.LocationPermissionRechecked -> recheckLocationPermission(action.granted)
            is CaptureAction.RetryLocation -> retryLocation(action.imageId)
            CaptureAction.DismissLocationNotice -> _state.update { it.copy(locationPermissionDeniedNotice = false) }
            is CaptureAction.ShutterReleased -> if (!discarding) {
                capturedAtNanos.putIfAbsent(action.staged.imageId.value, System.nanoTime())
                if (optimized) releaseShutter(action.staged)
            }
            is CaptureAction.PhotoCaptured -> {
                inFlightCaptures.remove(action.staged.imageId.value)
                syncCanSwitchCamera()
                val attach = locationEnabled()
                if (discarding) {
                    viewModelScope.launch { mediaStore.discardStaged(action.staged) }
                } else if (optimized || action.staged.imageId.value in releasedShutters) {
                    releaseShutter(action.staged)
                    normalizeInBackground(action.staged, attach)
                } else {
                    capturedAtNanos.putIfAbsent(action.staged.imageId.value, System.nanoTime())
                    normalizeAndAdd(action.staged, attachCurrentLocation = attach)
                }
            }
            is CaptureAction.CaptureFailed -> viewModelScope.launch {
                inFlightCaptures.remove(action.staged.imageId.value)
                syncCanSwitchCamera()
                capturedAtNanos.remove(action.staged.imageId.value)
                val released = releasedShutters.remove(action.staged.imageId.value)
                removeSnapshot(action.staged.imageId.value, cancelJob = true)
                mediaStore.discardStaged(action.staged)
                if (released) {
                    val remainingPending = (_state.value.pendingImageCount - 1).coerceAtLeast(0)
                    onPostShutterCaptureFailed(remainingPending)
                    _state.update { it.copy(pendingImageCount = (it.pendingImageCount - 1).coerceAtLeast(0), errorMessage = "Không thể chụp ảnh") }
                } else {
                    shotStartedAtNanos = null
                    flushIgnoredShutterTaps()
                    if (burstReadyCount == 0 && _state.value.images.isEmpty() && _state.value.pendingImageCount == 0 && !isCaptureInFlight()) {
                        resetBurstTracking()
                    }
                    _state.update { it.copy(isProcessing = false, errorMessage = "Không thể chụp ảnh") }
                }
            }
            CaptureAction.ToggleLens -> if (_state.value.frontCameraAvailable && !isCaptureInFlight()) _state.update {
                it.copy(lens = if (it.lens == CameraLens.BACK) CameraLens.FRONT else CameraLens.BACK)
            }
            CaptureAction.ToggleFlash -> if (_state.value.flashAvailable && !isCaptureInFlight()) _state.update {
                it.copy(flashEnabled = !it.flashEnabled)
            }
            is CaptureAction.ZoomChanged -> _state.update { it.copy(zoomLinear = action.value.coerceIn(0f, 1f)) }
            is CaptureAction.RemoveImage -> removeImage(action.id)
            is CaptureAction.MoveImage -> moveImage(action.from, action.to)
            CaptureAction.Continue -> continueToEditor()
            CaptureAction.Back -> {
                val busy = _state.value.pendingImageCount > 0 || inFlightCaptures.isNotEmpty()
                if (_state.value.images.isEmpty() && !busy) discardAndNavigateBack()
                else _state.update { it.copy(showDiscardConfirmation = true) }
            }
            CaptureAction.KeepDraft -> _state.update { it.copy(showDiscardConfirmation = false) }
            CaptureAction.DiscardDraft -> discardAndNavigateBack()
        }
    }

    internal data class LocationWarmSnapshot(
        val job: Deferred<Outcome<CaptureFix>>? = null,
        val immediateResult: Outcome<CaptureFix>? = null,
        val shotAtEpochMillis: Long? = null,
    )

    /** [fixedAtEpochMillis] is when the device measured the fix, not when the app received it. */
    internal data class CaptureFix(
        val point: GeoPoint,
        val accuracyMeters: Double?,
        val fixedAtEpochMillis: Long,
        val provider: String?,
    )

    private var captureAfterLocationPermission = false
    private var enableLocationAfterPermission = false
    private var discarding = false
    private var continueJob: Job? = null
    private val inFlightCaptures = mutableMapOf<String, StagedMedia>()
    private var preparingCaptureCount = 0
    private val draftMutex = Mutex()
    private var shotStartedAtNanos: Long? = null
    private var burstStartedAtNanos: Long? = null
    private var burstProcessingStartNanos: Long? = null
    private var burstReadyCount = 0
    private var burstShutterCompleted = false
    private var ignoredShutterTaps = 0
    private var unreportedIgnoredTaps = 0
    private val capturedAtNanos = mutableMapOf<String, Long>()
    private val normalizeMutex = Mutex()
    private val releasedShutters = mutableSetOf<String>()
    private val pendingNormalizations = mutableMapOf<String, Pair<StagedMedia, Job>>()
    private var sessionFix: CaptureFix? = null
    private val awaitingSessionFix = linkedSetOf<String>()
    private var sessionRetryJob: Job? = null
    private var sessionRetryRequestInFlight = false
    private var settingsWatchJob: Job? = null
    private val locationVerifyJobs = mutableSetOf<Job>()
    private var sharedVerifyJob: Deferred<Outcome<CaptureFix>>? = null
    private var sharedVerifyStartedAt: Long? = null
    private var leftCaptureScreen = false

    private var warmGeneration: Long = 0L
    private var pendingLocationJob: Deferred<Outcome<CaptureFix>>? = null
    internal var lastWarmJob: Deferred<Outcome<CaptureFix>>? = null
    private var pendingLocationResult: Outcome<CaptureFix>? = null
    private var pendingLocationStartedAtEpochMillis: Long? = null
    internal val stagedLocationSnapshots = mutableMapOf<String, LocationWarmSnapshot>()
    private val activeLocationJobs = mutableMapOf<String, Deferred<Outcome<CaptureFix>>>()

    private fun removeSnapshot(imageId: String, cancelJob: Boolean = true): LocationWarmSnapshot? {
        val snapshot = stagedLocationSnapshots.remove(imageId)
        if (cancelJob) {
            snapshot?.job?.cancel()
        }
        return snapshot
    }

    private fun cancelAndClearSnapshots() {
        stagedLocationSnapshots.values.forEach { it.job?.cancel() }
        stagedLocationSnapshots.clear()
    }

    private fun warmAutomaticLocation() {
        if (locationPreference.get() != CaptureLocationChoice.ENABLED) return
        val now = clock.nowEpochMillis()
        val existing = pendingLocationJob
        val isFresh = existing != null &&
            !existing.isCancelled &&
            (existing.isActive || pendingLocationResult is Outcome.Success) &&
            pendingLocationStartedAtEpochMillis?.let { now - it <= LOCATION_PREFETCH_MAX_AGE_MILLIS } == true
        if (isFresh) return

        if (!locationOptimized && pendingLocationResult is Outcome.Failure &&
            pendingLocationStartedAtEpochMillis?.let { now - it <= LOCATION_PREFETCH_MAX_AGE_MILLIS } == true
        ) {
            return
        }

        existing?.cancel()
        pendingLocationResult = null
        pendingLocationStartedAtEpochMillis = now
        val generation = ++warmGeneration
        val job = viewModelScope.async(start = CoroutineStart.LAZY) {
            requestFix().also { outcome ->
                if (generation == warmGeneration) {
                    pendingLocationResult = outcome
                }
            }
        }
        pendingLocationJob = job
        lastWarmJob = job
        job.start()
    }

    private fun createLocationWarmSnapshot(): LocationWarmSnapshot {
        if (locationPreference.get() != CaptureLocationChoice.ENABLED) {
            return LocationWarmSnapshot(job = null, immediateResult = null)
        }
        val now = clock.nowEpochMillis()
        val isWarmSuccess = pendingLocationResult is Outcome.Success &&
            pendingLocationStartedAtEpochMillis?.let { now - it <= LOCATION_PREFETCH_MAX_AGE_MILLIS } == true

        if (isWarmSuccess) {
            val warm = (pendingLocationResult as Outcome.Success).value
            if (locationOptimized && now - warm.fixedAtEpochMillis > LOCATION_VERIFY_AFTER_AGE_MILLIS) sharedVerifyFix(now)
            return LocationWarmSnapshot(job = null, immediateResult = pendingLocationResult, shotAtEpochMillis = now)
        }
        freshSessionFix(now)?.let { session ->
            if (now - session.fixedAtEpochMillis > LOCATION_VERIFY_AFTER_AGE_MILLIS) sharedVerifyFix(now)
        }

        val inFlight = pendingLocationJob
        if (inFlight != null && !inFlight.isCompleted) {
            pendingLocationJob = null
            return LocationWarmSnapshot(job = inFlight, immediateResult = null, shotAtEpochMillis = now)
        }

        return LocationWarmSnapshot(job = null, immediateResult = null, shotAtEpochMillis = now)
    }

    private fun prepareCapture() = viewModelScope.launch {
        if (!canAddImages()) return@launch
        val now = System.nanoTime()
        if (burstStartedAtNanos == null && burstProcessingStartNanos == null && _state.value.images.isEmpty() && _state.value.pendingImageCount == 0 && !isCaptureInFlight()) {
            burstStartedAtNanos = now
            burstProcessingStartNanos = now
            burstReadyCount = 0
            burstShutterCompleted = false
            ignoredShutterTaps = 0
            unreportedIgnoredTaps = 0
        }
        shotStartedAtNanos = now
        _state.update { it.copy(isProcessing = true, canSwitchCamera = false, errorMessage = null) }
        if (locationPreference.get() == CaptureLocationChoice.ENABLED && freshSessionFix(clock.nowEpochMillis()) == null) {
            warmAutomaticLocation()
        }
        val snapshot = createLocationWarmSnapshot()
        preparingCaptureCount++
        val staged = try {
            when (val result = mediaStore.stageCapture(newOperationId(), MediaImageId(UUID.randomUUID().toString()))) {
                is Outcome.Failure -> {
                    snapshot.job?.cancel()
                    shotStartedAtNanos = null
                    flushIgnoredShutterTaps()
                    if (burstReadyCount == 0 && _state.value.images.isEmpty() && _state.value.pendingImageCount == 0 && inFlightCaptures.isEmpty()) {
                        resetBurstTracking()
                    }
                    _state.update { it.copy(isProcessing = false, errorMessage = "Không thể chuẩn bị ảnh") }
                    return@launch
                }
                is Outcome.Success -> {
                    inFlightCaptures[result.value.imageId.value] = result.value
                    result.value
                }
            }
        } finally {
            preparingCaptureCount = (preparingCaptureCount - 1).coerceAtLeast(0)
            syncCanSwitchCamera()
        }
        stagedLocationSnapshots[staged.imageId.value] = snapshot
        effectChannel.send(CaptureEffect.CapturePhoto(staged, captureTarget.outputFile(staged)))
    }

    private fun importImages(uris: List<String>) = viewModelScope.launch {
        _state.update { it.copy(isProcessing = true, errorMessage = null) }
        val remainingSlots = (MAX_CAPTURE_IMAGES - _state.value.images.size - _state.value.pendingImageCount).coerceAtLeast(0)
        uris.take(remainingSlots).forEach { raw ->
            val staged = when (val result = photoImportSource.stage(
                raw,
                newOperationId(),
                MediaImageId(UUID.randomUUID().toString()),
            )) {
                is Outcome.Failure -> return@forEach
                is Outcome.Success -> result.value
            }
            normalizeMutex.withLock { normalizeAndAddNow(staged, attachCurrentLocation = false, isImport = true) }
        }
        flushIgnoredShutterTaps()
        _state.update { it.copy(isProcessing = false) }
    }

    private fun canAddImages(): Boolean = _state.value.images.size + _state.value.pendingImageCount < MAX_CAPTURE_IMAGES

    private fun normalizeAndAdd(staged: StagedMedia, attachCurrentLocation: Boolean) = viewModelScope.launch {
        normalizeAndAddNow(staged, attachCurrentLocation, isImport = false)
    }

    private suspend fun normalizeAndAddNow(
        staged: StagedMedia,
        attachCurrentLocation: Boolean,
        isImport: Boolean = false,
    ) {
        val imageId = staged.imageId.value
        val snapshot = removeSnapshot(imageId, cancelJob = false)
        val attach = attachCurrentLocation && !isImport && locationEnabled()

        val succeeded = when (val result = PerfMemory.measureNative("capture.normalize") { mediaStore.normalize(staged) }) {
            is Outcome.Failure -> {
                mediaStore.discardStaged(staged)
                capturedAtNanos.remove(imageId)
                if (!isImport) {
                    if (optimized) {
                        val remainingPending = (_state.value.pendingImageCount - 1).coerceAtLeast(0)
                        onPostShutterCaptureFailed(remainingPending)
                    } else {
                        shotStartedAtNanos = null
                        flushIgnoredShutterTaps()
                        if (burstReadyCount == 0 && _state.value.images.isEmpty() && _state.value.pendingImageCount == 0 && !isCaptureInFlight()) {
                            resetBurstTracking()
                        }
                    }
                }
                _state.update { it.copy(isProcessing = keepProcessing(it.isProcessing), errorMessage = "Ảnh không hợp lệ hoặc quá lớn") }
                false
            }
            is Outcome.Success -> {
                val now = clock.nowEpochMillis()
                val warmedPoint = if (attach && snapshot?.immediateResult is Outcome.Success) {
                    (snapshot.immediateResult as Outcome.Success).value
                } else null
                val sessionPoint = if (warmedPoint == null && attach) freshSessionFix(now) else null
                // MỚI keeps the fresh request alive: it is what corrects a stale session fix.
                val pendingRefresh = if (sessionPoint != null && locationOptimized) snapshot?.job else null
                if (sessionPoint != null && !locationOptimized) snapshot?.job?.cancel()
                val immediatePoint = warmedPoint ?: sessionPoint

                if (immediatePoint != null) {
                    val confirmedLocation = photoLocation(immediatePoint, now)
                    val image = DraftImage.fromNormalized(result.value, mediaStore.previewUri(staged))
                        .copy(confirmedLocation = confirmedLocation)
                    updateImages(_state.value.images + image)
                    _state.update { current ->
                        current.copy(
                            isProcessing = keepProcessing(current.isProcessing),
                            locationStatusByImageId = current.locationStatusByImageId + (image.id to CaptureLocationStatus.Attached),
                        )
                    }
                    if (warmedPoint != null) rememberSessionFix(warmedPoint)
                    logAttach("gắn", image.id, immediatePoint, if (warmedPoint != null) "warm" else "session")
                    verifyAttachedFix(image.id, immediatePoint, pendingRefresh, shotAt = snapshot?.shotAtEpochMillis ?: now)
                    recordLocation(image.id, attached = true)
                } else {
                    if (!attach) snapshot?.job?.cancel()
                    val job = if (attach) snapshot?.job else null
                    val completedOutcome = if (job != null && job.isCompleted) {
                        runCatching { job.await() }.getOrNull()
                    } else null

                    if (completedOutcome is Outcome.Success) {
                        val confirmedLocation = photoLocation(completedOutcome.value, now)
                        val image = DraftImage.fromNormalized(result.value, mediaStore.previewUri(staged))
                            .copy(confirmedLocation = confirmedLocation)
                        updateImages(_state.value.images + image)
                        _state.update { current ->
                            current.copy(
                                isProcessing = keepProcessing(current.isProcessing),
                                locationStatusByImageId = current.locationStatusByImageId + (image.id to CaptureLocationStatus.Attached),
                            )
                        }
                        rememberSessionFix(completedOutcome.value)
                        logAttach("gắn", image.id, completedOutcome.value, "fresh")
                        verifyAttachedFix(image.id, completedOutcome.value, null, shotAt = snapshot?.shotAtEpochMillis ?: now)
                        recordLocation(image.id, attached = true)
                    } else {
                        val image = DraftImage.fromNormalized(result.value, mediaStore.previewUri(staged))
                        updateImages(_state.value.images + image)

                        val isJobInFlight = job != null && !job.isCompleted
                        val awaitSession = locationOptimized && attach && !isJobInFlight && !isPermissionDenied(completedOutcome)
                        val initialStatus = when {
                            isImport -> CaptureLocationStatus.NotRequested
                            !attach -> CaptureLocationStatus.Unavailable
                            isJobInFlight || awaitSession -> CaptureLocationStatus.Resolving
                            else -> CaptureLocationStatus.Unavailable
                        }

                        _state.update { current ->
                            current.copy(
                                isProcessing = keepProcessing(current.isProcessing),
                                locationStatusByImageId = current.locationStatusByImageId + (image.id to initialStatus),
                            )
                        }

                        if (isJobInFlight) {
                            attachWarmedLocation(image.id, job)
                        } else if (awaitSession) {
                            awaitSessionFix(image.id)
                        } else {
                            recordLocation(image.id, attached = false)
                        }
                    }
                }
                true
            }
        }
        if (succeeded && !isImport && !optimized) recordShot()
    }

    private fun attachWarmedLocation(
        imageId: String,
        locJob: Deferred<Outcome<CaptureFix>>,
    ) = viewModelScope.launch {
        activeLocationJobs[imageId] = locJob
        try {
            val timeout = if (locationOptimized) OPTIMIZED_WARMED_LOCATION_TIMEOUT_MILLIS else WARMED_LOCATION_TIMEOUT_MILLIS
            val outcome = withTimeoutOrNull(timeout) {
                runCatching { locJob.await() }.getOrNull()
            }

            if (_state.value.images.none { it.id == imageId }) {
                return@launch
            }

            when {
                !locationEnabled() -> {
                    recordLocation(imageId, attached = false)
                    markUnavailable(listOf(imageId))
                }
                outcome is Outcome.Success -> {
                    val confirmedLocation = photoLocation(outcome.value, clock.nowEpochMillis())
                    val capturedAt = capturedAtNanos[imageId]
                    if (applyLocation(imageId, confirmedLocation)) {
                        logAttach("gắn", imageId, outcome.value, "fresh")
                        verifyAttachedFix(imageId, outcome.value, null, capturedAt)
                    }
                    rememberSessionFix(outcome.value)
                }
                locationOptimized && !isPermissionDenied(outcome) -> awaitSessionFix(imageId)
                else -> {
                    recordLocation(imageId, attached = false)
                    markUnavailable(listOf(imageId))
                }
            }
        } finally {
            activeLocationJobs.remove(imageId)
        }
    }

    private suspend fun applyLocation(imageId: String, location: PhotoLocation, updated: Boolean = false): Boolean {
        val applied = draftMutex.withLock {
            if (!draftStore.updateImageLocation(draftId, imageId, location)) return@withLock false
            _state.update { current ->
                if (current.images.none { it.id == imageId }) current
                else current.copy(
                    images = current.images.map { img -> if (img.id == imageId) img.copy(confirmedLocation = location) else img },
                    locationStatusByImageId = current.locationStatusByImageId + (imageId to CaptureLocationStatus.Attached),
                    locationUpdatedImageIds = if (updated) current.locationUpdatedImageIds + imageId else current.locationUpdatedImageIds - imageId,
                )
            }
            true
        }
        if (applied) recordLocation(imageId, attached = true)
        return applied
    }

    private fun locationEnabled() = locationPreference.get() == CaptureLocationChoice.ENABLED

    private fun markUnavailable(ids: List<String>) {
        _state.update { current ->
            val present = ids.filter { id -> current.images.any { it.id == id } }
            current.copy(locationStatusByImageId = current.locationStatusByImageId + present.associateWith { CaptureLocationStatus.Unavailable })
        }
    }

    private fun keepProcessing(current: Boolean) = optimized && current

    private fun releaseShutter(staged: StagedMedia) {
        val imageId = staged.imageId.value
        if (!releasedShutters.add(imageId)) return
        capturedAtNanos.putIfAbsent(imageId, System.nanoTime())
        _state.update { it.copy(isProcessing = false, pendingImageCount = it.pendingImageCount + 1) }
        recordShot()
    }

    private fun normalizeInBackground(staged: StagedMedia, attach: Boolean) {
        val imageId = staged.imageId.value
        val job = viewModelScope.launch {
            try {
                normalizeMutex.withLock { normalizeAndAddNow(staged, attach, isImport = false) }
            } finally {
                releasedShutters.remove(imageId)
                pendingNormalizations.remove(imageId)
                var remainingPending = 0
                _state.update {
                    remainingPending = (it.pendingImageCount - 1).coerceAtLeast(0)
                    it.copy(pendingImageCount = remainingPending)
                }
                if (!discarding) maybeRecordBurstProcessed(remainingPending)
            }
        }
        if (job.isActive) pendingNormalizations[imageId] = staged to job
    }

    private fun isCaptureInFlight(): Boolean = preparingCaptureCount > 0 || inFlightCaptures.isNotEmpty()

    private fun syncCanSwitchCamera() {
        val allowed = !isCaptureInFlight()
        if (_state.value.canSwitchCamera != allowed) {
            _state.update { it.copy(canSwitchCamera = allowed) }
        }
    }

    private fun recordIgnoredShutterTap() {
        if (!_state.value.isProcessing || !canAddImages()) return
        ignoredShutterTaps++
        unreportedIgnoredTaps++
    }

    private fun flushIgnoredShutterTaps(nowNanos: Long = System.nanoTime()) {
        if (unreportedIgnoredTaps == 0) return
        val elapsedMs = burstStartedAtNanos?.let { ((nowNanos - it) / 1_000_000).coerceAtLeast(0) } ?: 0L
        PerfStats.record("bấm bị bỏ qua", modeLabel, elapsedMs, ignoredShutterTaps)
        unreportedIgnoredTaps = 0
    }

    private fun onPostShutterCaptureFailed(remainingPending: Int) {
        if (burstStartedAtNanos == null) return
        burstReadyCount = (burstReadyCount - 1).coerceAtLeast(0)
        if (burstReadyCount == 0 && _state.value.images.isEmpty() && remainingPending == 0 && !isCaptureInFlight()) {
            resetBurstTracking()
        }
    }

    private fun resetBurstTracking() {
        burstStartedAtNanos = null
        burstProcessingStartNanos = null
        burstReadyCount = 0
        burstShutterCompleted = false
        ignoredShutterTaps = 0
        unreportedIgnoredTaps = 0
    }

    private fun maybeRecordBurstProcessed(remainingPending: Int) {
        val processingStart = burstProcessingStartNanos ?: return
        if (!burstShutterCompleted || remainingPending != 0 || isCaptureInFlight()) return
        if (_state.value.images.size < MAX_CAPTURE_IMAGES) return
        val processedMs = ((System.nanoTime() - processingStart) / 1_000_000).coerceAtLeast(0)
        PerfStats.record("chụp 10 ảnh: xử lý xong", modeLabel, processedMs, MAX_CAPTURE_IMAGES)
        burstProcessingStartNanos = null
        burstShutterCompleted = false
    }

    private fun recordShot() {
        val started = shotStartedAtNanos ?: return
        shotStartedAtNanos = null
        val now = System.nanoTime()
        PerfStats.record("chụp→sẵn sàng", modeLabel, (now - started) / 1_000_000, 1)
        val burstStart = burstStartedAtNanos
        if (burstStart != null) {
            burstReadyCount++
            if (burstReadyCount >= MAX_CAPTURE_IMAGES) {
                val burstMs = ((now - burstStart) / 1_000_000).coerceAtLeast(0)
                PerfStats.record("bấm bị bỏ qua", modeLabel, burstMs, ignoredShutterTaps)
                PerfStats.record("chụp 10 ảnh: tổng", modeLabel, burstMs, MAX_CAPTURE_IMAGES)
                if (!optimized) {
                    PerfStats.record("chụp 10 ảnh: xử lý xong", modeLabel, burstMs, MAX_CAPTURE_IMAGES)
                    resetBurstTracking()
                } else {
                    burstShutterCompleted = true
                    burstStartedAtNanos = null
                    burstReadyCount = 0
                    ignoredShutterTaps = 0
                    unreportedIgnoredTaps = 0
                }
            } else {
                flushIgnoredShutterTaps(now)
            }
        } else {
            flushIgnoredShutterTaps(now)
        }
    }

    private fun recordLocation(imageId: String, attached: Boolean) {
        val captured = capturedAtNanos.remove(imageId) ?: return
        PerfStats.record(
            if (attached) "vị trí: đã gắn" else "vị trí: không có",
            locationMode,
            (System.nanoTime() - captured) / 1_000_000,
            if (attached) 1 else 0,
        )
    }

    private suspend fun requestFix(maxCacheAgeMillis: Long? = null): Outcome<CaptureFix> =
        deviceLocation.currentFix(maxCacheAgeMillis).map { fix ->
            CaptureFix(fix.point, fix.accuracyMeters, clock.nowEpochMillis() - fix.ageMillis.coerceAtLeast(0L), fix.provider)
        }

    private fun photoLocation(fix: CaptureFix, now: Long) = PhotoLocation(
        point = fix.point,
        source = LocationSource.CURRENT,
        confirmedAtEpochMillis = now,
        accuracyMeters = if (locationOptimized) fix.accuracyMeters?.takeIf { it.isFinite() && it > 0.0 } else null,
    )

    private fun isPermissionDenied(outcome: Outcome<*>?) =
        locationOptimized && outcome is Outcome.Failure && outcome.reason is DomainFailure.PermissionDenied

    private fun logAttach(event: String, imageId: String, fix: CaptureFix, source: String) {
        logPerfLocation(
            event = event,
            mode = locationMode,
            imageId = imageId,
            point = fix.point,
            accuracyMeters = fix.accuracyMeters,
            ageMillis = clock.nowEpochMillis() - fix.fixedAtEpochMillis,
            source = listOfNotNull(source, fix.provider).joinToString("/"),
        )
    }

    /**
     * A warm, cached or session fix may be from where the user stood a while ago. Ask once more in
     * the background and move the photo only if the new fix is not clearly less accurate and moved
     * further than both error circles ([correctionThresholdMeters]).
     */
    private fun verifyAttachedFix(
        imageId: String,
        attached: CaptureFix,
        pendingRefresh: Deferred<Outcome<CaptureFix>>?,
        capturedAt: Long? = capturedAtNanos[imageId],
        shotAt: Long = clock.nowEpochMillis(),
    ) {
        if (!locationOptimized) return
        if (pendingRefresh == null && clock.nowEpochMillis() - attached.fixedAtEpochMillis <= LOCATION_VERIFY_AFTER_AGE_MILLIS) return
        val job = viewModelScope.launch {
            val refreshed = pendingRefresh
                ?.let { withTimeoutOrNull(OPTIMIZED_WARMED_LOCATION_TIMEOUT_MILLIS) { runCatching { it.await() }.getOrNull() } }
                ?.takeIf { it is Outcome.Success && it.value.fixedAtEpochMillis > attached.fixedAtEpochMillis }
                ?: sharedVerifyFix(shotAt).let { shared ->
                    withTimeoutOrNull(OPTIMIZED_WARMED_LOCATION_TIMEOUT_MILLIS) { runCatching { shared.await() }.getOrNull() }
                }
            val fresh = (refreshed as? Outcome.Success)?.value ?: return@launch
            if (!locationEnabled() || fresh.fixedAtEpochMillis <= attached.fixedAtEpochMillis) return@launch
            val current = _state.value.images.firstOrNull { it.id == imageId }?.confirmedLocation ?: return@launch
            if (current.point != attached.point) return@launch
            if (!isCorrectionFixAcceptable(attached.accuracyMeters, fresh.accuracyMeters)) return@launch
            rememberSessionFix(fresh)
            val moved = distanceMeters(attached.point, fresh.point)
            if (moved <= correctionThresholdMeters(attached.accuracyMeters, fresh.accuracyMeters)) return@launch
            if (applyLocation(imageId, photoLocation(fresh, clock.nowEpochMillis()), updated = true)) {
                logAttach("sửa", imageId, fresh, "verify")
                PerfStats.record(
                    "vị trí: đã sửa",
                    locationMode,
                    capturedAt?.let { (System.nanoTime() - it) / 1_000_000 } ?: 0L,
                    moved.roundToInt(),
                )
            }
        }
        locationVerifyJobs += job
        job.invokeOnCompletion { locationVerifyJobs -= job }
    }

    /**
     * Photos of one burst share a single background request instead of one race each. A request
     * only answers for photos taken before it started: a photo shot after it began (or finished)
     * may already be somewhere else, so it gets a new one.
     */
    private fun sharedVerifyFix(shotAt: Long): Deferred<Outcome<CaptureFix>> {
        val running = sharedVerifyJob
        val startedAt = sharedVerifyStartedAt
        if (running != null && !running.isCancelled && startedAt != null && startedAt >= shotAt) return running
        sharedVerifyStartedAt = clock.nowEpochMillis()
        return viewModelScope.async { requestFix(maxCacheAgeMillis = LOCATION_VERIFY_MAX_CACHE_AGE_MILLIS) }
            .also { sharedVerifyJob = it }
    }

    private fun freshSessionFix(now: Long): CaptureFix? {
        if (!locationOptimized) return null
        val fix = sessionFix ?: return null
        return fix.takeIf { now - it.fixedAtEpochMillis in 0..SESSION_FIX_MAX_AGE_MILLIS }
    }

    private fun rememberSessionFix(fix: CaptureFix) {
        if (!locationOptimized) return
        val current = sessionFix
        if (current == null || fix.fixedAtEpochMillis >= current.fixedAtEpochMillis) sessionFix = fix
        if (awaitingSessionFix.isNotEmpty()) viewModelScope.launch { backfillSessionFix() }
    }

    private suspend fun backfillSessionFix() {
        val fix = sessionFix ?: return
        val waiting = awaitingSessionFix.toList()
        awaitingSessionFix.clear()
        stopSettingsWatchIfIdle()
        waiting.forEach { id ->
            if (applyLocation(id, photoLocation(fix, clock.nowEpochMillis()))) logAttach("gắn bù", id, fix, "backfill")
        }
    }

    private fun awaitSessionFix(imageId: String) {
        if (_state.value.images.none { it.id == imageId }) return
        if (!locationEnabled()) {
            recordLocation(imageId, attached = false)
            markUnavailable(listOf(imageId))
            return
        }
        _state.update { it.copy(locationStatusByImageId = it.locationStatusByImageId + (imageId to CaptureLocationStatus.Resolving)) }
        awaitingSessionFix += imageId
        freshSessionFix(clock.nowEpochMillis())?.let { viewModelScope.launch { backfillSessionFix() }; return }
        watchLocationSettings()
        if (sessionRetryJob?.isActive == true) return
        startSessionRetry()
    }

    /**
     * Fast retries first; then, while the capture screen is open, slow polling plus an immediate
     * attempt whenever the user turns location back on (see [watchLocationSettings]).
     */
    private fun startSessionRetry() {
        sessionRetryJob?.cancel()
        sessionRetryRequestInFlight = false
        sessionRetryJob = viewModelScope.launch {
            var attempt = 0
            val startedAt = clock.nowEpochMillis()
            while (awaitingSessionFix.isNotEmpty() && locationEnabled()) {
                sessionRetryRequestInFlight = true
                val outcome = try { requestFix() } finally { sessionRetryRequestInFlight = false }
                if (outcome is Outcome.Success) {
                    rememberSessionFix(outcome.value)
                    return@launch
                }
                if (isPermissionDenied(outcome)) break
                attempt++
                if (attempt == SESSION_RETRY_ATTEMPTS) markUnavailable(awaitingSessionFix.toList())
                val keepWaiting = attempt < SESSION_RETRY_ATTEMPTS ||
                    (!leftCaptureScreen && clock.nowEpochMillis() - startedAt < SESSION_WAIT_MAX_MILLIS)
                if (!keepWaiting) break
                delay(if (attempt < SESSION_RETRY_ATTEMPTS) SESSION_RETRY_DELAY_MILLIS else SESSION_SLOW_RETRY_DELAY_MILLIS)
            }
            giveUpAwaiting()
        }
    }

    private fun giveUpAwaiting() {
        val gaveUp = awaitingSessionFix.toList()
        awaitingSessionFix.clear()
        stopSettingsWatchIfIdle()
        gaveUp.forEach { recordLocation(it, attached = false) }
        markUnavailable(gaveUp)
    }

    private fun watchLocationSettings() {
        if (!locationOptimized || settingsWatchJob?.isActive == true) return
        settingsWatchJob = viewModelScope.launch {
            deviceLocation.locationSettingsChanges().collect {
                if (awaitingSessionFix.isEmpty() || !locationEnabled()) return@collect
                if (!sessionRetryRequestInFlight) startSessionRetry()
            }
        }
    }

    private fun stopSettingsWatchIfIdle() {
        if (awaitingSessionFix.isNotEmpty()) return
        settingsWatchJob?.cancel()
        settingsWatchJob = null
    }

    private fun retryLocation(imageId: String) {
        if (!locationOptimized || !locationEnabled() || !_state.value.autoLocationEnabled) return
        val image = _state.value.images.firstOrNull { it.id == imageId } ?: return
        if (image.confirmedLocation != null || _state.value.locationStatusByImageId[imageId] != CaptureLocationStatus.Unavailable) return
        leftCaptureScreen = false
        awaitSessionFix(imageId)
        if (sessionRetryJob?.isActive == true && !sessionRetryRequestInFlight) startSessionRetry()
    }

    private fun recheckLocationPermission(granted: Boolean) {
        if (!locationOptimized) return
        leftCaptureScreen = false
        val enabled = _state.value.autoLocationEnabled
        if (!granted && enabled) {
            stopLocationWork()
            _state.update { it.copy(autoLocationEnabled = false) }
        } else if (granted && !enabled && locationEnabled()) {
            _state.update { it.copy(autoLocationEnabled = true) }
        }
    }

    private fun stopLocationWork() {
        val active = activeLocationJobs.keys.toList()
        activeLocationJobs.values.forEach { it.cancel() }
        activeLocationJobs.clear()
        markUnavailable(active)
        sessionFix = null
        cancelAndClearSnapshots()
        pendingLocationJob?.cancel()
        pendingLocationJob = null
        pendingLocationResult = null
        pendingLocationStartedAtEpochMillis = null
        sessionRetryJob?.cancel()
        sessionRetryJob = null
        locationVerifyJobs.toList().forEach { it.cancel() }
        sharedVerifyJob?.cancel()
        sharedVerifyJob = null
        sharedVerifyStartedAt = null
        if (awaitingSessionFix.isNotEmpty()) {
            val stopped = awaitingSessionFix.toList()
            awaitingSessionFix.clear()
            _state.update { current -> current.copy(locationStatusByImageId = current.locationStatusByImageId + stopped.associateWith { CaptureLocationStatus.Unavailable }) }
        }
        stopSettingsWatchIfIdle()
    }

    private fun removeImage(id: String) = viewModelScope.launch {
        val removed = _state.value.images.firstOrNull { it.id == id }
        removed?.stagedMedia()?.let { mediaStore.discardStaged(it) }
        removeSnapshot(id, cancelJob = true)
        activeLocationJobs.remove(id)?.cancel()
        awaitingSessionFix.remove(id)
        stopSettingsWatchIfIdle()
        capturedAtNanos.remove(id)
        val remaining = _state.value.images.filterNot { it.id == id }
        if (remaining.isEmpty() && _state.value.pendingImageCount == 0 && !isCaptureInFlight()) {
            resetBurstTracking()
        }
        _state.update { current ->
            current.copy(
                images = remaining,
                locationStatusByImageId = current.locationStatusByImageId - id,
                locationUpdatedImageIds = current.locationUpdatedImageIds - id,
                errorMessage = null,
            )
        }
        persistImages(remaining)
    }

    private fun moveImage(from: Int, to: Int) {
        val current = _state.value.images
        if (from !in current.indices || to !in current.indices || from == to) return
        val mutable = current.toMutableList()
        val item = mutable.removeAt(from)
        mutable.add(to, item)
        viewModelScope.launch { updateImages(mutable) }
    }

    private fun continueToEditor() {
        if (continueJob?.isActive == true || discarding) return
        continueJob = viewModelScope.launch {
            _state.update { it.copy(isContinuing = true) }
            try {
                _state.first { it.pendingImageCount == 0 && inFlightCaptures.isEmpty() }
                persistImages(_state.value.images)
                effectChannel.send(CaptureEffect.NavigateEditor(draftId))
                leftCaptureScreen = true
                settingsWatchJob?.cancel()
            } finally {
                _state.update { it.copy(isContinuing = false) }
            }
        }
    }

    private fun discardAndNavigateBack() = viewModelScope.launch {
        discarding = true
        flushIgnoredShutterTaps()
        resetBurstTracking()
        continueJob?.cancel()
        stopLocationWork()
        pendingNormalizations.values.toList().forEach { (staged, job) ->
            job.cancelAndJoin()
            mediaStore.discardStaged(staged)
        }
        pendingNormalizations.clear()
        inFlightCaptures.values.toList().forEach { mediaStore.discardStaged(it) }
        _state.value.images.mapNotNull(DraftImage::stagedMedia).forEach { mediaStore.discardStaged(it) }
        draftStore.delete(draftId)
        effectChannel.send(CaptureEffect.NavigateBack)
    }

    private suspend fun updateImages(images: List<DraftImage>) {
        _state.update { it.copy(images = images, errorMessage = null) }
        persistImages(images)
    }

    private suspend fun persistImages(images: List<DraftImage>) = draftMutex.withLock {
        val located = _state.value.images.associate { it.id to it.confirmedLocation }
        val merged = images.map { img -> if (img.confirmedLocation == null) img.copy(confirmedLocation = located[img.id]) else img }
        val current = draftStore.load(draftId) ?: newDraft()
        draftStore.save(current.copy(images = merged, dirty = merged.isNotEmpty(), updatedAtEpochMillis = System.currentTimeMillis()))
    }

    private fun emit(effect: CaptureEffect) {
        viewModelScope.launch { effectChannel.send(effect) }
    }

    private fun newOperationId() = MediaOperationId(UUID.randomUUID().toString())

    private fun newDraft(): TransactionDraft {
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        return TransactionDraft(
            id = draftId,
            occurred = com.billlocket.app.domain.model.InstantAtZone(
                now.toEpochMilli(),
                now.atZone(zone).toLocalDate().toEpochDay(),
                zone.id,
            ),
            updatedAtEpochMillis = now.toEpochMilli(),
        )
    }

    companion object {
        // The photo is added immediately while this background attachment keeps
        // waiting for the warm provider request. Never block the shutter on GPS.
        const val WARMED_LOCATION_TIMEOUT_MILLIS = 12_000L
        // Longer than AndroidDeviceLocationPort.OPTIMIZED_FRESH_REQUEST_TIMEOUT_MS (10 s).
        const val OPTIMIZED_WARMED_LOCATION_TIMEOUT_MILLIS = 15_000L
        const val LOCATION_PREFETCH_MAX_AGE_MILLIS = 30_000L
        // Đủ cho một loạt hóa đơn ở cùng quầy; đi sang quán khác thường mất hơn 45 s,
        // và fix cũ hơn mức này luôn được kiểm chứng lại ở nền.
        const val SESSION_FIX_MAX_AGE_MILLIS = 45_000L
        const val SESSION_RETRY_ATTEMPTS = 8
        const val SESSION_RETRY_DELAY_MILLIS = 3_000L
        const val SESSION_SLOW_RETRY_DELAY_MILLIS = 30_000L
        const val SESSION_WAIT_MAX_MILLIS = 10 * 60_000L
        const val LOCATION_VERIFY_AFTER_AGE_MILLIS = 5_000L
        // The check starts at the shutter, so a cached fix older than a few seconds predates the photo.
        const val LOCATION_VERIFY_MAX_CACHE_AGE_MILLIS = 3_000L
        const val LOCATION_CORRECTION_MIN_METERS = 100.0
    }
}
