package top.qmqaq.pquake.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import top.qmqaq.pquake.core.service.ServiceState
import top.qmqaq.pquake.core.time.NtpDefaults
import top.qmqaq.pquake.core.time.NtpTimeStatus
import top.qmqaq.pquake.data.SettingsStore
import top.qmqaq.pquake.data.history.FanWebSocketHistorySource
import top.qmqaq.pquake.data.history.FssnReceiveType
import top.qmqaq.pquake.data.history.HistoricalQuakeEvent
import top.qmqaq.pquake.data.history.HistoryRepository
import top.qmqaq.pquake.data.history.HistorySources
import top.qmqaq.pquake.data.history.HistorySourceStatus
import top.qmqaq.pquake.data.history.WolfxHttpHistorySource
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.station.FanCencIntensityStationSource
import top.qmqaq.pquake.data.station.StationFrame
import top.qmqaq.pquake.data.station.StationReplayQuery
import top.qmqaq.pquake.data.station.StationRepository
import top.qmqaq.pquake.data.source.SourceStatus

data class SettingsUiState(
    val mockMode: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val userLatitude: Double = Double.NaN,
    val userLongitude: Double = Double.NaN,
    val debugMode: Boolean = false,
    val ntpEnabled: Boolean = true,
    val ntpServer: String = NtpDefaults.DEFAULT_SERVER,
)

