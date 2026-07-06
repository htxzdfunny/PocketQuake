package top.qmqaq.pquake.data.history

import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeEventKind
import top.qmqaq.pquake.data.model.QuakeMagnitude

data class HistoricalQuakeEvent(
    val id: String,
    val rawId: String = id.substringAfter('_', id),
    val source: String,
    val epicenter: Epicenter,
    val magnitude: QuakeMagnitude,
    val depthKm: Double,
    val occurredAtMillis: Long,
    val url: String?,
    val maxIntensity: String?,
    val isAutomatic: Boolean = false,
    val isCanceled: Boolean = false,
    val kind: QuakeEventKind = QuakeEventKind.HISTORY,
) {
    init {
        require(id.isNotBlank()) { "History event id must not be blank." }
        require(source.isNotBlank()) { "History source must not be blank." }
        require(depthKm >= 0.0) { "History depth must be non-negative." }
        require(occurredAtMillis > 0L) { "History occurred time must be positive." }
    }

    fun toQuakeEvent(receivedAtMillis: Long = System.currentTimeMillis()): QuakeEvent =
        QuakeEvent(
            id = id,
            source = source,
            kind = kind,
            epicenter = epicenter,
            magnitude = magnitude,
            depthKm = depthKm,
            occurredAtMillis = occurredAtMillis,
            receivedAtMillis = receivedAtMillis,
            canonicalId = id,
        )
}
