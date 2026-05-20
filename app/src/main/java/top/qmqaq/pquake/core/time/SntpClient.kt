package top.qmqaq.pquake.core.time

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

interface NtpClient {
    suspend fun sync(server: String): NtpSyncResult
}

class SntpClient(
    private val port: Int = 123,
    private val timeoutMillis: Int = 3_000,
    private val systemNowMillis: () -> Long = System::currentTimeMillis,
) : NtpClient {

    override suspend fun sync(server: String): NtpSyncResult = withContext(Dispatchers.IO) {
        val targetServer = server.ifBlank { NtpDefaults.DEFAULT_SERVER }
        val address = InetAddress.getByName(targetServer)
        DatagramSocket().use { socket ->
            socket.soTimeout = timeoutMillis

            val requestTime = systemNowMillis()
            val requestBuffer = SntpPacket.createRequest(requestTime)
            val request = DatagramPacket(requestBuffer, requestBuffer.size, address, port)
            socket.send(request)

            val responseBuffer = ByteArray(SntpPacket.PACKET_SIZE)
            val response = DatagramPacket(responseBuffer, responseBuffer.size)
            socket.receive(response)
            val responseTime = systemNowMillis()

            val originateTime = SntpPacket
                .readTimestamp(responseBuffer, 24)
                .takeIf { it > 0L }
                ?: requestTime
            val receiveTime = SntpPacket.readTimestamp(responseBuffer, 32)
            val transmitTime = SntpPacket.readTimestamp(responseBuffer, 40)
            val roundTrip = (responseTime - originateTime) - (transmitTime - receiveTime)
            val offset = ((receiveTime - originateTime) + (transmitTime - responseTime)) / 2L

            NtpSyncResult(
                server = targetServer,
                offsetMillis = offset,
                roundTripMillis = roundTrip.coerceAtLeast(0L),
                syncedAtMillis = responseTime + offset,
            )
        }
    }
}