data class AutoLocationUiState(
    val locating: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

data class HistoryUiState(
    val events: List<HistoricalQuakeEvent> = emptyList(),
    val statuses: List<HistorySourceStatus> = emptyList(),
    val refreshing: Boolean = false,
    val minMagnitude: Double = 3.0,
    val sourceOptions: Set<String> = HistorySources.defaultEnabled,
    val enabledSources: Set<String> = HistorySources.defaultEnabled,
    val fssnReceiveType: FssnReceiveType = FssnReceiveType.AUTOMATIC_AND_OFFICIAL,
    val placeWhitelist: String = "",
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val historyRepository = HistoryRepository(
        sources = listOf(
            FanWebSocketHistorySource.cenc(),
            FanWebSocketHistorySource.fssn(),
            FanWebSocketHistorySource.cwa(),
            WolfxHttpHistorySource(),
        ),
    )
    /** 事件观测点数据入口：目前仅 CENC 烈度速报（震后事件详情观测点）。 */
    private val stationRepository = StationRepository(
        sources = listOf(FanCencIntensityStationSource()),
    )

    val isServiceRunning: StateFlow<Boolean> = ServiceState.isRunning
    val sourceStatus: StateFlow<SourceStatus?> = ServiceState.sourceStatus
    val sourceStates: StateFlow<Map<String, SourceStatus>> = ServiceState.sourceStates
    val latestEvent: StateFlow<QuakeEvent?> = ServiceState.latestEvent
    val ntpTimeStatus: StateFlow<NtpTimeStatus> = ServiceState.ntpTimeStatus

    private val _eventHistory = MutableStateFlow<List<QuakeEvent>>(emptyList())
    val eventHistory: StateFlow<List<QuakeEvent>> = _eventHistory.asStateFlow()

    private val _selectedEvent = MutableStateFlow<QuakeEvent?>(null)
    val selectedEvent: StateFlow<QuakeEvent?> = _selectedEvent.asStateFlow()

    private val _settingsState = MutableStateFlow(SettingsUiState())
    val settingsState: StateFlow<SettingsUiState> = _settingsState.asStateFlow()

    private val _autoLocationState = MutableStateFlow(AutoLocationUiState())
    val autoLocationState: StateFlow<AutoLocationUiState> = _autoLocationState.asStateFlow()

    private val _historyState = MutableStateFlow(HistoryUiState())
    val historyState: StateFlow<HistoryUiState> = _historyState.asStateFlow()

    /** 当前选中事件的烈度速报测站观测点（事件详情观测点）。 */
    private val _selectedEventStations = MutableStateFlow<StationFrame?>(null)
    val selectedEventStations: StateFlow<StationFrame?> = _selectedEventStations.asStateFlow()

    init {
        viewModelScope.launch {
            ServiceState.latestEvent.collect { event ->
                if (event != null) {
                    val current = _eventHistory.value.toMutableList()
                    val existingIndex = current.indexOfFirst { it.canonicalId == event.canonicalId }
                    if (existingIndex >= 0) {
                        current[existingIndex] = event
                    } else {
                        current.add(0, event)
                        if (current.size > MAX_HISTORY_SIZE) {
                            current.removeAt(current.lastIndex)
                        }
                    }
                    _eventHistory.value = current
                }
            }
        }
        viewModelScope.launch {
            settingsStore.mockMode.collect { value ->
                _settingsState.value = _settingsState.value.copy(mockMode = value)
            }
        }
        viewModelScope.launch {
            settingsStore.notificationsEnabled.collect { value ->
                _settingsState.value = _settingsState.value.copy(notificationsEnabled = value)
            }
        }
        viewModelScope.launch {
            settingsStore.vibrationEnabled.collect { value ->
                _settingsState.value = _settingsState.value.copy(vibrationEnabled = value)
            }
        }
        viewModelScope.launch {
            settingsStore.soundEnabled.collect { value ->
                _settingsState.value = _settingsState.value.copy(soundEnabled = value)
            }
        }
        viewModelScope.launch {
            settingsStore.userLatitude.collect { value ->
                _settingsState.value = _settingsState.value.copy(userLatitude = value)
            }
        }
        viewModelScope.launch {
            settingsStore.userLongitude.collect { value ->
                _settingsState.value = _settingsState.value.copy(userLongitude = value)
            }
        }
        viewModelScope.launch {
            settingsStore.debugMode.collect { value ->
                _settingsState.value = _settingsState.value.copy(debugMode = value)
            }
        }
        viewModelScope.launch {
            settingsStore.ntpEnabled.collect { value ->
                _settingsState.value = _settingsState.value.copy(ntpEnabled = value)
            }
        }
        viewModelScope.launch {
            settingsStore.ntpServer.collect { value ->
                _settingsState.value = _settingsState.value.copy(ntpServer = value)
            }
        }
        refreshHistory()
    }

    fun selectEvent(event: QuakeEvent) {
        _selectedEvent.value = event
        loadEventStationObservations(event)
    }

    fun clearSelectedEvent() {
        _selectedEvent.value = null
        _selectedEventStations.value = null
    }

    private fun loadEventStationObservations(event: QuakeEvent) {
        _selectedEventStations.value = null
        viewModelScope.launch {
            val frame = stationRepository.fetchEventObservations(
                StationReplayQuery(
                    targetTimeMillis = event.occurredAtMillis,
                    nearLatitude = event.epicenter.latitude,
                    nearLongitude = event.epicenter.longitude,
                ),
            )
            // 仅当详情页仍显示同一事件时更新
            if (_selectedEvent.value?.id == event.id) {
                _selectedEventStations.value = frame
            }
        }
    }

    fun updateMockMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setMockMode(enabled) }
    }

    fun updateNotifications(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setNotificationsEnabled(enabled) }
    }

    fun updateVibration(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setVibrationEnabled(enabled) }
    }

    fun updateSound(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSoundEnabled(enabled) }
    }

    fun updateUserLocation(latitude: Double, longitude: Double) {
        viewModelScope.launch { settingsStore.setUserLocation(latitude, longitude) }
    }

    fun markAutoLocationStarted() {
        _autoLocationState.value = AutoLocationUiState(
            locating = true,
            message = "正在获取当前位置",
            error = null,
        )
    }

    fun markAutoLocationSuccess(latitude: Double, longitude: Double, accuracyMeters: Float, address: String?) {
        _autoLocationState.value = AutoLocationUiState(
            locating = false,
            message = buildString {
                append("定位成功")
                if (accuracyMeters > 0f) append("，精度约 ${accuracyMeters.toInt()} 米")
                if (!address.isNullOrBlank()) append("，$address")
            },
            error = null,
        )
        updateUserLocation(latitude, longitude)
    }

    fun markAutoLocationFailure(message: String) {
        _autoLocationState.value = AutoLocationUiState(
            locating = false,
            message = null,
            error = message,
        )
    }

    fun updateDebugMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDebugMode(enabled) }
    }

    fun updateNtpEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setNtpEnabled(enabled) }
    }

    fun updateNtpServer(server: String) {
        viewModelScope.launch { settingsStore.setNtpServer(server) }
    }

    fun updateHistoryMinMagnitude(value: Double) {
        _historyState.value = _historyState.value.copy(minMagnitude = value)
        refreshHistory()
    }

    fun toggleHistorySource(source: String, enabled: Boolean) {
        val current = _historyState.value.enabledSources
        val next = if (enabled) current + source else current - source
        _historyState.value = _historyState.value.copy(enabledSources = next)
        refreshHistory()
    }

    fun updateHistoryFssnReceiveType(type: FssnReceiveType) {
        _historyState.value = _historyState.value.copy(fssnReceiveType = type)
        refreshHistory()
    }

    fun updateHistoryPlaceWhitelist(whitelist: String) {
        _historyState.value = _historyState.value.copy(placeWhitelist = whitelist)
        refreshHistory()
    }

    fun refreshHistory() {
        viewModelScope.launch {
            val state = _historyState.value
            _historyState.value = state.copy(refreshing = true)
            val result = historyRepository.refresh(
                minMagnitude = state.minMagnitude,
                enabledSources = state.enabledSources,
                fssnReceiveType = state.fssnReceiveType,
                placeWhitelist = state.placeWhitelist,
            )
            _historyState.value = _historyState.value.copy(
                events = result.events,
                statuses = result.statuses,
                refreshing = false,
            )
        }
    }

    companion object {
        private const val MAX_HISTORY_SIZE = 50
    }
}
