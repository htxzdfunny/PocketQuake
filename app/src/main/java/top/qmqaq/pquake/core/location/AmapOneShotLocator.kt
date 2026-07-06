package top.qmqaq.pquake.core.location

import android.content.Context
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.apis.utils.core.api.AMapUtilCoreApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AmapOneShotLocator(
    private val context: Context,
) {
    suspend fun locate(): AutoLocationResult = suspendCancellableCoroutine { continuation ->
        AMapLocationClient.updatePrivacyShow(context, true, true)
        AMapLocationClient.updatePrivacyAgree(context, true)
        runCatching { AMapUtilCoreApi.setCollectInfoEnable(false) }

        val client = try {
            AMapLocationClient(context.applicationContext)
        } catch (e: Exception) {
            continuation.resume(
                AutoLocationResult.Failure(
                    code = UNKNOWN_ERROR_CODE,
                    message = e.message?.takeIf { it.isNotBlank() } ?: "高德定位初始化失败",
                ),
            )
            return@suspendCancellableCoroutine
        }

        val option = AMapLocationClientOption().apply {
            locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
            isOnceLocation = true
            isOnceLocationLatest = true
            isNeedAddress = true
            httpTimeOut = LOCATION_TIMEOUT_MILLIS
        }

        fun release() {
            runCatching { client.stopLocation() }
            runCatching { client.onDestroy() }
        }

        client.setLocationListener { location ->
            if (!continuation.isActive) {
                release()
                return@setLocationListener
            }
            continuation.resume(location.toAutoLocationResult())
            release()
        }
        client.setLocationOption(option)
        continuation.invokeOnCancellation { release() }
        client.startLocation()
    }

    private fun AMapLocation?.toAutoLocationResult(): AutoLocationResult {
        if (this == null) {
            return AutoLocationResult.Failure(
                code = UNKNOWN_ERROR_CODE,
                message = "定位结果为空",
            )
        }
        return if (errorCode == AMapLocation.LOCATION_SUCCESS) {
            AutoLocationResult.Success(
                latitude = latitude,
                longitude = longitude,
                accuracyMeters = accuracy,
                provider = provider ?: "amap",
                address = address,
            )
        } else {
            AutoLocationResult.Failure(
                code = errorCode,
                message = errorInfo?.takeIf { it.isNotBlank() } ?: "高德定位失败",
            )
        }
    }

    private companion object {
        const val LOCATION_TIMEOUT_MILLIS = 10_000L
        const val UNKNOWN_ERROR_CODE = -1
    }
}
