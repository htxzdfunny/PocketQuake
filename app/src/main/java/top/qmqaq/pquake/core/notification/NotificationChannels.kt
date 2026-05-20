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
    const val ALERT_VIBRATE_CHANNEL_ID = "pocket_quake_alert_vibrate_v2"
    const val ALERT_SOUND_CHANNEL_ID = "pocket_quake_alert_sound_v2"
    const val URGENT_ALERT_CHANNEL_ID = "pocket_quake_alert_urgent_v2"
    const val URGENT_ALERT_VIBRATE_CHANNEL_ID = "pocket_quake_alert_urgent_vibrate_v2"
    const val URGENT_ALERT_SOUND_CHANNEL_ID = "pocket_quake_alert_urgent_sound_v2"
    const val URGENT_ALERT_SILENT_CHANNEL_ID = "pocket_quake_alert_urgent_silent_v2"
    const val SILENT_ALERT_CHANNEL_ID = "pocket_quake_alert_silent_v2"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)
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
            importance = NotificationManager.IMPORTANCE_HIGH,
            vibration = true,
            sound = true,
            bypassDnd = false,
        )
        createAlertChannel(
            manager = manager,
            id = ALERT_VIBRATE_CHANNEL_ID,
            name = "地震预警通知（仅震动）",
            description = "用于关闭声音后的地震预警提醒。",
            importance = NotificationManager.IMPORTANCE_HIGH,
            vibration = true,
            sound = false,
            bypassDnd = false,
        )
        createAlertChannel(
            manager = manager,
            id = ALERT_SOUND_CHANNEL_ID,
            name = "地震预警通知（仅声音）",
            description = "用于关闭震动后的地震预警提醒。",
            importance = NotificationManager.IMPORTANCE_HIGH,
            vibration = false,
            sound = true,
            bypassDnd = false,
        )
        createAlertChannel(
            manager = manager,
            id = URGENT_ALERT_CHANNEL_ID,
            name = "紧急地震预警",
            description = "用于强预警和需要立即关注的地震预警。",
            importance = NotificationManager.IMPORTANCE_HIGH,
            vibration = true,
            sound = true,
            bypassDnd = true,
        )
        createAlertChannel(
            manager = manager,
            id = URGENT_ALERT_VIBRATE_CHANNEL_ID,
            name = "紧急地震预警（仅震动）",
            description = "用于关闭声音后的紧急地震预警。",
            importance = NotificationManager.IMPORTANCE_HIGH,
            vibration = true,
            sound = false,
            bypassDnd = true,
        )
        createAlertChannel(
            manager = manager,
            id = URGENT_ALERT_SOUND_CHANNEL_ID,
            name = "紧急地震预警（仅声音）",
            description = "用于关闭震动后的紧急地震预警。",
            importance = NotificationManager.IMPORTANCE_HIGH,
            vibration = false,
            sound = true,
            bypassDnd = true,
        )
        createAlertChannel(
            manager = manager,
            id = URGENT_ALERT_SILENT_CHANNEL_ID,
            name = "紧急地震预警（静音）",
            description = "用于用户关闭声音和震动后的紧急地震预警。",
            importance = NotificationManager.IMPORTANCE_HIGH,
            vibration = false,
            sound = false,
            bypassDnd = false,
        )
        createAlertChannel(
            manager = manager,
            id = SILENT_ALERT_CHANNEL_ID,
            name = "地震预警通知（静音）",
            description = "用于用户关闭声音和震动后的地震信息提醒。",
            importance = NotificationManager.IMPORTANCE_DEFAULT,
            vibration = false,
            sound = false,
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
