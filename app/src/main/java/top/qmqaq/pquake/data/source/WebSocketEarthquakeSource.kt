package top.qmqaq.pquake.data.source

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import top.qmqaq.pquake.core.AppLog
import java.util.concurrent.atomic.AtomicLong

class WebSocketEarthquakeSource(
    override val name: String,
    private val url: String,
    private val client: OkHttpClient,
    private val parser: QuakeParser = SourceMessageParser(),
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val idleTimeoutMillis: Long = 90_000L,
    private val idleCheckIntervalMillis: Long = 30_000L,
) : EarthquakeSource {
    private val tag = "WS-$name"
    @Volatile
    private var currentWebSocket: WebSocket? = null

    override val messages: Flow<SourceMessage> = callbackFlow {
        AppLog.i(tag, "正在连接 $url")
        trySend(SourceMessage.Status(SourceStatus.Connecting(name)))
        val lastMessageAtMillis = AtomicLong(nowMillis())

        try {
            val request = Request.Builder().url(url).build()
            AppLog.d(tag, "请求: ${request.url}")

            val webSocket = client.newWebSocket(
                request,
                object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        AppLog.i(tag, "已连接 (HTTP ${response.code})")
                        lastMessageAtMillis.set(nowMillis())
                        trySend(SourceMessage.Status(SourceStatus.Connected(name)))
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        lastMessageAtMillis.set(nowMillis())
                        AppLog.d(tag, "收到 ${text.take(200)}")
                        when (val result = parser.parse(text, name)) {
                            is ParseResult.Success -> {
                                AppLog.d(tag, "解析成功 id=${result.event.id} M=${result.event.magnitude.label}")
                                trySend(SourceMessage.Event(result.event))
                            }
                            is ParseResult.Failure -> {
                                AppLog.w(tag, "解析失败: ${result.reason}")
                                trySend(
                                    SourceMessage.ParseFailure(
                                        sourceName = name,
                                        rawMessage = text,
                                        reason = result.reason,
                                    )
                                )
                            }
                            is ParseResult.Skip -> {
                                AppLog.d(tag, "跳过心跳/控制包")
                            }
                        }
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        AppLog.e(tag, "连接失败 (HTTP ${response?.code}): ${t.message}", t)
                        trySend(
                            SourceMessage.Status(
                                SourceStatus.Error(
                                    sourceName = name,
                                    message = t.message ?: "WebSocket failure.",
                                )
                            )
                        )
                        close(t)
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        AppLog.i(tag, "已关闭 code=$code reason=$reason")
                        trySend(SourceMessage.Status(SourceStatus.Disconnected(name)))
                        close()
                    }
                }
            )
            currentWebSocket = webSocket
            val idleMonitor = launch {
                while (isActive) {
                    delay(idleCheckIntervalMillis)
                    val idleForMillis = nowMillis() - lastMessageAtMillis.get()
                    if (idleForMillis > idleTimeoutMillis) {
                        AppLog.w(tag, "应用层心跳超时 ${idleForMillis}ms，重建连接")
                        trySend(
                            SourceMessage.Status(
                                SourceStatus.Error(
                                    sourceName = name,
                                    message = "No message received for ${idleForMillis}ms.",
                                )
                            )
                        )
                        webSocket.cancel()
                        close(IllegalStateException("WebSocket idle timeout"))
                        break
                    }
                }
            }

            AppLog.d(tag, "WebSocket 实例已创建，等待握手...")
            awaitClose {
                AppLog.i(tag, "Flow 关闭，取消 WebSocket")
                idleMonitor.cancel()
                currentWebSocket = null
                webSocket.cancel()
            }
        } catch (e: Exception) {
            AppLog.e(tag, "创建 WebSocket 异常: ${e.message}", e)
            trySend(
                SourceMessage.Status(
                    SourceStatus.Error(
                        sourceName = name,
                        message = e.message ?: "Connection failed.",
                    )
                )
            )
            close(e)
        }
    }

    override fun close() {
        currentWebSocket?.cancel()
        currentWebSocket = null
    }
}
