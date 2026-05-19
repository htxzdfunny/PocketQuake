package top.qmqaq.pquake.data.source

import kotlinx.coroutines.flow.Flow

interface EarthquakeSource {
    val name: String
    val messages: Flow<SourceMessage>

    fun close() = Unit
}