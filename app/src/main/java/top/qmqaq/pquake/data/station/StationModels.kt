package top.qmqaq.pquake.data.station

data class SeismicStation(
    val id: String,
    val source: String,
    val latitude: Double,
    val longitude: Double,
    val name: String = id,
) {
    init {
        require(id.isNotBlank()) { "Station id must not be blank." }
        require(source.isNotBlank()) { "Station source must not be blank." }
        require(latitude in -90.0..90.0) { "Station latitude must be between -90 and 90." }
        require(longitude in -180.0..180.0) { "Station longitude must be between -180 and 180." }
    }
}

data class StationObservation(
    val station: SeismicStation,
    val observedAtMillis: Long,
    val rawValue: String,
    val intensity: Double,
    val isActive: Boolean,
)

data class StationFrame(
    val source: String,
    val observedAtMillis: Long,
    val observations: List<StationObservation>,
) {
    val maxIntensity: Double = observations.maxOfOrNull { it.intensity } ?: 0.0
    val activeCount: Int = observations.count { it.isActive }
}

sealed interface StationSourceStatus {
    val sourceName: String

    data class Updated(
        override val sourceName: String,
        val observationCount: Int,
        val observedAtMillis: Long,
    ) : StationSourceStatus

    data class Error(
        override val sourceName: String,
        val message: String,
    ) : StationSourceStatus
}

data class StationRefreshResult(
    val frame: StationFrame,
    val statuses: List<StationSourceStatus>,
)

