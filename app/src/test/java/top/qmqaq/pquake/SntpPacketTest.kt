package top.qmqaq.pquake

import org.junit.Assert.assertEquals
import org.junit.Test
import top.qmqaq.pquake.core.time.SntpPacket

class SntpPacketTest {

    @Test
    fun timestampRoundTripKeepsMilliseconds() {
        val buffer = ByteArray(SntpPacket.PACKET_SIZE)
        val epochMillis = 1_800_000_123_456L

        SntpPacket.writeTimestamp(buffer, 40, epochMillis)
        val decoded = SntpPacket.readTimestamp(buffer, 40)

        assertEquals(epochMillis, decoded)
    }

    @Test
    fun zeroTimestampDecodesAsZero() {
        val buffer = ByteArray(SntpPacket.PACKET_SIZE)

        val decoded = SntpPacket.readTimestamp(buffer, 40)

        assertEquals(0L, decoded)
    }
}
