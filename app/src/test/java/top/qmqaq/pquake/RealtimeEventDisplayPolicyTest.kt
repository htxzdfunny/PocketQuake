package top.qmqaq.pquake.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeEventKind
import top.qmqaq.pquake.data.model.QuakeMagnitude

class RealtimeEventDisplayPolicyTest {

    @Test
    fun expiredStartupSnapshotIsNotDisplayable() {
        val now = 1_800_000_000_000L
        val event = event(occurredAtMillis = now - 86_400_000L)

        assertFalse(RealtimeEventDisplayPolicy().isDisplayable(event, now))
    }

    @Test
    fun historyEventIsNotDisplayableAsRealtimeLatestEvent() {
        val now = 1_800_000_000_000L
        val event = event(kind = QuakeEventKind.HISTORY, occurredAtMillis = now - 60_000L)

        assertFalse(RealtimeEventDisplayPolicy().isDisplayable(event, now))
    }

    @Test
    fun newestDisplayableEventWinsEvenIfOlderEventArrivesLater() {
        val now = 1_800_000_000_000L
        val current = event(id = "newer", occurredAtMillis = now - 60_000L)
        val incomingOlder = event(id = "older", occurredAtMillis = now - 120_000L)

        val selected = RealtimeEventDisplayPolicy().selectLatest(
            current = current,
            incoming = incomingOlder,
            nowMillis = now,
        )

        assertSame(current, selected)
    }

    @Test
    fun newerDisplayableEventReplacesCurrentLatestEvent() {
        val now = 1_800_000_000_000L
        val current = event(id = "older", occurredAtMillis = now - 120_000L)
        val incomingNewer = event(id = "newer", occurredAtMillis = now - 30_000L)

        val selected = RealtimeEventDisplayPolicy().selectLatest(
            current = current,
            incoming = incomingNewer,
            nowMillis = now,
        )

        assertEquals("newer", selected?.id)
    }

    @Test
    fun nonDisplayableIncomingEventDoesNotClearCurrentLatestEvent() {
        val now = 1_800_000_000_000L
        val incomingExpired = event(id = "expired", occurredAtMillis = now - 86_400_000L)

        assertNull(
            RealtimeEventDisplayPolicy().selectLatest(
                current = null,
                incoming = incomingExpired,
                nowMillis = now,
            )
        )
    }

    private fun event(
        id: String = "event",
        kind: QuakeEventKind = QuakeEventKind.EEW,
        occurredAtMillis: Long,
    ) = QuakeEvent(
        id = id,
        source = "test",
        kind = kind,
        epicenter = Epicenter(30.0, 103.0, "测试震中"),
        magnitude = QuakeMagnitude(4.5),
        depthKm = 10.0,
        occurredAtMillis = occurredAtMillis,
        receivedAtMillis = occurredAtMillis + 1_000L,
    )
}
