package top.qmqaq.pquake.domain

import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeEventKind

class RealtimeEventDisplayPolicy(
    private val maxDisplayAgeMillis: Long = 5 * 60 * 1000L,
    private val maxFutureClockSkewMillis: Long = 60 * 1000L,
) {
    fun isDisplayable(event: QuakeEvent, nowMillis: Long): Boolean {
        if (event.kind == QuakeEventKind.HISTORY) return false
        val ageMillis = nowMillis - event.occurredAtMillis
        if (ageMillis < -maxFutureClockSkewMillis) return false
        return ageMillis <= maxDisplayAgeMillis
    }

    fun selectLatest(
        current: QuakeEvent?,
        incoming: QuakeEvent,
        nowMillis: Long,
    ): QuakeEvent? {
        if (!isDisplayable(incoming, nowMillis)) return current
        if (current == null || !isDisplayable(current, nowMillis)) return incoming
        return if (incoming.occurredAtMillis >= current.occurredAtMillis) incoming else current
    }
}
