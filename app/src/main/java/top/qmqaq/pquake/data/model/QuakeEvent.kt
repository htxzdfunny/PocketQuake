package top.qmqaq.pquake.data.model

data class QuakeEvent(
    val id: String,
    val source: String,
    val kind: QuakeEventKind = QuakeEventKind.EEW,
    val epicenter: Epicenter,
    val magnitude: QuakeMagnitude,
    val depthKm: Double,
    val occurredAtMillis: Long,
    val receivedAtMillis: Long = System.currentTimeMillis(),
    val warningLevel: WarningLevel = WarningLevel.fromMagnitude(magnitude.value),
    val canonicalId: String = id,
    val sourceReports: List<SourceReport> = emptyList(),
    val isMerged: Boolean = false,
    val updateCount: Int = 0,
) {
    init {
        require(id.isNotBlank()) { "Event id must not be blank." }
        require(source.isNotBlank()) { "Source must not be blank." }
        require(canonicalId.isNotBlank()) { "Canonical id must not be blank." }
        require(depthKm >= 0.0) { "Depth must be non-negative." }
        require(occurredAtMillis > 0L) { "Occurred time must be positive." }
        require(receivedAtMillis > 0L) { "Received time must be positive." }
    }
}
