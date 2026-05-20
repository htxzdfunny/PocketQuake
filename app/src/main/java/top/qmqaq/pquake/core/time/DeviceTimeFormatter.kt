package top.qmqaq.pquake.core.time

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DeviceTimeFormatter {
    fun formatHomeTimestamp(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault(),
    ): String = format(epochMillis, "MM-dd HH:mm:ss", timeZone, locale)

    fun formatDetailTimestamp(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault(),
    ): String = format(epochMillis, "yyyy-MM-dd HH:mm:ss", timeZone, locale)

    private fun format(
        epochMillis: Long,
        pattern: String,
        timeZone: TimeZone,
        locale: Locale,
    ): String {
        val formatter = SimpleDateFormat(pattern, locale).apply {
            this.timeZone = timeZone
        }
        return formatter.format(Date(epochMillis))
    }
}
