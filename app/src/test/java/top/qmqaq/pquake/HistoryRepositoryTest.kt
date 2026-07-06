package top.qmqaq.pquake.data.history

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEventKind
import top.qmqaq.pquake.data.model.QuakeMagnitude
import top.qmqaq.pquake.domain.WarningDecisionEngine

class HistoryRepositoryTest {

    @Test
    fun historyRepositorySortsFiltersDeduplicatesAndIsolatesSourceFailures() = runBlocking {
        val repository = HistoryRepository(
            sources = listOf(
                FakeHistorySource(
                    "FAN-CENC",
                    listOf(
                        historyEvent("same", "FAN-CENC", 5.1, 2000L),
                        historyEvent("small", "FAN-CENC", 2.2, 3000L),
                    ),
                ),
                FakeHistorySource(
                    "FAN-FSSN",
                    listOf(historyEvent("same", "FAN-FSSN", 5.0, 2010L)),
                ),
                FailingHistorySource("Broken"),
            ),
        )

        val result = repository.refresh(
            minMagnitude = 3.0,
            enabledSources = setOf("FAN-CENC", "FAN-FSSN", "Broken"),
        )

        assertEquals(1, result.events.size)
        assertEquals("FAN-CENC_same", result.events.single().id)
        assertEquals(listOf("Broken"), result.statuses.filterIsInstance<HistorySourceStatus.Error>().map { it.sourceName })
    }

    @Test
    fun historyEventsConvertedToQuakeEventsDoNotTriggerRealtimeWarnings() {
        val event = historyEvent("hist", "FAN-CENC", 6.8, 1_779_350_000_000L)
            .toQuakeEvent(receivedAtMillis = 1_779_350_001_000L)

        val decision = WarningDecisionEngine().evaluate(event, nowMillis = 1_779_350_001_000L)

        assertEquals(QuakeEventKind.HISTORY, event.kind)
        assertTrue(decision.reason.contains("历史"))
        assertEquals(false, decision.shouldNotify)
    }

    private fun historyEvent(
        id: String,
        source: String,
        magnitude: Double,
        occurredAtMillis: Long,
    ) = HistoricalQuakeEvent(
        id = "${source}_$id",
        source = source,
        epicenter = Epicenter(30.0, 100.0, "测试震中"),
        magnitude = QuakeMagnitude(magnitude),
        depthKm = 10.0,
        occurredAtMillis = occurredAtMillis,
        url = null,
        maxIntensity = null,
    )
}

private class FakeHistorySource(
    override val name: String,
    private val events: List<HistoricalQuakeEvent>,
) : EarthquakeHistorySource {
    override suspend fun refresh(): HistorySourceResult =
        HistorySourceResult.Success(name, events, refreshedAtMillis = 100L)
}

private class FailingHistorySource(
    override val name: String,
) : EarthquakeHistorySource {
    override suspend fun refresh(): HistorySourceResult =
        HistorySourceResult.Failure(name, "boom")
}
