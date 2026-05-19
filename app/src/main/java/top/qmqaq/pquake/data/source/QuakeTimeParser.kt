package top.qmqaq.pquake.data.source

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object QuakeTimeParser {
    private val format12h by lazy {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    private val format14h by lazy {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    fun parseToEpochMillis(timeStr: String): Long? {
        return format12h.parse(timeStr)?.time
            ?: format14h.parse(timeStr)?.time
    }

    fun formatEpochToUtcCompact(epochMillis: Long): String {
        val compact = SimpleDateFormat("yyyyMMddHHmm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return compact.format(java.util.Date(epochMillis))
    }
}
