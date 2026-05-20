package top.qmqaq.pquake

import org.junit.Assert.assertEquals
import org.junit.Test
import top.qmqaq.pquake.core.time.DeviceTimeFormatter
import java.util.TimeZone

class DeviceTimeFormatterTest {
    @Test
    fun formatsEpochMillisInProvidedDeviceTimeZone() {
        val epochMillis = 0L
        val formatted = DeviceTimeFormatter.formatDetailTimestamp(
            epochMillis = epochMillis,
            timeZone = TimeZone.getTimeZone("Asia/Hong_Kong"),
        )

        assertEquals("1970-01-01 08:00:00", formatted)
    }
}
