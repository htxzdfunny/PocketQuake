package top.qmqaq.pquake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.source.EarthquakeSource
import top.qmqaq.pquake.data.source.RetryingEarthquakeSource
import top.qmqaq.pquake.data.source.SourceMessage
import top.qmqaq.pquake.data.source.SourceStatus

class RetryingEarthquakeSourceTest {
    @Test
    fun reconnectsAfterSourceFailureAndCollectsNextAttempt() = runBlocking {
        var attempts = 0
        val source = RetryingEarthquakeSource(
            name = "test-source",
            maxAttempts = 2,
            initialBackoffMillis = 0L,
            maxBackoffMillis = 0L,
            sourceFactory = {
                attempts += 1
                object : EarthquakeSource {
                    override val name: String = "test-source"
                    override val messages: Flow<SourceMessage> = flow {
                        if (attempts == 1) {
                            emit(SourceMessage.Status(SourceStatus.Connected(name)))
                            throw RuntimeException("boom")
                        } else {
                            emit(SourceMessage.Status(SourceStatus.Connected(name)))
                        }
                    }
                }
            },
        )

        val messages = source.messages.toList()

        assertEquals(2, attempts)
        assertTrue(messages.any {
            it is SourceMessage.Status &&
                it.status is SourceStatus.Reconnecting &&
                it.status.attempt == 1
        })
        assertTrue(messages.last() is SourceMessage.Status)
        assertTrue((messages.last() as SourceMessage.Status).status is SourceStatus.Connected)
    }
}
