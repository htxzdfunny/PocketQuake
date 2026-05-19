package top.qmqaq.pquake.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class QuakeEventTest {
    @Test
    fun warningLevelFromMagnitudeUsesPlannedSeverityBands() {
        assertEquals(WarningLevel.INFO, WarningLevel.fromMagnitude(2.9))
        assertEquals(WarningLevel.WATCH, WarningLevel.fromMagnitude(4.0))
        assertEquals(WarningLevel.WARNING, WarningLevel.fromMagnitude(5.0))
        assertEquals(WarningLevel.SEVERE, WarningLevel.fromMagnitude(6.0))
    }

    @Test
    fun magnitudeRejectsNegativeValue() {
        assertThrows(IllegalArgumentException::class.java) {
            QuakeMagnitude(value = -0.1)
        }
    }

    @Test
    fun quakeEventUsesMagnitudeToDeriveDefaultWarningLevel() {
        val event = QuakeEvent(
            id = "mock-1",
            source = "Mock",
            epicenter = Epicenter(latitude = 30.67, longitude = 104.06, placeName = "成都附近"),
            magnitude = QuakeMagnitude(5.2),
            depthKm = 12.0,
            occurredAtMillis = 1_700_000_000_000,
            receivedAtMillis = 1_700_000_001_000,
        )

        assertEquals(WarningLevel.WARNING, event.warningLevel)
        assertEquals("M5.2", event.magnitude.label)
    }
}