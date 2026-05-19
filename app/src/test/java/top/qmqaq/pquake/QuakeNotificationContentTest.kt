package top.qmqaq.pquake.core.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude
import top.qmqaq.pquake.data.model.SourceReport
import top.qmqaq.pquake.data.model.WarningLevel

class QuakeNotificationContentTest {
    @Test
    fun alertContentContainsSeverityMagnitudeAndDisclaimer() {
        val event = QuakeEvent(
            id = "evt-2",
            source = "Mock",
            epicenter = Epicenter(latitude = 39.9, longitude = 116.4, placeName = "北京附近"),
            magnitude = QuakeMagnitude(6.1),
            depthKm = 8.0,
            occurredAtMillis = 1_700_000_000_000,
            receivedAtMillis = 1_700_000_001_000,
        )

        val content = QuakeNotificationContent.from(event)

        assertEquals("强预警 · M6.1", content.title)
        assertTrue(content.text.contains("北京附近"))
        assertTrue(content.text.contains("仅供学习和辅助参考"))
        assertEquals(WarningLevel.SEVERE, content.warningLevel)
    }

    @Test
    fun multiSourceEventShowsMergedConfirmation() {
        val event = QuakeEvent(
            id = "canon_test",
            source = "多来源确认：FAN-CENC、FAN-CEA",
            epicenter = Epicenter(latitude = 30.67, longitude = 104.06, placeName = "成都附近"),
            magnitude = QuakeMagnitude(5.2),
            depthKm = 12.0,
            occurredAtMillis = 1_700_000_000_000,
            receivedAtMillis = 1_700_000_001_000,
            sourceReports = listOf(
                SourceReport("FAN-CENC", "FAN-CENC_AU.123", 1_700_000_001_000),
                SourceReport("FAN-CEA", "FAN-CEA_evt.456", 1_700_000_002_000),
            ),
            isMerged = true,
        )

        val content = QuakeNotificationContent.from(event)

        assertEquals("预警 · M5.2", content.title)
        assertTrue(content.text.contains("多来源确认（2个来源）"))
    }
}