package top.qmqaq.pquake.core.notification

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import top.qmqaq.pquake.MainActivity
import top.qmqaq.pquake.R
import top.qmqaq.pquake.data.model.QuakeEvent

class QuakeNotifier(
    private val context: Context,
) {
    private var lastNotifiedCanonicalId: String? = null
    private var lastNotifiedMagnitude: Double = -1.0
    private var lastNotifiedWarningLevelOrdinal: Int = -1
    private var lastNotifiedSourceCount: Int = 0

    fun buildServiceNotification(statusText: String): Notification {
        NotificationChannels.ensureCreated(context)
        return NotificationCompat.Builder(context, NotificationChannels.SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("PocketQuake 正在监听")
            .setContentText(statusText)
            .setContentIntent(mainActivityIntent())
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun notifyAlert(event: QuakeEvent) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notifyId = event.canonicalId.hashCode()

        val isNewEvent = event.canonicalId != lastNotifiedCanonicalId
        val magIncrease = event.magnitude.value - lastNotifiedMagnitude
        val levelUp = event.warningLevel.ordinal > lastNotifiedWarningLevelOrdinal
        val sourceCountUp = event.sourceReports.size > lastNotifiedSourceCount

        if (!isNewEvent && !levelUp && magIncrease < 0.3 && !sourceCountUp) {
            return
        }

        lastNotifiedCanonicalId = event.canonicalId
        lastNotifiedMagnitude = event.magnitude.value
        lastNotifiedWarningLevelOrdinal = event.warningLevel.ordinal
        lastNotifiedSourceCount = event.sourceReports.size

        NotificationChannels.ensureCreated(context)
        val content = QuakeNotificationContent.from(event)
        val notification = NotificationCompat.Builder(context, NotificationChannels.ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
            .setContentIntent(mainActivityIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVibrate(longArrayOf(0L, 300L, 150L, 300L))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifyId, notification)
        } catch (_: SecurityException) {
            return
        }
    }

    private fun mainActivityIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}