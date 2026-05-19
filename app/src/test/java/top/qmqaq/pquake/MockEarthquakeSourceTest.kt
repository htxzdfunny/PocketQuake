package top.qmqaq.pquake.data.source

import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import top.qmqaq.pquake.data.model.WarningLevel

class MockEarthquakeSourceTest {
    @Test
    fun connectEmitsConnectedStatusThenMockEvent() = runBlocking {
        val source = MockEarthquakeSource()

        val connected = source.messages.filterIsInstance<SourceMessage.Status>().first()
        val event = source.messages.filterIsInstance<SourceMessage.Event>().first()

        assertEquals(SourceStatus.Connected(source.name), connected.status)
        assertEquals("mock", event.event.source)
        assertEquals(WarningLevel.WARNING, event.event.warningLevel)
    }
}