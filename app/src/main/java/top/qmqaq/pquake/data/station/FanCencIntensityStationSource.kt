package top.qmqaq.pquake.data.station

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

class FanCencIntensityStationSource(
    private val urls: List<String> = FAN_WS_URLS,
    private val client: OkHttpClient = defaultClient,
    private val parser: CencIntensityStationParser = CencIntensityStationParser(),
) : SeismicStationSource {
    override val name: String = CencIntensityStationParser.SOURCE_NAME

    override suspend fun fetchFrame(): StationFrame {
        var lastError: Throwable? = null
        for (url in urls) {
            runCatching { return fetchFrameFrom(url) }
                .onFailure { lastError = it }
        }
        throw lastError ?: IllegalStateException("CENC intensity station refresh failed")
    }

    private suspend fun fetchFrameFrom(url: String): StationFrame =
        withTimeout(20_000L) {
            suspendCancellableCoroutine { continuation ->
                val resumed = AtomicBoolean(false)
                var socket: WebSocket? = null
                fun finish(result: Result<StationFrame>) {
                    if (resumed.compareAndSet(false, true)) {
                        socket?.close(1000, "station response received")
                        continuation.resumeWith(result)
                    }
                }

                val request = Request.Builder().url(url).build()
                socket = client.newWebSocket(
                    request,
                    object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            webSocket.send("cencirlist")
                        }

                        override fun onMessage(webSocket: WebSocket, text: String) {
                            when (parser.responseType(text)) {
                                "cencirlist_response" -> {
                                    val id = parser.parseLatestReportId(text)
                                    if (id != null) {
                                        webSocket.send("""{"type":"cencirdetail","id":"$id"}""")
                                    }
                                }
                                "cencirdetail_response" -> {
                                    finish(runCatching { parser.parseDetail(text) })
                                }
                            }
                        }

                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                            finish(Result.failure(t))
                        }

                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                            if (!resumed.get()) {
                                finish(Result.failure(IllegalStateException(reason.ifBlank { "FAN WebSocket closed" })))
                            }
                        }
                    }
                )
                continuation.invokeOnCancellation { socket?.cancel() }
            }
        }

    companion object {
        val FAN_WS_URLS: List<String> = listOf(
            "wss://ws.fanstudio.tech/all",
            "wss://ws.fanstudio.hk/all",
        )

        private val defaultClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(30, TimeUnit.SECONDS)
            .build()
    }
}
