package top.qmqaq.pquake

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.core.time.NtpDefaults
import top.qmqaq.pquake.core.time.NtpSyncResult
import top.qmqaq.pquake.core.time.NtpTimeSource

class NtpTimeSourceTest {

    @Test
    fun defaultStatusEnablesNtpWithAliyunServer() {
        val timeSource = NtpTimeSource(systemNowMillis = { 1_000L })

        val status = timeSource.status

        assertTrue(status.enabled)
        assertFalse(status.synchronized)
        assertEquals(NtpDefaults.DEFAULT_SERVER, status.server)
    }

    @Test
    fun syncedTimeUsesNtpOffset() {
        val timeSource = NtpTimeSource(systemNowMillis = { 10_000L })

        timeSource.applySyncSuccess(
            NtpSyncResult(
                server = "ntp.aliyun.com",
                offsetMillis = 1_500L,
                roundTripMillis = 42L,
                syncedAtMillis = 10_000L,
            )
        )

        assertEquals(11_500L, timeSource.nowMillis())
        assertTrue(timeSource.status.synchronized)
    }

    @Test
    fun syncFailureFallsBackToSystemTimeAndReportsUnsynced() {
        val timeSource = NtpTimeSource(systemNowMillis = { 20_000L })

        timeSource.applySyncFailure(
            server = "ntp.aliyun.com",
            message = "timeout",
        )

        assertEquals(20_000L, timeSource.nowMillis())
        assertTrue(timeSource.status.enabled)
        assertFalse(timeSource.status.synchronized)
        assertEquals("timeout", timeSource.status.errorMessage)
    }

    @Test
    fun disabledNtpUsesSystemTime() {
        val timeSource = NtpTimeSource(systemNowMillis = { 30_000L })

        timeSource.disable(server = "time.example.com")

        assertEquals(30_000L, timeSource.nowMillis())
        assertFalse(timeSource.status.enabled)
        assertFalse(timeSource.status.synchronized)
        assertEquals("time.example.com", timeSource.status.server)
    }
}
