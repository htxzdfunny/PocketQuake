package top.qmqaq.pquake

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude
import top.qmqaq.pquake.domain.WarningDecisionEngine

class WarningDecisionEngineTest {

    private val engine = WarningDecisionEngine()
    private val nowMillis = 1_800_000_000_000L

    @Test
    fun freshEventAllowsAlertNotification() {
        val event = makeEvent(occurredAtMillis = nowMillis - 60_000L)

        val decision = engine.evaluate(event, nowMillis)

        assertTrue(decision.shouldNotify)
    }

    @Test
    fun staleEventDoesNotAllowAlertNotification() {
        val event = makeEvent(occurredAtMillis = nowMillis - 86_400_000L)

        val decision = engine.evaluate(event, nowMillis)

        assertFalse(decision.shouldNotify)
    }

    @Test
    fun farFutureEventDoesNotAllowAlertNotification() {
        val event = makeEvent(occurredAtMillis = nowMillis + 120_000L)

        val decision = engine.evaluate(event, nowMillis)

        assertFalse(decision.shouldNotify)
    }

    private fun makeEvent(
        occurredAtMillis: Long,
    ): QuakeEvent = QuakeEvent(
        id = "test-event",
        source = "test",
        epicenter = Epicenter(
            latitude = 30.67,
            longitude = 104.06,
            placeName = "四川成都附近",
        ),
        magnitude = QuakeMagnitude(5.2),
        depthKm = 12.0,
        occurredAtMillis = occurredAtMillis,
    )
}
