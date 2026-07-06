package top.qmqaq.pquake.data.station

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.station.parser.CencIntensityStationParser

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
    fun cencIntensityReportListParsesSummariesForReplayMatching() {
        val listResponse = """{
            "type": "cencirlist_response",
            "Data": [
                {"id": "20260521123456", "oriTime": "2026-05-21 12:34:56", "epiLat": 30.6, "epiLon": 104.1},
                {"id": "20260520090000", "oriTime": "2026-05-20 09:00:00", "epiLat": 25.9, "epiLon": 100.5}
            ]
        }"""

        val reports = CencIntensityStationParser().parseReportList(listResponse)

        assertEquals(2, reports.size)
        assertEquals("20260521123456", reports[0].id)
        assertEquals(30.6, reports[0].latitude!!, 0.0)
        assertTrue(reports[0].occurredAtMillis != null)
        assertEquals("20260521123456", CencIntensityStationParser().parseLatestReportId(listResponse))
    }

    @Test
    fun fetchEventObservationsReturnsMatchingReplayFrameOrNull() = runBlocking {
        val eventTime = 1_779_350_000_000L
        val repository = StationRepository(
            sources = listOf(ReplayStationSource("FAN-CENC-IR", eventTime, frameWithOneStation(eventTime))),
        )

        val hit = repository.fetchEventObservations(
            StationReplayQuery(targetTimeMillis = eventTime, nearLatitude = 30.6, nearLongitude = 104.0),
        )
        val miss = repository.fetchEventObservations(
            StationReplayQuery(targetTimeMillis = eventTime + 3 * 60 * 60_000L),
        )

        assertEquals("FAN-CENC-IR", hit?.source)
        assertEquals(1, hit?.observations?.size)
        assertEquals(null, miss)
    }

    @Test
    fun fetchEventObservationsIsolatesFailingSource() = runBlocking {
        val eventTime = 1_779_350_000_000L
        val repository = StationRepository(
            sources = listOf(
                FailingStationSource("FAN-CENC-IR"),
                ReplayStationSource("Backup-IR", eventTime, frameWithOneStation(eventTime)),
            ),
        )

        val hit = repository.fetchEventObservations(StationReplayQuery(targetTimeMillis = eventTime))

        assertEquals("FAN-CENC-IR", hit?.source)
        assertEquals(1, hit?.observations?.size)
    }

    private fun frameWithOneStation(observedAtMillis: Long) = StationFrame(
        source = "FAN-CENC-IR",
        observedAtMillis = observedAtMillis,
        observations = listOf(
            StationObservation(
                station = SeismicStation("51010001", "FAN-CENC-IR", 30.67, 104.06),
                observedAtMillis = observedAtMillis,
                rawValue = "4.2",
                intensity = 4.2,
                isActive = true,
            ),
        ),
    )
}

private class FailingStationSource(
    override val name: String,
) : SeismicStationSource {
    override suspend fun fetchReplayFrame(query: StationReplayQuery): StationFrame? {
        throw IllegalStateException("network unavailable")
    }
}

private class ReplayStationSource(
    override val name: String,
    private val reportTimeMillis: Long,
    private val frame: StationFrame,
) : SeismicStationSource {
    override suspend fun fetchReplayFrame(query: StationReplayQuery): StationFrame? =
        if (kotlin.math.abs(reportTimeMillis - query.targetTimeMillis) <= query.toleranceMillis) frame else null
}
