package top.qmqaq.pquake.data.source

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude

class MockEarthquakeSource : EarthquakeSource {
    override val name: String = "mock"

    override val messages: Flow<SourceMessage> = flow {
        emit(SourceMessage.Status(SourceStatus.Connected(name)))
        emit(
            SourceMessage.Event(
                QuakeEvent(
                    id = "mock-${System.currentTimeMillis()}",
                    source = name,
                    epicenter = Epicenter(
                        latitude = 30.67,
                        longitude = 104.06,
                        placeName = "四川成都附近",
                    ),
                    magnitude = QuakeMagnitude(5.2),
                    depthKm = 12.0,
                    occurredAtMillis = System.currentTimeMillis(),
                )
            )
        )
    }
}