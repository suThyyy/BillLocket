package com.billlocket.app.feature.location

import com.billlocket.app.domain.model.GeoPoint
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** A device fix with the metadata the capture screen needs (accuracy, how old it was when returned). */
data class DeviceFix(
    val point: GeoPoint,
    val accuracyMeters: Double? = null,
    val ageMillis: Long = 0L,
    val provider: String? = null,
)

internal const val RACE_GOOD_ACCURACY_METERS = 50.0
internal const val RACE_GRACE_MILLIS = 1_500L

/**
 * Asks every source at once and returns as soon as one fix is good enough (≤ [goodAccuracyMeters]).
 * A weaker first fix opens a short [graceMillis] window for a better one; unfinished sources are
 * cancelled when this returns, which is what turns the GPS radio off again.
 */
internal suspend fun <T> raceForFix(
    sources: List<suspend () -> T?>,
    accuracyOf: (T) -> Double?,
    timeoutMillis: Long,
    goodAccuracyMeters: Double = RACE_GOOD_ACCURACY_METERS,
    graceMillis: Long = RACE_GRACE_MILLIS,
): T? {
    if (sources.isEmpty()) return null
    var best: T? = null
    fun better(candidate: T): Boolean {
        val current = best ?: return true
        val a = accuracyOf(candidate) ?: Double.MAX_VALUE
        val b = accuracyOf(current) ?: Double.MAX_VALUE
        return a < b
    }
    coroutineScope {
        val raceScope = this
        val events = Channel<Any?>(Channel.UNLIMITED)
        val graceOver = Any()
        sources.forEach { source ->
            launch {
                val result = try {
                    source()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                events.send(RaceResult(result))
            }
        }
        try {
            withTimeoutOrNull(timeoutMillis) {
                var remaining = sources.size
                var graceStarted = false
                while (remaining > 0) {
                    val event = events.receive()
                    if (event === graceOver) break
                    remaining--
                    @Suppress("UNCHECKED_CAST")
                    val fix = (event as RaceResult<T>).value ?: continue
                    if (better(fix)) best = fix
                    val accuracy = best?.let(accuracyOf)
                    if (accuracy != null && accuracy <= goodAccuracyMeters) break
                    if (!graceStarted) {
                        graceStarted = true
                        raceScope.launch { delay(graceMillis); events.send(graceOver) }
                    }
                }
            }
        } finally {
            raceScope.coroutineContext.cancelChildren()
        }
    }
    return best
}

private class RaceResult<T>(val value: T?)

internal data class CachedFix(val accuracyMeters: Double?, val ageMillis: Long, val provider: String?)

private const val SIGNIFICANTLY_NEWER_MILLIS = 15_000L
private const val SIGNIFICANTLY_LESS_ACCURATE_METERS = 200.0

/**
 * Adapted from the Android "Location strategies" `isBetterLocation` heuristic, with a 15 s
 * recency window instead of 2 min: a markedly newer fix wins even if a little less accurate,
 * so a stale but precise fix from the previous shop never beats a fresh one from here.
 */
internal fun isBetterFix(candidate: CachedFix, current: CachedFix?): Boolean {
    if (current == null) return true
    val timeDelta = current.ageMillis - candidate.ageMillis
    if (timeDelta > SIGNIFICANTLY_NEWER_MILLIS) return true
    if (timeDelta < -SIGNIFICANTLY_NEWER_MILLIS) return false
    val isNewer = timeDelta > 0
    val candidateAccuracy = candidate.accuracyMeters ?: Double.MAX_VALUE
    val currentAccuracy = current.accuracyMeters ?: Double.MAX_VALUE
    val accuracyDelta = candidateAccuracy - currentAccuracy
    return when {
        accuracyDelta < 0 -> true
        isNewer && accuracyDelta <= 0 -> true
        isNewer && accuracyDelta <= SIGNIFICANTLY_LESS_ACCURATE_METERS && candidate.provider == current.provider -> true
        else -> false
    }
}

internal fun <T> pickFreshestFix(candidates: List<T>, describe: (T) -> CachedFix): T? {
    var best: T? = null
    var bestInfo: CachedFix? = null
    for (candidate in candidates) {
        val info = describe(candidate)
        if (isBetterFix(info, bestInfo)) {
            best = candidate
            bestInfo = info
        }
    }
    return best
}

internal const val CORRECTION_MIN_METERS = 100.0

/**
 * A background fix may replace an attached one only if it is not clearly worse: indoors a ±400 m
 * network fix must not pull a ±10 m GPS fix 300 m away.
 */
internal fun isCorrectionFixAcceptable(attachedAccuracyMeters: Double?, freshAccuracyMeters: Double?): Boolean {
    val fresh = freshAccuracyMeters ?: return attachedAccuracyMeters == null
    val attached = attachedAccuracyMeters ?: return fresh <= CORRECTION_MIN_METERS
    return fresh <= maxOf(attached * 2, CORRECTION_MIN_METERS)
}

/** Moves smaller than both error circles combined are noise, not a change of place. */
internal fun correctionThresholdMeters(attachedAccuracyMeters: Double?, freshAccuracyMeters: Double?): Double =
    maxOf(CORRECTION_MIN_METERS, (attachedAccuracyMeters ?: 0.0) + (freshAccuracyMeters ?: 0.0))

internal fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
    val r = 6_371_000.0
    val lat1 = Math.toRadians(a.latitude)
    val lat2 = Math.toRadians(b.latitude)
    val dLat = Math.toRadians(b.latitude - a.latitude)
    val dLng = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
    return r * 2 * atan2(sqrt(h), sqrt(1 - h))
}

/** Logcat line read by tools/perf-location-*.ps1 to check where each photo was pinned. */
internal fun logPerfLocation(
    event: String,
    mode: String,
    imageId: String,
    point: GeoPoint,
    accuracyMeters: Double?,
    ageMillis: Long?,
    source: String,
) {
    val line = String.format(
        java.util.Locale.US,
        "%s mode=%s imageId=%s lat=%.6f lng=%.6f accuracy=%s ageMs=%s source=%s",
        event, mode, imageId, point.latitude, point.longitude,
        accuracyMeters?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "-",
        ageMillis?.toString() ?: "-",
        source,
    )
    runCatching { android.util.Log.i("PerfLocation", line) }
}
