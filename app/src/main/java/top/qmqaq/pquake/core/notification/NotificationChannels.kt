package top.qmqaq.pquake.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings

object NotificationChannels {
    const val SERVICE_CHANNEL_ID = "pocket_quake_service"
    const val ALERT_CHANNEL_ID = "pocket_quake_alert_v2"

    private val obsoleteAlertChannelIds = listOf(
        "pocket_quake_alert_vibrate_v2",
        "pocket_quake_alert_sound_v2",
        "pocket_quake_alert_urgent_v2",
        "pocket_quake_alert_urgent_vibrate_v2",
        "pocket_quake_alert_urgent_sound_v2",
        "pocket_quake_alert_urgent_silent_v2",
        "pocket_quake_alert_silent_v2",
    )

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)
        obsoleteAlertChannelIds.forEach(manager::deleteNotificationChannel)
        manager.createNotificationChannel(
            NotificationChannel(
                SERVICE_CHANNEL_ID,
                "PocketQuake 监听服务",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "显示 PocketQuake 后台监听状态。"
            }
        )
        createAlertChannel(
            manager = manager,
            id = ALERT_CHANNEL_ID,
            name = "地震预警通知",
            description = "显示地震与预警事件提醒。",
            importance = NotificationManager.IMPORTANCE_MAX,
            vibration = true,
            sound = true,
            bypassDnd = false,
        )
    }

    private fun createAlertChannel(
        manager: NotificationManager,
        id: String,
        name: String,
        description: String,
        importance: Int,
        vibration: Boolean,
        sound: Boolean,
        bypassDnd: Boolean,
    ) {
        manager.createNotificationChannel(
            NotificationChannel(id, name, importance).apply {
                this.description = description
                enableVibration(vibration)
                if (vibration) {
                    vibrationPattern = longArrayOf(0L, 500L, 120L, 500L, 120L, 700L)
                }
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(bypassDnd)
                if (sound) {
                    setSound(defaultAlarmUri(), alarmAudioAttributes())
                } else {
                    setSound(null, null)
                }
            }
        )
    }

    private fun defaultAlarmUri(): Uri = Settings.System.DEFAULT_ALARM_ALERT_URI
        ?: Settings.System.DEFAULT_NOTIFICATION_URI

    private fun alarmAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
}
