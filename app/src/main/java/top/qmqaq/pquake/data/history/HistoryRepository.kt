package top.qmqaq.pquake.data.history

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

class HistoryRepository(
    private val sources: List<EarthquakeHistorySource>,
) {
    suspend fun refresh(
        minMagnitude: Double = 0.0,
        enabledSources: Set<String> = sources.map { it.name }.toSet(),
        fssnReceiveType: FssnReceiveType = FssnReceiveType.AUTOMATIC_AND_OFFICIAL,
        placeWhitelist: String = "",
    ): HistoryRefreshResult = withContext(Dispatchers.IO) {
        val filterPolicy = HistoryFilterPolicy(
            HistoryFilterSettings(
                minMagnitude = minMagnitude,
                enabledSources = enabledSources,
                fssnReceiveType = fssnReceiveType,
                placeWhitelist = placeWhitelist,
            )
        )
        val statuses = mutableListOf<HistorySourceStatus>()
        val collected = mutableListOf<HistoricalQuakeEvent>()

        sources.filter { it.name in enabledSources }.forEach { source ->
            when (val result = source.refresh()) {
                is HistorySourceResult.Success -> {
                    statuses += HistorySourceStatus.Updated(
                        sourceName = result.sourceName,
                        itemCount = result.events.size,
                        refreshedAtMillis = result.refreshedAtMillis,
                    )
                    collected += result.events
                }
                is HistorySourceResult.Failure -> {
                    statuses += HistorySourceStatus.Error(
                        sourceName = result.sourceName,
                        message = result.reason,
                    )
                }
            }
        }

        HistoryRefreshResult(
            events = collected
                .filter { filterPolicy.allows(it) }
                .deduplicate()
                .sortedByDescending { it.occurredAtMillis },
            statuses = statuses,
        )
    }

    private fun List<HistoricalQuakeEvent>.deduplicate(): List<HistoricalQuakeEvent> {
        val result = mutableListOf<HistoricalQuakeEvent>()
        for (event in this) {
            val duplicate = result.any { existing ->
                existing.id == event.id || (
                    abs(existing.occurredAtMillis - event.occurredAtMillis) <= SAME_EVENT_TIME_WINDOW_MILLIS &&
                        abs(existing.epicenter.latitude - event.epicenter.latitude) <= SAME_EVENT_DEGREES &&
                        abs(existing.epicenter.longitude - event.epicenter.longitude) <= SAME_EVENT_DEGREES &&
                        abs(existing.magnitude.value - event.magnitude.value) <= SAME_EVENT_MAGNITUDE
                    )
            }
            if (!duplicate) result += event
        }
        return result
    }

    companion object {
        private const val SAME_EVENT_TIME_WINDOW_MILLIS = 120_000L
        private const val SAME_EVENT_DEGREES = 0.3
        private const val SAME_EVENT_MAGNITUDE = 0.5
    }
}
