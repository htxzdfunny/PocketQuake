package top.qmqaq.pquake.core.notification

import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.WarningLevel

data class AlertNotificationSettings(
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
)

data class AlertNotificationProfile(
    val shouldNotify: Boolean,
    val channelId: String,
    val useFullScreenIntent: Boolean,
    val useVibration: Boolean,
    val useSound: Boolean,
)

object AlertNotificationPolicy {
    fun from(
        event: QuakeEvent,
        settings: AlertNotificationSettings,
    ): AlertNotificationProfile {
        if (!settings.notificationsEnabled) {
            return AlertNotificationProfile(
                shouldNotify = false,
                channelId = NotificationChannels.SILENT_ALERT_CHANNEL_ID,
                useFullScreenIntent = false,
                useVibration = false,
                useSound = false,
            )
        }

        val urgent = event.warningLevel == WarningLevel.WARNING ||
            event.warningLevel == WarningLevel.SEVERE
        val channelId = when {
            urgent -> alertChannelFor(
                sound = settings.soundEnabled,
                vibration = settings.vibrationEnabled,
                both = NotificationChannels.URGENT_ALERT_CHANNEL_ID,
                vibrateOnly = NotificationChannels.URGENT_ALERT_VIBRATE_CHANNEL_ID,
                soundOnly = NotificationChannels.URGENT_ALERT_SOUND_CHANNEL_ID,
                silent = NotificationChannels.URGENT_ALERT_SILENT_CHANNEL_ID,
            )
            else -> alertChannelFor(
                sound = settings.soundEnabled,
                vibration = settings.vibrationEnabled,
                both = NotificationChannels.ALERT_CHANNEL_ID,
                vibrateOnly = NotificationChannels.ALERT_VIBRATE_CHANNEL_ID,
                soundOnly = NotificationChannels.ALERT_SOUND_CHANNEL_ID,
                silent = NotificationChannels.SILENT_ALERT_CHANNEL_ID,
            )
        }

        return AlertNotificationProfile(
            shouldNotify = true,
            channelId = channelId,
            useFullScreenIntent = event.warningLevel == WarningLevel.SEVERE,
            useVibration = settings.vibrationEnabled,
            useSound = settings.soundEnabled,
        )
    }

    private fun alertChannelFor(
        sound: Boolean,
        vibration: Boolean,
        both: String,
        vibrateOnly: String,
        soundOnly: String,
        silent: String,
    ): String = when {
        sound && vibration -> both
        vibration -> vibrateOnly
        sound -> soundOnly
        else -> silent
    }
}
