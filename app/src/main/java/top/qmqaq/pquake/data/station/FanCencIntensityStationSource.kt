package top.qmqaq.pquake.data.station

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import top.qmqaq.pquake.data.station.parser.CencIntensityReportSummary
import top.qmqaq.pquake.data.station.parser.CencIntensityStationParser
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.abs

class FanCencIntensityStationSource(
    private val urls: List<String> = FAN_WS_URLS,
    private val client: OkHttpClient = defaultClient,
    private val parser: CencIntensityStationParser = CencIntensityStationParser(),
) : SeismicStationSource {
    override val name: String = CencIntensityStationParser.SOURCE_NAME

    /**
     * 回放查询：从烈度速报列表中选择与目标时间（及可选震中位置）最接近的报告。
     * CENC 烈度速报属于事件详情观测点，回放即按历史事件匹配对应报告。
     */
    override suspend fun fetchReplayFrame(query: StationReplayQuery): StationFrame? =
        fetchFrameForReport(selectReportId = { reports ->
            reports
                .filter { report ->
                    val occurred = report.occurredAtMillis ?: return@filter false
                    abs(occurred - query.targetTimeMillis) <= query.toleranceMillis
                }
                .minByOrNull { report ->
                    val timeScore = abs((report.occurredAtMillis ?: 0L) - query.targetTimeMillis)
                    val locationScore = if (query.hasLocation && report.latitude != null && report.longitude != null) {
                        // 粗略度距离权重：1 度按约 111km、每 km 折算 1s，用于同窗多报告排序
                        (abs(report.latitude - query.nearLatitude) + abs(report.longitude - query.nearLongitude)) *
                            111_000L.toDouble()
                    } else 0.0
                    timeScore + locationScore.toLong()
                }
                ?.id
        })

    private suspend fun fetchFrameForReport(
        selectReportId: (List<CencIntensityReportSummary>) -> String?,
    ): StationFrame? {
        var lastError: Throwable? = null
        for (url in urls) {
            runCatching { return fetchFrameFrom(url, selectReportId) }
                .onFailure { lastError = it }
        }
        throw lastError ?: IllegalStateException("CENC intensity station refresh failed")
    }

    private suspend fun fetchFrameFrom(
        url: String,
        selectReportId: (List<CencIntensityReportSummary>) -> String?,
    ): StationFrame? =
        withTimeout(20_000L) {
            suspendCancellableCoroutine { continuation ->
                val resumed = AtomicBoolean(false)
                var socket: WebSocket? = null
                fun finish(result: Result<StationFrame?>) {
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
                                    val reports = runCatching { parser.parseReportList(text) }
                                        .getOrElse {
                                            finish(Result.failure(it))
                                            return
                                        }
                                    val id = selectReportId(reports)
                                    if (id != null) {
                                        webSocket.send("""{"type":"cencirdetail","id":"$id"}""")
                                    } else {
                                        finish(Result.success(null))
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
