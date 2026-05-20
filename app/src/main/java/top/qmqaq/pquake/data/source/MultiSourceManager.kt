package top.qmqaq.pquake.data.source

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import top.qmqaq.pquake.core.AppLog
import top.qmqaq.pquake.data.model.QuakeEvent
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

data class SourceConfig(
    val name: String,
    val url: String,
    val parser: QuakeParser,
)

class MultiSourceManager(
    private val sources: List<EarthquakeSource>,
    private val merger: EarthquakeEventMerger = EarthquakeEventMerger(),
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val tag = "MultiSrc"

    private val exceptionHandler = CoroutineExceptionHandler { _, e ->
        AppLog.e(tag, "协程未捕获异常: ${e.message}", e)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val _allMessages = MutableStateFlow<List<SourceMessage>>(emptyList())
    val allMessages: StateFlow<List<SourceMessage>> = _allMessages.asStateFlow()

    private val _sourceStates = MutableStateFlow<Map<String, SourceStatus>>(emptyMap())
    val sourceStates: StateFlow<Map<String, SourceStatus>> = _sourceStates.asStateFlow()

    val mergedFlow: Flow<SourceMessage> = merge(*sources.map { it.messages }.toTypedArray())

    fun startCollecting(
        onStatus: (SourceStatus) -> Unit = {},
        onEvent: (QuakeEvent) -> Unit = {},
        onFailure: (SourceMessage.ParseFailure) -> Unit = {},
    ) {
        AppLog.i(tag, "开始收集 ${sources.size} 个数据源: ${sources.map { it.name }}")
        scope.launch {
            mergedFlow.collect { message ->
                when (message) {
                    is SourceMessage.Status -> {
                        AppLog.d(tag, "状态 [${message.status.sourceName}]: ${message.status::class.simpleName}")
                        val states = _sourceStates.value.toMutableMap()
                        states[message.status.sourceName] = message.status
                        _sourceStates.value = states
                        onStatus(message.status)
                    }
                    is SourceMessage.Event -> {
                        val event = message.event.copy(receivedAtMillis = nowMillis())
                        when (val decision = merger.process(event)) {
                            is MergeDecision.New -> {
                                AppLog.i(tag, "新事件 ${decision.event.canonicalId} M=${decision.event.magnitude.label} ${decision.event.epicenter.placeName}")
                                onEvent(decision.event)
                            }
                            is MergeDecision.Updated -> {
                                AppLog.i(tag, "事件更新 ${decision.event.canonicalId} 来源数=${decision.event.sourceReports.size}")
                                onEvent(decision.event)
                            }
                            is MergeDecision.Duplicate -> {
                                AppLog.d(tag, "重复来源已吸收: ${message.event.id}")
                            }
                        }
                    }
                    is SourceMessage.ParseFailure -> {
                        AppLog.w(tag, "解析失败 [${message.sourceName}]: ${message.reason}")
                        onFailure(message)
                    }
                }
            }
        }
    }

    fun close() {
        AppLog.i(tag, "关闭所有 ${sources.size} 个数据源")
        sources.forEach { it.close() }
        scope.cancel()
    }

    companion object {
        fun createSources(configs: List<SourceConfig>): List<EarthquakeSource> {
            AppLog.i("MultiSrc", "创建 ${configs.size} 个数据源")

            val dispatcher = Dispatcher(ThreadPoolExecutor(
                0,
                Int.MAX_VALUE,
                60L, TimeUnit.SECONDS,
                SynchronousQueue(),
                ThreadFactory { runnable ->
                    Thread(runnable, "OkHttp ${configs.firstOrNull()?.name ?: "source"}").apply {
                        isDaemon = true
                        uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { thread, e ->
                            if (e is java.net.ProtocolException) {
                                AppLog.w("OkHttp", "协议异常已抑制: ${e.message}")
                                return@UncaughtExceptionHandler
                            }
                            Thread.getDefaultUncaughtExceptionHandler()?.uncaughtException(thread, e)
                        }
                    }
                }
            ))

            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(30, TimeUnit.SECONDS)
                .dispatcher(dispatcher)
                .build()

            return configs.map { config ->
                AppLog.d("MultiSrc", "  ${config.name} -> ${config.url}")
                RetryingEarthquakeSource(
                    name = config.name,
                    sourceFactory = {
                        WebSocketEarthquakeSource(
                            name = config.name,
                            url = config.url,
                            client = client,
                            parser = config.parser,
                        )
                    },
                )
            }
        }
    }
}
