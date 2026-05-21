package top.qmqaq.pquake

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import top.qmqaq.pquake.core.location.AutoLocationResult
import top.qmqaq.pquake.core.location.toUserLocationOrNull

class AutoLocationResultTest {
    @Test
    fun successWithValidCoordinatesCanBeSaved() {
        val result = AutoLocationResult.Success(
            latitude = 30.67,
            longitude = 104.06,
            accuracyMeters = 18.5f,
            provider = "amap",
            address = "四川省成都市",
        )

        assertEquals(30.67, result.toUserLocationOrNull()?.latitude ?: Double.NaN, 0.0)
        assertEquals(104.06, result.toUserLocationOrNull()?.longitude ?: Double.NaN, 0.0)
    }

    @Test
    fun successWithInvalidCoordinatesIsRejected() {
        val result = AutoLocationResult.Success(
            latitude = 120.0,
            longitude = 104.06,
            accuracyMeters = 18.5f,
            provider = "amap",
            address = null,
        )

        assertNull(result.toUserLocationOrNull())
    }

    @Test
    fun failureCannotBeSavedAsUserLocation() {
        val result = AutoLocationResult.Failure(
            code = 12,
            message = "缺少定位权限",
        )

        assertNull(result.toUserLocationOrNull())
    }
}
