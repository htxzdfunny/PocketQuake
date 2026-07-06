package top.qmqaq.pquake.core.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.qmqaq.pquake.core.AppLog
import top.qmqaq.pquake.core.notification.AlertNotificationSettings
import top.qmqaq.pquake.core.notification.QuakeNotifier
import top.qmqaq.pquake.core.time.NtpTimeSource
import top.qmqaq.pquake.core.time.SntpClient
import top.qmqaq.pquake.data.SettingsStore
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.source.EarthquakeEventMerger
import top.qmqaq.pquake.data.source.FanCeaParser
import top.qmqaq.pquake.data.source.FanCencParser
import top.qmqaq.pquake.data.source.FanRegionalParser
import top.qmqaq.pquake.data.source.MockEarthquakeSource
import top.qmqaq.pquake.data.source.MultiSourceManager
import top.qmqaq.pquake.data.source.SourceConfig
import top.qmqaq.pquake.data.source.SourceMessage
import top.qmqaq.pquake.data.source.SourceStatus
import top.qmqaq.pquake.data.source.WolfxEewParser
import top.qmqaq.pquake.domain.RealtimeEventDisplayPolicy
import top.qmqaq.pquake.domain.WarningDecisionEngine

class PocketQuakeService : Service() {
    private val tag = "Svc"

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        AppLog.e(tag, "协程崩溃: ${throwable.message}", throwable)
        ServiceState.updateStatus(
            SourceStatus.Error("service", throwable.message ?: "Service error")
        )
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private lateinit var notifier: QuakeNotifier
    private lateinit var settingsStore: SettingsStore
    private val warningDecisionEngine = WarningDecisionEngine()
    private val realtimeEventDisplayPolicy = RealtimeEventDisplayPolicy()
    private val ntpTimeSource = NtpTimeSource()
    private val ntpClient = SntpClient()
    private var multiSourceManager: MultiSourceManager? = null
    private var isCollecting = false
    private var isObservingTimeSettings = false

