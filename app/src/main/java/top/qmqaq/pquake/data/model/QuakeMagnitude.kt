package top.qmqaq.pquake.data.model

import java.util.Locale

@JvmInline
value class QuakeMagnitude(val value: Double) {
    init {
        require(value >= 0.0) { "Magnitude must be non-negative." }
    }

    val label: String
        get() = "M${String.format(Locale.US, "%.1f", value)}"
}