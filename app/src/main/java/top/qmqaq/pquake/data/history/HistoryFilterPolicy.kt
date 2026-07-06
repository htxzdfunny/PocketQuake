package top.qmqaq.pquake.data.history

enum class FssnReceiveType {
    AUTOMATIC_AND_OFFICIAL,
    OFFICIAL_ONLY,
}

data class HistoryFilterSettings(
    val minMagnitude: Double = 0.0,
    val enabledSources: Set<String> = FanHistoryEndpoint.defaultEnabled,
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
