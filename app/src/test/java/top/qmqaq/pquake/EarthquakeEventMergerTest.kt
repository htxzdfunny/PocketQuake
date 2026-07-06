package top.qmqaq.pquake.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude

class EarthquakeEventMergerTest {

    private fun makeEvent(
        id: String = "FAN-CENC_test123",
        source: String = "FAN-CENC",
        lat: Double = 31.2,
        lng: Double = 103.8,
        placeName: String = "四川阿坝",
        magnitude: Double = 5.8,
        depthKm: Double = 10.0,
        occurredAtMillis: Long = 1_700_000_000_000L,
    ) = QuakeEvent(
        id = id,
        source = source,
        epicenter = Epicenter(latitude = lat, longitude = lng, placeName = placeName),
        magnitude = QuakeMagnitude(magnitude),
        depthKm = depthKm,
        occurredAtMillis = occurredAtMillis,
    )

    @Test
    fun firstEventReturnsNew() {
        val merger = EarthquakeEventMerger()
        val event = makeEvent()
        val decision = merger.process(event)
        assertTrue(decision is MergeDecision.New)
        val newEvent = (decision as MergeDecision.New).event
        assertEquals("FAN-CENC", newEvent.source)
        assertEquals(1, newEvent.sourceReports.size)
        assertTrue(newEvent.canonicalId.startsWith("canon_"))
    }

    @Test
    fun sameRawIdReturnsDuplicate() {
        val merger = EarthquakeEventMerger()
        val event = makeEvent()
        val first = merger.process(event)
        assertTrue(first is MergeDecision.New)

        val second = merger.process(event)
        assertTrue(second is MergeDecision.Duplicate)
    }

    @Test
    fun differentIdSameEarthquakeMerges() {
        val merger = EarthquakeEventMerger()
        val fanCenc = makeEvent(
            id = "FAN-CENC_AU.123",
            source = "FAN-CENC",
            lat = 31.20, lng = 103.80,
            magnitude = 5.8,
        )
        val first = merger.process(fanCenc)
        assertTrue(first is MergeDecision.New)

        val wolfx = makeEvent(
            id = "Wolfx-CENC_20260518214425",
            source = "Wolfx-CENC",
            lat = 31.18, lng = 103.82,
            magnitude = 5.6,
        )
        val second = merger.process(wolfx)
        assertTrue(
            second is MergeDecision.Duplicate || second is MergeDecision.Updated,
        )
    }

    @Test
    fun farEventDoesNotMerge() {
        val merger = EarthquakeEventMerger()
        val first = merger.process(makeEvent(lat = 31.2, lng = 103.8, magnitude = 5.8))
        assertTrue(first is MergeDecision.New)

        val farAway = merger.process(makeEvent(
            id = "FAN-CENC_other",
            lat = 40.0, lng = 116.0,
            magnitude = 5.8,
        ))
        assertTrue(farAway is MergeDecision.New)
    }

    @Test
    fun tooLargeTimeDiffDoesNotMerge() {
        val merger = EarthquakeEventMerger()
        val first = merger.process(makeEvent(occurredAtMillis = 1_700_000_000_000L))
        assertTrue(first is MergeDecision.New)

        val later = merger.process(makeEvent(
            id = "FAN-CENC_later",
            occurredAtMillis = 1_700_000_000_000L + 600_000L, // 10 min diff
        ))
        assertTrue(later is MergeDecision.New)
    }

    @Test
    fun tooLargeMagDiffDoesNotMerge() {
        val merger = EarthquakeEventMerger()
        val first = merger.process(makeEvent(magnitude = 5.8))
        assertTrue(first is MergeDecision.New)

        val bigDiff = merger.process(makeEvent(
            id = "FAN-CENC_big",
            magnitude = 7.0,
        ))
        assertTrue(bigDiff is MergeDecision.New)
    }

    @Test
    fun sourceCountIncreaseReturnsUpdated() {
        val merger = EarthquakeEventMerger()
        merger.process(makeEvent(
            id = "FAN-CENC_A",
            source = "FAN-CENC",
            magnitude = 5.0,
        ))

        val otherSource = merger.process(makeEvent(
            id = "Wolfx-CENC_B",
            source = "Wolfx-CENC",
            magnitude = 5.0,
        ))
        assertTrue(otherSource is MergeDecision.Updated)
        val updated = (otherSource as MergeDecision.Updated).event
        assertEquals(2, updated.sourceReports.size)
        assertTrue(updated.isMerged)
    }

    @Test
    fun magnitudeIncreaseReturnsUpdated() {
        val merger = EarthquakeEventMerger()
        merger.process(makeEvent(
            id = "FAN-CENC_A",
            magnitude = 5.0,
        ))

        val higherMag = merger.process(makeEvent(
            id = "FAN-CEA_B",
            source = "FAN-CEA",
            magnitude = 5.5,
        ))
        assertTrue(higherMag is MergeDecision.Updated)
        val updated = (higherMag as MergeDecision.Updated).event
        assertEquals(5.5, updated.magnitude.value, 0.0)
    }

    @Test
    fun mergedEventUsesCanonicalId() {
        val merger = EarthquakeEventMerger()
        val first = merger.process(makeEvent(id = "FAN-CENC_raw1"))
        val canonicalId = (first as MergeDecision.New).event.canonicalId

        val second = merger.process(makeEvent(
            id = "Wolfx-CENC_raw2",
            source = "Wolfx-CENC",
        ))
        val mergedCanonicalId = when (second) {
            is MergeDecision.Updated -> second.event.canonicalId
            is MergeDecision.Duplicate -> second.event.canonicalId
            else -> ""
        }
        assertEquals(canonicalId, mergedCanonicalId)
    }

    @Test
    fun mergedSourceCountInUpdateCount() {
        val merger = EarthquakeEventMerger()
        merger.process(makeEvent(id = "FAN-CENC_A"))
        val result = merger.process(makeEvent(
            id = "Wolfx-CENC_B",
            source = "Wolfx-CENC",
            magnitude = 5.3,
        ))
        assertTrue(result is MergeDecision.Updated)
        assertEquals(1, (result as MergeDecision.Updated).event.updateCount)
    }

    @Test
    fun higherPriorityIncomingSourceReplacesLowerPriorityEpicenter() {
        val merger = EarthquakeEventMerger()
        merger.process(makeEvent(
            id = "Wolfx-CENC_first",
            source = "Wolfx-CENC",
            placeName = "31.2, 103.8",
        ))

        val result = merger.process(makeEvent(
            id = "FAN-CENC_second",
            source = "FAN-CENC",
            placeName = "四川阿坝州汶川县",
            magnitude = 5.9,
        ))

        assertTrue(result is MergeDecision.Updated)
        assertEquals("四川阿坝州汶川县", (result as MergeDecision.Updated).event.epicenter.placeName)
    }
}
