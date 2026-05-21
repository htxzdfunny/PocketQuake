package top.qmqaq.pquake.core.location

import top.qmqaq.pquake.domain.UserLocation

sealed interface AutoLocationResult {
    data class Success(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float,
        val provider: String,
        val address: String?,
    ) : AutoLocationResult

    data class Failure(
        val code: Int,
        val message: String,
    ) : AutoLocationResult
}

fun AutoLocationResult.toUserLocationOrNull(): UserLocation? {
    return when (this) {
        is AutoLocationResult.Success -> UserLocation(latitude, longitude)
            .takeIf { it.isValid && latitude in -90.0..90.0 && longitude in -180.0..180.0 }
        is AutoLocationResult.Failure -> null
    }
}
