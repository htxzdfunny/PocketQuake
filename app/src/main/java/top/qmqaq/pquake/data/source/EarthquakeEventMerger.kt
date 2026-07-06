package top.qmqaq.pquake.data.source

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import top.qmqaq.pquake.core.AppLog
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude
import top.qmqaq.pquake.data.model.SourceReport
import top.qmqaq.pquake.data.model.WarningLevel
import java.util.LinkedHashMap
import java.util.Locale

sealed interface MergeDecision {
    data class New(val event: QuakeEvent) : MergeDecision
    data class Updated(val event: QuakeEvent) : MergeDecision
    data class Duplicate(val event: QuakeEvent) : MergeDecision
}

class EarthquakeEventMerger(
    private val timeMatchWindowMs: Long = 120_000L,
    private val relaxedTimeWindowMs: Long = 300_000L,
    private val distanceMatchKm: Double = 30.0,
    private val relaxedDistanceKm: Double = 50.0,
    private val magMatchThreshold: Double = 0.5,
    private val relaxedMagThreshold: Double = 0.8,
    private val maxCacheSize: Int = 500,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val tag = "EventMerger"
    private val canonicalCache = LinkedHashMap<String, QuakeEvent>()
    private val rawIdIndex = HashMap<String, String>()

    fun process(event: QuakeEvent): MergeDecision {
        evictExpired()

        val rawKey = event.id
        rawIdIndex[rawKey]?.let { knownCanonicalId ->
            val cached = canonicalCache[knownCanonicalId]
            if (cached != null) {
                return mergeInto(cached, event, knownCanonicalId)
            }
        }

        for ((canonicalId, cached) in canonicalCache) {
            if (isSameEarthquake(cached, event)) {
                return mergeInto(cached, event, canonicalId)
            }
        }

        val tentativeCanonicalId = buildCanonicalId(event)
        val newEvent = event.copy(
            id = tentativeCanonicalId,
            canonicalId = tentativeCanonicalId,
            sourceReports = listOf(
                SourceReport(
                    sourceName = event.source,
                    rawEventId = event.id,
                    receivedAtMillis = event.receivedAtMillis,
                ),
            ),
        )
        canonicalCache[tentativeCanonicalId] = newEvent
        rawIdIndex[rawKey] = tentativeCanonicalId
        AppLog.i(tag, "新事件 canonicalId=$tentativeCanonicalId M=${event.magnitude.label} ${event.epicenter.placeName}")
        return MergeDecision.New(newEvent)
    }

    private fun mergeInto(
        cached: QuakeEvent,
        incoming: QuakeEvent,
        canonicalId: String,
    ): MergeDecision {
        val rawKey = incoming.id
        rawIdIndex[rawKey] = canonicalId

        val existingReport = cached.sourceReports.find {
            it.sourceName == incoming.source && it.rawEventId == incoming.id
        }
        if (existingReport != null) {
            AppLog.d(tag, "重复来源 [${incoming.source}] ${incoming.id}，静默吸收")
            return MergeDecision.Duplicate(cached)
        }

        val newReports = cached.sourceReports + SourceReport(
            sourceName = incoming.source,
            rawEventId = incoming.id,
            receivedAtMillis = incoming.receivedAtMillis,
        )

        val bestMag = selectBestMagnitude(cached, incoming)
        val bestEpicenter = selectBestEpicenter(cached, incoming)
        val bestTime = if (abs(incoming.occurredAtMillis - cached.occurredAtMillis) < 60_000L) {
            cached.occurredAtMillis
        } else {
            incoming.occurredAtMillis
        }
        val bestDepth = if (incoming.depthKm > 0.0) incoming.depthKm else cached.depthKm
        val bestWarningLevel = WarningLevel.fromMagnitude(bestMag.value)

        val merged = QuakeEvent(
            id = canonicalId,
            source = buildSourceDisplay(newReports),
            epicenter = bestEpicenter,
            magnitude = bestMag,
            depthKm = bestDepth,
            occurredAtMillis = bestTime,
            receivedAtMillis = maxOf(cached.receivedAtMillis, incoming.receivedAtMillis),
            warningLevel = bestWarningLevel,
            canonicalId = canonicalId,
            sourceReports = newReports,
            isMerged = newReports.size > 1,
            updateCount = cached.updateCount + 1,
        )

        val magChange = abs(bestMag.value - cached.magnitude.value)
        val levelUp = bestWarningLevel.ordinal > cached.warningLevel.ordinal
        val positionChanged = bestEpicenter != cached.epicenter
        val sourceCountIncreased = newReports.size > cached.sourceReports.size
        val becameMultiSource = cached.sourceReports.size == 1 && newReports.size >= 2
        val substantialChange = magChange >= 0.3 || levelUp || positionChanged || becameMultiSource

        if (substantialChange) {
            canonicalCache[canonicalId] = merged
            AppLog.i(tag, "事件更新 canonicalId=$canonicalId 来源数=${newReports.size} M=${bestMag.label}")
            return MergeDecision.Updated(merged)
        }

        canonicalCache[canonicalId] = merged
        AppLog.d(tag, "多来源确认 canonicalId=$canonicalId 来源数=${newReports.size}（无实质变化）")
        return MergeDecision.Duplicate(merged)
    }

    private fun isSameEarthquake(cached: QuakeEvent, incoming: QuakeEvent): Boolean {
        val timeDiffMs = abs(incoming.occurredAtMillis - cached.occurredAtMillis)
        val distKm = haversineDistance(
            cached.epicenter.latitude, cached.epicenter.longitude,
            incoming.epicenter.latitude, incoming.epicenter.longitude,
        )
        val magDiff = abs(incoming.magnitude.value - cached.magnitude.value)

        val isRelatedSource = incoming.source == cached.source ||
            cached.sourceReports.any { it.sourceName == incoming.source }

        val timeOk = timeDiffMs <= timeMatchWindowMs ||
            (isRelatedSource && timeDiffMs <= relaxedTimeWindowMs)
        val distOk = distKm <= distanceMatchKm ||
            (isRelatedSource && distKm <= relaxedDistanceKm)
        val magOk = magDiff <= magMatchThreshold ||
            (isRelatedSource && magDiff <= relaxedMagThreshold)

        return timeOk && distOk && magOk
    }

    private fun selectBestMagnitude(cached: QuakeEvent, incoming: QuakeEvent): QuakeMagnitude {
        return if (incoming.magnitude.value >= cached.magnitude.value) {
            incoming.magnitude
        } else {
            cached.magnitude
        }
    }

    private fun selectBestEpicenter(
        cached: QuakeEvent,
        incoming: QuakeEvent,
    ): Epicenter {
        val cachedPriority = cached.sourceReports
            .minOfOrNull { sourcePriority(it.sourceName) }
            ?: sourcePriority(cached.source)
        val incomingPriority = sourcePriority(incoming.source)
        return if (incomingPriority < cachedPriority) incoming.epicenter else cached.epicenter
    }

    private fun sourcePriority(sourceName: String): Int = when {
        sourceName.startsWith("FAN-CENC") -> 1
        sourceName.startsWith("FAN-CEA") -> 2
        sourceName.startsWith("FAN-") -> 3
        sourceName.startsWith("Wolfx-") -> 4
        else -> 5
    }

    private fun buildSourceDisplay(reports: List<SourceReport>): String {
        val uniqueSources = reports.map { it.sourceName }.distinct()
        return if (uniqueSources.size >= 2) {
            "多来源确认：${uniqueSources.joinToString("、")}"
        } else {
            uniqueSources.firstOrNull() ?: "未知"
        }
    }

    private fun buildCanonicalId(event: QuakeEvent): String {
        val timePart = QuakeTimeParser.formatEpochToUtcCompact(event.occurredAtMillis)
        val latInt = (event.epicenter.latitude * 10).toInt()
        val lngInt = (event.epicenter.longitude * 10).toInt()
        return "canon_${timePart}_${latInt}_${lngInt}"
    }

    private fun evictExpired() {
        val cutoff = nowMillis() - 3_600_000L
        val iterator = canonicalCache.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.value.receivedAtMillis < cutoff) {
                entry.value.sourceReports.forEach { rawIdIndex.remove(it.rawEventId) }
                iterator.remove()
            }
        }
        while (canonicalCache.size > maxCacheSize) {
            val oldest = canonicalCache.entries.first()
            oldest.value.sourceReports.forEach { rawIdIndex.remove(it.rawEventId) }
            canonicalCache.remove(oldest.key)
        }
    }

    companion object {
        private const val EARTH_RADIUS_KM = 6371.0

        fun haversineDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLng / 2).pow(2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return EARTH_RADIUS_KM * c
        }
    }
}
