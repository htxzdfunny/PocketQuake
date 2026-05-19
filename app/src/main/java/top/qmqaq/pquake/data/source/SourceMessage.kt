package top.qmqaq.pquake.data.source

import top.qmqaq.pquake.data.model.QuakeEvent

sealed interface SourceMessage {
    data class Status(val status: SourceStatus) : SourceMessage
    data class Event(val event: QuakeEvent) : SourceMessage
    data class ParseFailure(val sourceName: String, val rawMessage: String, val reason: String) : SourceMessage
}