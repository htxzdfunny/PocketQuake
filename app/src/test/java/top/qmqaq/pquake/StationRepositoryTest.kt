package top.qmqaq.pquake.data.station

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StationRepositoryTest {

    @Test
    fun cencIntensityDetailParserBuildsChinaStationFrame() {
        val detailResponse = """{
            "type": "cencirdetail_response",
            "Data": {
                "id": "20260521123456",
                "eventTime": "2026-05-21 12:34:56",
                "instrument_intensity_json": [
                    {"stID": "51010001", "stla": 30.67, "stlo": 104.06, "INT": 2.1},
                    {"stID": "51010002", "stla": 30.72, "stlo": 103.99, "INT": 4.2}
                ]
            }
        }"""

        val frame = CencIntensityStationParser().parseDetail(detailResponse)

        assertEquals("FAN-CENC-IR", frame.source)
        assertEquals(2, frame.observations.size)
        assertEquals("51010001", frame.observations[0].station.id)
        assertEquals(30.67, frame.observations[0].station.latitude, 0.0)
        assertEquals(104.06, frame.observations[0].station.longitude, 0.0)
        assertEquals(4.2, frame.maxIntensity, 0.0)
        assertTrue(frame.observations[1].isActive)
    }

    @Test
    fun stationRepositoryFallsBackWhenPrimarySourceFails() = runBlocking {
        val repository = StationRepository(
            primarySources = listOf(FailingStationSource("FAN-CENC-IR")),
            fallbackSource = MockStationSource(name = "China-Station-Mock", nowMillis = { 1_779_350_000_000L }),
        )

        val result = repository.refreshOnce()

        assertEquals("China-Station-Mock", result.frame.source)
        assertTrue(result.statuses.any { it is StationSourceStatus.Error && it.sourceName == "FAN-CENC-IR" })
        assertTrue(result.statuses.any { it is StationSourceStatus.Updated && it.sourceName == "China-Station-Mock" })
    }
}

private class FailingStationSource(
    override val name: String,
) : SeismicStationSource {
    override suspend fun fetchFrame(): StationFrame {
        throw IllegalStateException("network unavailable")
    }
}
