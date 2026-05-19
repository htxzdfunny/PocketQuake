package top.qmqaq.pquake.data.model

data class SourceReport(
    val sourceName: String,
    val rawEventId: String,
    val receivedAtMillis: Long,
)
