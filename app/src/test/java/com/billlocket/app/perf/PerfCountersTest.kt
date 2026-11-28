package com.billlocket.app.perf

import com.billlocket.app.data.local.model.MapPhotoRow
import com.billlocket.app.data.repository.toMapPhoto
import com.billlocket.app.domain.model.LocationSource
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PerfCountersTest {
    @Before
    fun setUp() {
        PerfCounters.reset()
    }

    @Test
    fun `countEmissions tracks before and after distinctUntilChanged`() = runBlocking {
        val values = flowOf("a", "a", "a", "b", "b")
            .countEmissions(FlowMetric.CALENDAR, distinct = true)
            .toList()

        assertEquals(listOf("a", "b"), values)
        val snap = PerfCounters.snapshot(FlowMetric.CALENDAR)
        assertEquals(5L, snap.beforeDistinct)
        assertEquals(2L, snap.afterDistinct)
        assertEquals(3L, snap.suppressed)
    }

    @Test
    fun `countEmissions without distinct passes every emission`() = runBlocking {
        val values = flowOf("a", "a", "b")
            .countEmissions(FlowMetric.WIDGET_PHOTO, distinct = false)
            .toList()

        assertEquals(listOf("a", "a", "b"), values)
        val snap = PerfCounters.snapshot(FlowMetric.WIDGET_PHOTO)
        assertEquals(3L, snap.beforeDistinct)
        assertEquals(3L, snap.afterDistinct)
        assertEquals(0L, snap.suppressed)
    }

    @Test
    fun `reset clears all flow counters`() {
        PerfCounters.recordBefore(FlowMetric.MAP_PHOTOS)
        PerfCounters.recordAfter(FlowMetric.MAP_PHOTOS)
        PerfCounters.recordBefore(FlowMetric.INSIGHTS_PERIOD)
        PerfCounters.reset()

        for (snap in PerfCounters.snapshotAll()) {
            assertEquals(0L, snap.beforeDistinct)
            assertEquals(0L, snap.afterDistinct)
            assertEquals(0L, snap.suppressed)
        }
    }

    @Test
    fun `MapPhotoRow maps localized category name and location fields`() {
        val row = MapPhotoRow(
            imageId = "img-1",
            transactionId = "tx-1",
            contentUri = "content://com.billlocket.app.media/images/1.jpg",
            latitude = 21.0285,
            longitude = 105.8542,
            accuracyMeters = 12.0,
            placeName = "Hà Nội",
            locationSource = LocationSource.EXIF.name,
            locationConfirmedAt = 1_700_000_000_000L,
            amountMinor = 45_000L,
            currencyCode = "VND",
            categoryId = "cat-coffee",
            occurredAt = 1_700_000_000_000L,
            localDateEpochDay = 19_675L,
            zoneId = "Asia/Ho_Chi_Minh",
            note = "Cà phê sáng",
        )
        val mapped = row.toMapPhoto(mapOf("cat-coffee" to "Coffee"))
        assertEquals("img-1", mapped.imageId.value)
        assertEquals("tx-1", mapped.transactionId.value)
        assertEquals("Coffee", mapped.categoryName)
        assertEquals(21.0285, mapped.location.point.latitude, 0.0001)
        assertEquals(105.8542, mapped.location.point.longitude, 0.0001)
        assertEquals(LocationSource.EXIF, mapped.location.source)
        assertEquals(45_000L, mapped.amount.minorUnits)
    }
}
