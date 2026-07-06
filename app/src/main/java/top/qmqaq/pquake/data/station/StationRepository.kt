package top.qmqaq.pquake.data.station

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StationRepository(
    private val primarySources: List<SeismicStationSource>,
    private val fallbackSource: SeismicStationSource = MockStationSource(),
) {
    suspend fun refreshOnce(): StationRefreshResult = withContext(Dispatchers.IO) {
        val statuses = mutableListOf<StationSourceStatus>()

        for (source in primarySources) {
            val frame = runCatching { source.fetchFrame() }
                .onFailure {
                    statuses += StationSourceStatus.Error(
                        sourceName = source.name,
                        message = it.message ?: "station refresh failed",
                    )
                }
                .getOrNull()

            if (frame != null) {
                statuses += StationSourceStatus.Updated(source.name, frame.observations.size, frame.observedAtMillis)
                return@withContext StationRefreshResult(frame, statuses)
            }
        }

        val fallbackFrame = fallbackSource.fetchFrame()
        statuses += StationSourceStatus.Updated(
            sourceName = fallbackSource.name,
            observationCount = fallbackFrame.observations.size,
            observedAtMillis = fallbackFrame.observedAtMillis,
        )
        StationRefreshResult(fallbackFrame, statuses)
    }
}

