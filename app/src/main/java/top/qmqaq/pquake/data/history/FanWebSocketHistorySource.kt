package top.qmqaq.pquake.data.history

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import top.qmqaq.pquake.data.history.parser.FanHistoryEndpoint
import top.qmqaq.pquake.data.history.parser.FanHistoryParser
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

class FanWebSocketHistorySource(
    private val endpoint: FanHistoryEndpoint,
    private val urls: List<String> = FanHistoryEndpoint.websocketUrls,
    private val client: OkHttpClient = defaultClient,
    private val parser: FanHistoryParser = FanHistoryParser(),
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : EarthquakeHistorySource {
    override val name: String = endpoint.sourceName

    override suspend fun refresh(): HistorySourceResult {
        var lastFailure: String? = null
        for (url in urls) {
            when (val result = refreshFrom(url)) {
                is HistorySourceResult.Success -> return result
                is HistorySourceResult.Failure -> lastFailure = result.reason
            }
        }
        return HistorySourceResult.Failure(name, lastFailure ?: "FAN history refresh failed")
    }

    private suspend fun refreshFrom(url: String): HistorySourceResult = runCatching {
        withTimeout(20_000L) {
            suspendCancellableCoroutine { continuation ->
                val resumed = AtomicBoolean(false)
                var socket: WebSocket? = null
                fun finish(result: HistorySourceResult) {
                    if (resumed.compareAndSet(false, true)) {
                        socket?.close(1000, "history response received")
                        continuation.resume(result)
                    }
                }

                val request = Request.Builder().url(url).build()
                socket = client.newWebSocket(
                    request,
                    object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            webSocket.send(endpoint.command)
                        }

                        override fun onMessage(webSocket: WebSocket, text: String) {
                            if (parser.responseType(text) != endpoint.responseType) return
                            val events = runCatching { parser.parse(text, endpoint) }
                                .getOrElse {
                                    finish(HistorySourceResult.Failure(name, it.message ?: "FAN history parse failed"))
                                    return
                                }
                            finish(HistorySourceResult.Success(name, events, nowMillis()))
                        }

                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                            finish(HistorySourceResult.Failure(name, t.message ?: "FAN WebSocket failure"))
                        }

                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                            if (!resumed.get()) {
                                finish(HistorySourceResult.Failure(name, reason.ifBlank { "FAN WebSocket closed" }))
                            }
                        }
                    }
                )
                continuation.invokeOnCancellation { socket?.cancel() }
            }
        }
    }.getOrElse { error ->
        HistorySourceResult.Failure(name, error.message ?: "FAN history refresh failed")
    }

    companion object {
        private val defaultClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(30, TimeUnit.SECONDS)
            .build()

        fun cenc(): FanWebSocketHistorySource = FanWebSocketHistorySource(FanHistoryEndpoint.CENC)
        fun fssn(): FanWebSocketHistorySource = FanWebSocketHistorySource(FanHistoryEndpoint.FSSN)
        fun cwa(): FanWebSocketHistorySource = FanWebSocketHistorySource(FanHistoryEndpoint.CWA)
    }
}
