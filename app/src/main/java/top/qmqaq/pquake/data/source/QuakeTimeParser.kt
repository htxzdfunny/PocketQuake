package top.qmqaq.pquake.data.source

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object QuakeTimeParser {
    private val chinaStandardTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")

    fun parseChinaStandardTimeToEpochMillis(timeStr: String): Long? =
        parseToEpochMillis(timeStr, chinaStandardTimeZone)

    fun parseToEpochMillis(timeStr: String): Long? =
        parseChinaStandardTimeToEpochMillis(timeStr)

    private fun parseToEpochMillis(timeStr: String, timeZone: TimeZone): Long? {
        return parseWithPattern(timeStr, "yyyy-MM-dd HH:mm:ss.SSS", timeZone)
            ?: parseWithPattern(timeStr, "yyyy-MM-dd HH:mm:ss", timeZone)
    }

    fun formatEpochToUtcCompact(epochMillis: Long): String {
        val compact = SimpleDateFormat("yyyyMMddHHmm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return compact.format(java.util.Date(epochMillis))
    }

    private fun parseWithPattern(timeStr: String, pattern: String, timeZone: TimeZone): Long? {
        val format = SimpleDateFormat(pattern, Locale.US).apply {
            this.timeZone = timeZone
            isLenient = false
        }
        return runCatching { format.parse(timeStr)?.time }.getOrNull()
    }
}