    override fun onCreate() {
        super.onCreate()
        AppLog.i(tag, "服务 onCreate")
        notifier = QuakeNotifier(this)
        settingsStore = SettingsStore(this)
        ServiceState.updateRunning(true)
        startForegroundServiceNotification("正在准备数据源")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AppLog.i(tag, "服务 onStartCommand flags=$flags startId=$startId")
        if (!isCollecting) {
            isCollecting = true
            observeTimeSettings()
            scope.launch { startListening() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        AppLog.i(tag, "服务 onDestroy")
        multiSourceManager?.close()
        ServiceState.reset()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun startListening() {
        val useMock = settingsStore.mockMode.first()
        AppLog.i(tag, "启动监听 mockMode=$useMock")
        configureTimeSource(
            ntpEnabled = settingsStore.ntpEnabled.first(),
            ntpServer = settingsStore.ntpServer.first(),
        )

        if (useMock) {
            listenToMockSource()
        } else {
            listenToRealSources()
        }
    }

    private suspend fun listenToMockSource() {
        AppLog.i(tag, "使用 Mock 数据源")
        val source = MockEarthquakeSource()
        source.messages.collect { message ->
            handleMessage(message)
        }
    }

    private fun listenToRealSources() {
        AppLog.i(tag, "初始化真实数据源...")
        val configs = listOf(
            SourceConfig(
                name = "Wolfx-SC",
                url = "wss://ws-api.wolfx.jp/sc_eew",
                parser = WolfxEewParser(),
            ),
            SourceConfig(
                name = "Wolfx-CENC",
                url = "wss://ws-api.wolfx.jp/cenc_eew",
                parser = WolfxEewParser(),
            ),
            SourceConfig(
                name = "FAN-CENC",
                url = "wss://ws.fanstudio.tech/cenc",
                parser = FanCencParser(),
            ),
            SourceConfig(
                name = "FAN-CEA",
                url = "wss://ws.fanstudio.tech/cea",
                parser = FanCeaParser(),
            ),
            SourceConfig(
                name = "FAN-CEA-PR",
                url = "wss://ws.fanstudio.tech/cea-pr",
                parser = FanCeaParser(),
            ),
            SourceConfig(
                name = "FAN-Ningxia",
                url = "wss://ws.fanstudio.tech/ningxia",
                parser = FanRegionalParser(),
            ),
            SourceConfig(
                name = "FAN-Guangxi",
                url = "wss://ws.fanstudio.tech/guangxi",
                parser = FanRegionalParser(),
            ),
            SourceConfig(
                name = "FAN-Shanxi",
                url = "wss://ws.fanstudio.tech/shanxi",
                parser = FanRegionalParser(),
            ),
            SourceConfig(
                name = "FAN-Beijing",
                url = "wss://ws.fanstudio.tech/beijing",
                parser = FanRegionalParser(),
            ),
            SourceConfig(
                name = "FAN-Yunnan",
                url = "wss://ws.fanstudio.tech/yunnan",
                parser = FanRegionalParser(),
            ),
        )

        AppLog.i(tag, "创建 ${configs.size} 个数据源连接: ${configs.map { "${it.name} -> ${it.url}" }}")
        val sources = MultiSourceManager.createSources(configs)
        multiSourceManager = MultiSourceManager(
            sources = sources,
            merger = EarthquakeEventMerger(nowMillis = ntpTimeSource::nowMillis),
            nowMillis = ntpTimeSource::nowMillis,
        )

        startForegroundServiceNotification("已连接 ${configs.size} 个数据源")

        multiSourceManager?.startCollecting(
            onStatus = { status ->
                AppLog.d(tag, "状态回调: ${status.sourceName} -> ${status::class.simpleName}")
                ServiceState.updateStatus(status)
                val states = multiSourceManager?.sourceStates?.value ?: emptyMap()
                ServiceState.updateSourceStates(states)
                updateStatusNotification(states)
            },
            onEvent = { event ->
                AppLog.i(tag, "预警事件: ${event.canonicalId} ${event.magnitude.label} ${event.epicenter.placeName}")
                updateRealtimeDisplayEvent(event)
                notifyAlertIfFresh(event)
            },
            onFailure = { failure ->
                AppLog.w(tag, "解析失败 [${failure.sourceName}]: ${failure.reason}")
            },
        )
    }

    private suspend fun handleMessage(message: SourceMessage) {
        when (message) {
            is SourceMessage.Status -> {
                ServiceState.updateStatus(message.status)
                startForegroundServiceNotification("数据源状态：${message.status}")
            }
            is SourceMessage.Event -> {
                val event = message.event.copy(receivedAtMillis = ntpTimeSource.nowMillis())
                updateRealtimeDisplayEvent(event)
                notifyAlertIfFresh(event)
            }
            is SourceMessage.ParseFailure -> Unit
        }
    }

    private fun updateRealtimeDisplayEvent(event: QuakeEvent) {
        val now = ntpTimeSource.nowMillis()
        val selected = realtimeEventDisplayPolicy.selectLatest(
            current = ServiceState.latestEvent.value,
            incoming = event,
            nowMillis = now,
        )
        if (selected == event) {
            ServiceState.updateLatestEvent(event)
        } else {
            AppLog.i(tag, "事件仅后台记录不更新首页最近事件: ${event.canonicalId}")
        }
    }

    private fun notifyAlertIfFresh(event: QuakeEvent) {
        val decision = warningDecisionEngine.evaluate(event, ntpTimeSource.nowMillis())
        if (decision.shouldNotify) {
            scope.launch {
                val alertSettings = AlertNotificationSettings(
                    notificationsEnabled = settingsStore.notificationsEnabled.first(),
                    vibrationEnabled = settingsStore.vibrationEnabled.first(),
                    soundEnabled = settingsStore.soundEnabled.first(),
                )
                notifier.notifyAlert(event, alertSettings)
            }
        } else {
            AppLog.i(tag, "事件仅展示不通知: ${event.canonicalId} ${decision.reason}")
        }
    }

    private fun observeTimeSettings() {
        if (isObservingTimeSettings) return
        isObservingTimeSettings = true
        scope.launch {
            combine(settingsStore.ntpEnabled, settingsStore.ntpServer) { enabled, server ->
                enabled to server
            }
                .drop(1)
                .collect { (enabled, server) ->
                    configureTimeSource(enabled, server)
                }
        }
    }

    private suspend fun configureTimeSource(ntpEnabled: Boolean, ntpServer: String) {
        if (!ntpEnabled) {
            ntpTimeSource.disable(ntpServer)
            ServiceState.updateNtpTimeStatus(ntpTimeSource.status)
            AppLog.i(tag, "NTP 已关闭，使用系统时间")
            return
        }

        ntpTimeSource.markSyncing(ntpServer)
        ServiceState.updateNtpTimeStatus(ntpTimeSource.status)
        runCatching {
            ntpClient.sync(ntpServer)
        }.onSuccess { result ->
            ntpTimeSource.applySyncSuccess(result)
            ServiceState.updateNtpTimeStatus(ntpTimeSource.status)
            AppLog.i(tag, "NTP 同步成功 server=${result.server} offset=${result.offsetMillis}ms rtt=${result.roundTripMillis}ms")
        }.onFailure { throwable ->
            ntpTimeSource.applySyncFailure(
                server = ntpServer,
                message = throwable.message ?: "NTP sync failed",
            )
            ServiceState.updateNtpTimeStatus(ntpTimeSource.status)
            AppLog.w(tag, "NTP 同步失败，回退系统时间: ${throwable.message}", throwable)
        }
    }

    private fun updateStatusNotification(states: Map<String, SourceStatus>) {
        val connectedCount = states.values.count { it is SourceStatus.Connected }
        val totalCount = states.size
        val statusText = if (totalCount > 0) {
            "已连接 $connectedCount/$totalCount 个数据源"
        } else {
            "正在连接数据源"
        }
        AppLog.d(tag, "通知栏更新: $statusText")
        startForegroundServiceNotification(statusText)
    }

    private fun startForegroundServiceNotification(statusText: String) {
        val notification = notifier.buildServiceNotification(statusText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(SERVICE_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val SERVICE_NOTIFICATION_ID = 1001
    }
}
