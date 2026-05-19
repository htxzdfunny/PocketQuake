package top.qmqaq.pquake.data.source

sealed interface SourceStatus {
    val sourceName: String

    data class Connecting(override val sourceName: String) : SourceStatus
    data class Connected(override val sourceName: String) : SourceStatus
    data class Disconnected(override val sourceName: String) : SourceStatus
    data class Reconnecting(override val sourceName: String, val attempt: Int) : SourceStatus
    data class Error(override val sourceName: String, val message: String) : SourceStatus
}