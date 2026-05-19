package top.qmqaq.pquake.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val SERVICE_CHANNEL_ID = "pocket_quake_service"
    const val ALERT_CHANNEL_ID = "pocket_quake_alert"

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
        manager.createNotificationChannel(
            NotificationChannel(
                ALERT_CHANNEL_ID,
                "地震预警通知",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "显示地震与预警事件提醒。"
                enableVibration(true)
            }
        )
    }
}