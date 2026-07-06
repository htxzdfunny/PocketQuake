package top.qmqaq.pquake.data.history

import top.qmqaq.pquake.data.history.parser.FanHistoryEndpoint
import top.qmqaq.pquake.data.history.parser.WolfxCencHistoryParser

enum class FssnReceiveType {
    AUTOMATIC_AND_OFFICIAL,
    OFFICIAL_ONLY,
}

/** 中国地区历史来源默认集合：FAN 三源 + Wolfx CENC 列表。 */
object HistorySources {
    val defaultEnabled: Set<String> =
        FanHistoryEndpoint.defaultEnabled + WolfxCencHistoryParser.SOURCE_NAME
}

data class HistoryFilterSettings(
    val minMagnitude: Double = 0.0,
    val enabledSources: Set<String> = HistorySources.defaultEnabled,
    val fssnReceiveType: FssnReceiveType = FssnReceiveType.AUTOMATIC_AND_OFFICIAL,
    val placeWhitelist: String = "",
)

class HistoryFilterPolicy(
    private val settings: HistoryFilterSettings,
) {
    private val whitelistKeywords: List<String> =
        settings.placeWhitelist.split('|').map { it.trim() }.filter { it.isNotBlank() }

    fun allows(event: HistoricalQuakeEvent): Boolean {
        if (event.source !in settings.enabledSources) return false
        if (event.source == FanHistoryEndpoint.FSSN.sourceName) {
            if (event.isCanceled) return false
            if (settings.fssnReceiveType == FssnReceiveType.OFFICIAL_ONLY && event.isAutomatic) return false
        }
        if (whitelistKeywords.any { event.epicenter.placeName.contains(it) }) return true
        return settings.minMagnitude == 0.0 || event.magnitude.value >= settings.minMagnitude
    }
}
