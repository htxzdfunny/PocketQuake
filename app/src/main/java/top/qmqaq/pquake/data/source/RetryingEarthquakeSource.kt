package top.qmqaq.pquake.data.source

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min
import kotlin.random.Random

class RetryingEarthquakeSource(
    override val name: String,
    private val maxAttempts: Int = Int.MAX_VALUE,
    private val initialBackoffMillis: Long = 1_000L,
    private val maxBackoffMillis: Long = 60_000L,
    private val jitterRatio: Double = 0.2,
    private val randomDouble: () -> Double = { Random.nextDouble() },
    private val sourceFactory: () -> EarthquakeSource,
) : EarthquakeSource {
    private val closed = AtomicBoolean(false)
    @Volatile
    private var currentSource: EarthquakeSource? = null

    override val messages: Flow<SourceMessage> = flow {
        var attemptsStarted = 0
        while (!closed.get() && attemptsStarted < maxAttempts) {
            attemptsStarted += 1
            val source = sourceFactory()
            currentSource = source

            try {
                source.messages.collect { emit(it) }
            } catch (throwable: Throwable) {
                if (throwable is CancellationException && !closed.get()) {
                    throw throwable
                }
                // The wrapped source reports its own Error status before closing.
            } finally {
                source.close()
                currentSource = null
            }

            if (closed.get() || attemptsStarted >= maxAttempts) {
                break
            }

            emit(SourceMessage.Status(SourceStatus.Reconnecting(name, attemptsStarted)))
            delay(backoffForAttempt(attemptsStarted))
        }
    }

    override fun close() {
        closed.set(true)
        currentSource?.close()
    }

    private fun backoffForAttempt(attempt: Int): Long {
        var delayMillis = initialBackoffMillis
        repeat((attempt - 1).coerceAtLeast(0)) {
            delayMillis = min(delayMillis * 2, maxBackoffMillis)
        }
        if (delayMillis <= 0L || jitterRatio <= 0.0) {
            return delayMillis
        }
        val jitterRange = delayMillis * jitterRatio
        val jitter = ((randomDouble() * 2.0) - 1.0) * jitterRange
        return (delayMillis + jitter).toLong().coerceAtLeast(0L)
    }
}
