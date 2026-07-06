package top.qmqaq.pquake.data.history

interface EarthquakeHistorySource {
    val name: String
    suspend fun refresh(): HistorySourceResult
}

sealed interface HistorySourceResult {
    val sourceName: String

    data class Success(
        override val sourceName: String,
        val events: List<HistoricalQuakeEvent>,
        val refreshedAtMillis: Long,
    ) : HistorySourceResult

    data class Failure(
        override val sourceName: String,
        val reason: String,
    ) : HistorySourceResult
}

sealed interface HistorySourceStatus {
    val sourceName: String

    data class Updated(
        override val sourceName: String,
        val itemCount: Int,
        val refreshedAtMillis: Long,
    ) : HistorySourceStatus

    data class Error(
        override val sourceName: String,
        val message: String,
    ) : HistorySourceStatus
}

data class HistoryRefreshResult(
    val events: List<HistoricalQuakeEvent>,
    val statuses: List<HistorySourceStatus>,
)

