package top.qmqaq.pquake.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
) {
    val isValid: Boolean get() = !latitude.isNaN() && !longitude.isNaN()
}

data class SeismicWaveResult(
    val distanceKm: Double,
    val pWaveArrivalSeconds: Double,
    val sWaveArrivalSeconds: Double,
    val estimatedIntensity: Double,
) {
    val pWaveArrivalFormatted: String get() = formatSeconds(pWaveArrivalSeconds)
    val sWaveArrivalFormatted: String get() = formatSeconds(sWaveArrivalSeconds)
    val intensityDescription: String get() = describeIntensity(estimatedIntensity)

    companion object {
        private fun formatSeconds(seconds: Double): String {
            if (seconds.isInfinite() || seconds.isNaN()) return "--"
            if (seconds < 0) return "已到达"
            if (seconds < 60) return "${seconds.toInt()} 秒"
            val minutes = (seconds / 60).toInt()
            val secs = (seconds % 60).toInt()
            return "${minutes}分${secs}秒"
        }

        fun describeIntensity(intensity: Double): String = when {
            intensity >= 7.0 -> "7度以上（强烈）"
            intensity >= 6.0 -> "6度（强）"
            intensity >= 5.0 -> "5度（中等）"
            intensity >= 4.0 -> "4度（轻微）"
            intensity >= 3.0 -> "3度（微弱）"
            intensity >= 2.0 -> "2度（轻微有感）"
            intensity >= 1.0 -> "1度（无感）"
            else -> "无明显影响"
        }
    }
}

object SeismicWaveCalculator {
    private const val EARTH_RADIUS_KM = 6371.0
    private const val P_WAVE_SPEED_KM_S = 6.0
    private const val S_WAVE_SPEED_KM_S = 3.5

    fun calculate(
        userLocation: UserLocation,
        epicenterLat: Double,
        epicenterLng: Double,
        depthKm: Double,
        magnitude: Double,
    ): SeismicWaveResult? {
        if (!userLocation.isValid) return null

        val distanceKm = haversineDistance(
            lat1 = userLocation.latitude,
            lng1 = userLocation.longitude,
            lat2 = epicenterLat,
            lng2 = epicenterLng,
        )

        val hypocentralDistance = sqrt(distanceKm.pow(2) + depthKm.pow(2))

        val pWaveSeconds = hypocentralDistance / P_WAVE_SPEED_KM_S
        val sWaveSeconds = hypocentralDistance / S_WAVE_SPEED_KM_S

        val estimatedIntensity = estimateIntensity(magnitude, hypocentralDistance)

        return SeismicWaveResult(
            distanceKm = distanceKm,
            pWaveArrivalSeconds = pWaveSeconds,
            sWaveArrivalSeconds = sWaveSeconds,
            estimatedIntensity = estimatedIntensity,
        )
    }

    private fun haversineDistance(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double,
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    private fun estimateIntensity(magnitude: Double, hypocentralDistanceKm: Double): Double {
        if (hypocentralDistanceKm <= 0.0) return magnitude.coerceAtMost(12.0)

        val intensity = magnitude - 1.5 * ln(hypocentralDistanceKm + 10.0) + 3.0

        return intensity.coerceIn(0.0, 12.0)
    }
}
