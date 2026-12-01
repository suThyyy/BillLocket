package com.billlocket.app.feature.location

import com.billlocket.app.domain.model.GeoPoint
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationRaceTest {
    private data class Fix(val provider: String, val accuracy: Double)

    private fun source(delayMillis: Long, fix: Fix?, cancelled: CompletableDeferred<Unit>? = null): suspend () -> Fix? = {
        try {
            delay(delayMillis)
            fix
        } finally {
            if (fix == null || delayMillis == Long.MAX_VALUE) cancelled?.complete(Unit)
        }
    }

    private val never: suspend () -> Fix? = { delay(Long.MAX_VALUE); null }

    @Test
    fun `indoor - network fix within 50 m returns at once and GPS is cancelled`() = runTest {
        val gpsStopped = CompletableDeferred<Unit>()
        val result = raceForFix(
            sources = listOf(source(Long.MAX_VALUE, null, gpsStopped), source(500, Fix("network", 35.0))),
            accuracyOf = Fix::accuracy,
            timeoutMillis = 10_000,
        )
        assertEquals("network", result?.provider)
        assertEquals(500, currentTime)
        assertTrue(gpsStopped.isCompleted)
    }

    @Test
    fun `legacy awaitAll waits for the silent GPS until the shared timeout`() = runTest {
        val results = coroutineScope {
            listOf<suspend () -> Fix?>(never, source(500, Fix("network", 35.0))).map { s ->
                async { withTimeoutOrNull(12_000) { s() } }
            }.awaitAll()
        }
        assertEquals("network", results.filterNotNull().single().provider)
        assertEquals(12_000, currentTime)
    }

    @Test
    fun `coarse first fix waits a short grace window for a better one`() = runTest {
        val result = raceForFix(
            sources = listOf(source(500, Fix("network", 300.0)), source(1_200, Fix("gps", 8.0))),
            accuracyOf = Fix::accuracy,
            timeoutMillis = 10_000,
        )
        assertEquals("gps", result?.provider)
        assertEquals(1_200, currentTime)
    }

    @Test
    fun `weak fix is returned when nothing better arrives within the grace window`() = runTest {
        val result = raceForFix(
            sources = listOf(source(500, Fix("network", 300.0)), never),
            accuracyOf = Fix::accuracy,
            timeoutMillis = 10_000,
        )
        assertEquals("network", result?.provider)
        assertEquals(500 + RACE_GRACE_MILLIS, currentTime)
    }

    @Test
    fun `no fix at all gives up at the timeout`() = runTest {
        val result = raceForFix(listOf(never, never), Fix::accuracy, timeoutMillis = 10_000)
        assertNull(result)
        assertEquals(10_000, currentTime)
    }

    @Test
    fun `a failing or empty source does not stop the others`() = runTest {
        val result = raceForFix(
            sources = listOf({ throw SecurityException("gps needs fine") }, source(0, null), source(800, Fix("fused", 20.0))),
            accuracyOf = Fix::accuracy,
            timeoutMillis = 10_000,
        )
        assertEquals("fused", result?.provider)
        assertEquals(800, currentTime)
    }

    @Test
    fun `all sources finishing empty returns null without waiting for the timeout`() = runTest {
        val result = raceForFix(listOf(source(100, null), source(200, null)), Fix::accuracy, timeoutMillis = 10_000)
        assertNull(result)
        assertEquals(200, currentTime)
    }

    @Test
    fun `move - a markedly newer fix beats an older more accurate one`() {
        val shopA = CachedFix(accuracyMeters = 8.0, ageMillis = 5 * 60_000L, provider = "gps")
        val shopB = CachedFix(accuracyMeters = 15.0, ageMillis = 2_000L, provider = "gps")
        assertTrue(isBetterFix(shopB, shopA))
        assertFalse(isBetterFix(shopA, shopB))
        assertEquals(shopB, pickFreshestFix(listOf(shopA, shopB)) { it })
        // Legacy rule: lowest accuracy value wins regardless of age.
        assertEquals(shopA, listOf(shopA, shopB).minByOrNull { it.accuracyMeters!! })
    }

    @Test
    fun `move - fixes of similar age still prefer the more accurate one`() {
        val precise = CachedFix(8.0, 4_000L, "gps")
        val rough = CachedFix(400.0, 1_000L, "network")
        assertEquals(precise, pickFreshestFix(listOf(rough, precise)) { it })
    }

    @Test
    fun `coarse - GPS is only asked for when fine permission is granted`() {
        assertEquals(listOf("fused", "network"), freshFixProviders(true, fineGranted = false, fusedEnabled = true, gpsEnabled = true, networkEnabled = true))
        assertEquals(listOf("fused", "gps", "network"), freshFixProviders(true, fineGranted = true, fusedEnabled = true, gpsEnabled = true, networkEnabled = true))
        assertEquals(listOf("fused", "gps", "network"), freshFixProviders(false, fineGranted = false, fusedEnabled = true, gpsEnabled = true, networkEnabled = true))
    }

    @Test
    fun `coarse - approximate fixes pass only the widened threshold`() {
        assertFalse(isEligibleFreshProviderFix(1_000L, 2_000f))
        assertTrue(isEligibleFreshProviderFix(1_000L, 2_000f, APPROXIMATE_FIX_MAX_ACCURACY_METERS))
        assertFalse(isEligibleFreshProviderFix(1_000L, 3_500f, APPROXIMATE_FIX_MAX_ACCURACY_METERS))
    }

    @Test
    fun `distance between Ho Guom and My Dinh is about 7,9 km`() {
        val meters = distanceMeters(GeoPoint(21.028511, 105.854200), GeoPoint(21.028200, 105.778000))
        assertTrue(meters in 7_800.0..8_000.0)
    }
}
