package top.qmqaq.pquake.data.source

import top.qmqaq.pquake.data.model.QuakeEvent

class EventDeduplicator(
    private val timeWindowMs: Long = 300_000L,
    private val maxCacheSize: Int = 500,
) {
    private val seenEvents = LinkedHashMap<String, Long>()

    fun isDuplicate(event: QuakeEvent): Boolean {
        val now = System.currentTimeMillis()
        evictExpired(now)

        val key = event.id
        if (seenEvents.containsKey(key)) return true

        val proximityKey = buildProximityKey(event)
        if (proximityKey != null && seenEvents.containsKey(proximityKey)) return true

        seenEvents[key] = now
        if (proximityKey != null) {
            seenEvents[proximityKey] = now
        }
        return false
    }

    private fun buildProximityKey(event: QuakeEvent): String? {
        val lat = (event.epicenter.latitude * 10).toInt()
        val lng = (event.epicenter.longitude * 10).toInt()
        val mag = event.magnitude.value.toInt()
        return "prox_${lat}_${lng}_m${mag}"
    }

    private fun evictExpired(now: Long) {
        val cutoff = now - timeWindowMs
        val iterator = seenEvents.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.value < cutoff) {
                iterator.remove()
            }
        }
        while (seenEvents.size > maxCacheSize) {
            val oldest = seenEvents.entries.first()
            seenEvents.remove(oldest.key)
        }
    }
}
