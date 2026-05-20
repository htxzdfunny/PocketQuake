package top.qmqaq.pquake.core.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.source.SourceStatus
import top.qmqaq.pquake.core.time.NtpTimeStatus

object ServiceState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _sourceStatus = MutableStateFlow<SourceStatus?>(null)
    val sourceStatus: StateFlow<SourceStatus?> = _sourceStatus.asStateFlow()

    private val _sourceStates = MutableStateFlow<Map<String, SourceStatus>>(emptyMap())
    val sourceStates: StateFlow<Map<String, SourceStatus>> = _sourceStates.asStateFlow()

    private val _latestEvent = MutableStateFlow<QuakeEvent?>(null)
    val latestEvent: StateFlow<QuakeEvent?> = _latestEvent.asStateFlow()

    private val _ntpTimeStatus = MutableStateFlow(NtpTimeStatus())
    val ntpTimeStatus: StateFlow<NtpTimeStatus> = _ntpTimeStatus.asStateFlow()

    fun updateRunning(running: Boolean) {
        _isRunning.value = running
    }

    fun updateStatus(status: SourceStatus) {
        _sourceStatus.value = status
        val states = _sourceStates.value.toMutableMap()
        states[status.sourceName] = status
        _sourceStates.value = states
    }

    fun updateSourceStates(states: Map<String, SourceStatus>) {
        _sourceStates.value = states
    }

    fun updateLatestEvent(event: QuakeEvent) {
        _latestEvent.value = event
    }

    fun updateLatestEventByCanonicalId(event: QuakeEvent) {
        val current = _latestEvent.value
        if (current != null && current.canonicalId == event.canonicalId) {
            _latestEvent.value = event
        } else {
            _latestEvent.value = event
        }
    }

    fun updateNtpTimeStatus(status: NtpTimeStatus) {
        _ntpTimeStatus.value = status
    }

    fun reset() {
        _isRunning.value = false
        _sourceStatus.value = null
        _sourceStates.value = emptyMap()
        _latestEvent.value = null
        _ntpTimeStatus.value = NtpTimeStatus()
    }
}
