package top.qmqaq.pquake.core.time

import kotlin.math.roundToLong

object SntpPacket {
    const val PACKET_SIZE = 48
    const val TRANSMIT_TIME_OFFSET = 40

    private const val NTP_MODE_CLIENT = 3
    private const val NTP_VERSION = 3
    private const val UNIX_EPOCH_OFFSET_SECONDS = 2_208_988_800L

    fun createRequest(epochMillis: Long): ByteArray {
        return ByteArray(PACKET_SIZE).also { buffer ->
            buffer[0] = ((NTP_VERSION shl 3) or NTP_MODE_CLIENT).toByte()
            writeTimestamp(buffer, TRANSMIT_TIME_OFFSET, epochMillis)
        }
    }

    fun readTimestamp(buffer: ByteArray, offset: Int): Long {
        val seconds = readUnsignedInt(buffer, offset)
        val fraction = readUnsignedInt(buffer, offset + 4)
        if (seconds == 0L && fraction == 0L) return 0L

        val unixSeconds = seconds - UNIX_EPOCH_OFFSET_SECONDS
        val millisFraction = (fraction.toDouble() * 1000.0 / 0x1_0000_0000L).roundToLong()
        return unixSeconds * 1000L + millisFraction
    }

    fun writeTimestamp(buffer: ByteArray, offset: Int, epochMillis: Long) {
        val seconds = epochMillis / 1000L + UNIX_EPOCH_OFFSET_SECONDS
        val millis = epochMillis % 1000L
        val fraction = (millis * 0x1_0000_0000L) / 1000L

        writeUnsignedInt(buffer, offset, seconds)
        writeUnsignedInt(buffer, offset + 4, fraction)
    }

    private fun readUnsignedInt(buffer: ByteArray, offset: Int): Long {
        return ((buffer[offset].toLong() and 0xffL) shl 24) or
            ((buffer[offset + 1].toLong() and 0xffL) shl 16) or
            ((buffer[offset + 2].toLong() and 0xffL) shl 8) or
            (buffer[offset + 3].toLong() and 0xffL)
    }

    private fun writeUnsignedInt(buffer: ByteArray, offset: Int, value: Long) {
        buffer[offset] = (value shr 24).toByte()
        buffer[offset + 1] = (value shr 16).toByte()
        buffer[offset + 2] = (value shr 8).toByte()
        buffer[offset + 3] = value.toByte()
    }
}
