package top.qmqaq.pquake.data.history

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeMagnitude

class HistoryFilterPolicyTest {

    @Test
    fun conditionsAreCombinedWithAndAfterSourceSelection() {
        val policy = HistoryFilterPolicy(
            HistoryFilterSettings(
                minMagnitude = 4.5,
                enabledSources = setOf("FAN-CENC"),
                fssnReceiveType = FssnReceiveType.AUTOMATIC_AND_OFFICIAL,
                placeWhitelist = "",
            )
        )

        assertTrue(policy.allows(historyEvent(source = "FAN-CENC", magnitude = 4.6)))
        assertFalse(policy.allows(historyEvent(source = "FAN-CENC", magnitude = 4.4)))
        assertFalse(policy.allows(historyEvent(source = "FAN-FSSN", magnitude = 5.0)))
    }

    @Test
    fun zeroMagnitudeThresholdDisablesMagnitudeFiltering() {
        val policy = HistoryFilterPolicy(
            HistoryFilterSettings(
                minMagnitude = 0.0,
                enabledSources = setOf("FAN-CWA"),
            )
        )

        assertTrue(policy.allows(historyEvent(source = "FAN-CWA", magnitude = 1.2)))
    }

    @Test
    fun placeWhitelistBypassesMagnitudeButNotSourceFilter() {
        val policy = HistoryFilterPolicy(
            HistoryFilterSettings(
                minMagnitude = 6.0,
                enabledSources = setOf("FAN-CENC"),
                placeWhitelist = "都江堰|花莲",
            )
        )

        assertTrue(policy.allows(historyEvent(source = "FAN-CENC", magnitude = 3.0, place = "四川成都市都江堰市")))
        assertFalse(policy.allows(historyEvent(source = "FAN-FSSN", magnitude = 3.0, place = "台湾花莲县近海")))
    }

    @Test
    fun fssnOfficialOnlyRejectsAutomaticAndCanceledEvents() {
        val policy = HistoryFilterPolicy(
            HistoryFilterSettings(
                minMagnitude = 0.0,
                enabledSources = setOf("FAN-FSSN"),
                fssnReceiveType = FssnReceiveType.OFFICIAL_ONLY,
            )
        )

        assertTrue(policy.allows(historyEvent(source = "FAN-FSSN", isAutomatic = false, isCanceled = false)))
        assertFalse(policy.allows(historyEvent(source = "FAN-FSSN", isAutomatic = true, isCanceled = false)))
        assertFalse(policy.allows(historyEvent(source = "FAN-FSSN", isAutomatic = false, isCanceled = true)))
    }

    private fun historyEvent(
        source: String,
        magnitude: Double = 5.0,
        place: String = "测试震中",
        isAutomatic: Boolean = false,
        isCanceled: Boolean = false,
    ) = HistoricalQuakeEvent(
        id = "${source}_test",
        rawId = "test",
        source = source,
        epicenter = Epicenter(30.0, 103.0, place),
        magnitude = QuakeMagnitude(magnitude),
        depthKm = 10.0,
        occurredAtMillis = 1_779_350_000_000L,
        url = null,
        maxIntensity = null,
        isAutomatic = isAutomatic,
        isCanceled = isCanceled,
    )
}
