package top.qmqaq.pquake.data.source

import top.qmqaq.pquake.data.model.QuakeEvent

fun interface QuakeParser {
    fun parse(rawMessage: String, sourceName: String): ParseResult
}

sealed interface ParseResult {
    data class Success(val event: QuakeEvent) : ParseResult
    data class Failure(val reason: String) : ParseResult
    data object Skip : ParseResult
}
