package top.qmqaq.pquake

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.core.notification.AlertNotificationPolicy
import top.qmqaq.pquake.core.notification.AlertNotificationSettings
import top.qmqaq.pquake.core.notification.NotificationChannels
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude
import top.qmqaq.pquake.data.model.WarningLevel

class AlertNotificationPolicyTest {
    @Test
    fun severeEventUsesUrgentChannelAndFullScreenAlert() {
        val profile = AlertNotificationPolicy.from(
            event = event(warningLevel = WarningLevel.SEVERE),
            settings = AlertNotificationSettings(),
        )

        assertTrue(profile.shouldNotify)
        assertEquals(NotificationChannels.URGENT_ALERT_CHANNEL_ID, profile.channelId)
        assertTrue(profile.useFullScreenIntent)
        assertTrue(profile.useVibration)
        assertTrue(profile.useSound)
    }

    @Test
    fun warningEventUsesUrgentChannelWithoutFullScreenAlert() {
        val profile = AlertNotificationPolicy.from(
            event = event(warningLevel = WarningLevel.WARNING),
            settings = AlertNotificationSettings(),
        )

        assertTrue(profile.shouldNotify)
        assertEquals(NotificationChannels.URGENT_ALERT_CHANNEL_ID, profile.channelId)
        assertFalse(profile.useFullScreenIntent)
    }

    @Test
    fun watchEventUsesRegularChannelWithoutFullScreenAlert() {
        val profile = AlertNotificationPolicy.from(
            event = event(warningLevel = WarningLevel.WATCH),
            settings = AlertNotificationSettings(),
        )

        assertTrue(profile.shouldNotify)
        assertEquals(NotificationChannels.ALERT_CHANNEL_ID, profile.channelId)
        assertFalse(profile.useFullScreenIntent)
    }

    @Test
    fun disabledNotificationsSuppressAlert() {
        val profile = AlertNotificationPolicy.from(
            event = event(warningLevel = WarningLevel.SEVERE),
            settings = AlertNotificationSettings(notificationsEnabled = false),
        )

        assertFalse(profile.shouldNotify)
        assertEquals(NotificationChannels.SILENT_ALERT_CHANNEL_ID, profile.channelId)
        assertFalse(profile.useFullScreenIntent)
        assertFalse(profile.useVibration)
        assertFalse(profile.useSound)
    }

    @Test
    fun disabledVibrationAndSoundAreReflectedInProfile() {
        val profile = AlertNotificationPolicy.from(
            event = event(warningLevel = WarningLevel.SEVERE),
            settings = AlertNotificationSettings(
                vibrationEnabled = false,
                soundEnabled = false,
            ),
        )

        assertTrue(profile.shouldNotify)
        assertEquals(NotificationChannels.URGENT_ALERT_SILENT_CHANNEL_ID, profile.channelId)
        assertTrue(profile.useFullScreenIntent)
        assertFalse(profile.useVibration)
        assertFalse(profile.useSound)
    }

    @Test
    fun disabledSoundKeepsVibrationOnVibrateOnlyChannel() {
        val profile = AlertNotificationPolicy.from(
            event = event(warningLevel = WarningLevel.SEVERE),
            settings = AlertNotificationSettings(
                vibrationEnabled = true,
                soundEnabled = false,
            ),
        )

        assertTrue(profile.shouldNotify)
        assertEquals(NotificationChannels.URGENT_ALERT_VIBRATE_CHANNEL_ID, profile.channelId)
        assertTrue(profile.useVibration)
        assertFalse(profile.useSound)
    }

    @Test
    fun disabledVibrationKeepsSoundOnSoundOnlyChannel() {
        val profile = AlertNotificationPolicy.from(
            event = event(warningLevel = WarningLevel.WARNING),
            settings = AlertNotificationSettings(
                vibrationEnabled = false,
                soundEnabled = true,
            ),
        )

        assertTrue(profile.shouldNotify)
        assertEquals(NotificationChannels.URGENT_ALERT_SOUND_CHANNEL_ID, profile.channelId)
        assertFalse(profile.useVibration)
        assertTrue(profile.useSound)
    }

    private fun event(warningLevel: WarningLevel): QuakeEvent = QuakeEvent(
        id = "test-id",
        source = "test-source",
        epicenter = Epicenter(
            latitude = 30.0,
            longitude = 104.0,
            placeName = "测试震中",
        ),
        magnitude = QuakeMagnitude(6.5),
        depthKm = 10.0,
        occurredAtMillis = 1_700_000_000_000L,
        receivedAtMillis = 1_700_000_001_000L,
        warningLevel = warningLevel,
    )
}
