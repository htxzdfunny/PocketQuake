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
                channelId = NotificationChannels.ALERT_CHANNEL_ID,
                useFullScreenIntent = false,
                useVibration = false,
                useSound = false,
            )
        }

        return AlertNotificationProfile(
            shouldNotify = true,
            channelId = NotificationChannels.ALERT_CHANNEL_ID,
            useFullScreenIntent = event.warningLevel == WarningLevel.SEVERE,
            useVibration = settings.vibrationEnabled,
            useSound = settings.soundEnabled,
        )
    }
}
