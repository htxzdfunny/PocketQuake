package top.qmqaq.pquake.data.source

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.domain.WarningDecisionEngine

class FanParserTest {

    // --- FanCencParser Skip / Failure ---

    @Test
    fun fanCencNoDataReturnsSkip() {
        val payload = """{"md5":"abc123"}"""
        val result = FanCencParser().parse(payload, "FAN-CENC")
        assertTrue(result is ParseResult.Skip)
    }

    @Test
    fun fanCencEmptyDataReturnsSkip() {
        val payload = """{}"""
        val result = FanCencParser().parse(payload, "FAN-CENC")
        assertTrue(result is ParseResult.Skip)
    }

    @Test
    fun fanCencMissingEventIdReturnsFailure() {
        val payload = """{
            "Data": {
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 109.37,
                "latitude": 24.31,
                "magnitude": 5.2
            }
        }"""
        val result = FanCencParser().parse(payload, "FAN-CENC")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun fanCencMissingLatitudeReturnsFailure() {
        val payload = """{
            "Data": {
                "eventId": "AU.123",
                "longitude": 109.37,
                "magnitude": 5.2
            }
        }"""
        val result = FanCencParser().parse(payload, "FAN-CENC")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun fanCencMissingShockTimeReturnsFailureInsteadOfUsingCurrentTime() {
        val payload = """{
            "Data": {
                "eventId": "AU.no-time",
                "longitude": 109.37,
                "latitude": 24.31,
                "placeName": "广西柳州市柳南区",
                "magnitude": 5.2
            }
        }"""
        val result = FanCencParser().parse(payload, "FAN-CENC")
        assertTrue(result is ParseResult.Failure)
    }

    // --- FanCeaParser Skip / Failure ---

    @Test
    fun fanCeaNoDataReturnsSkip() {
        val payload = """{"md5":"abc"}"""
        val result = FanCeaParser().parse(payload, "FAN-CEA")
        assertTrue(result is ParseResult.Skip)
    }

    @Test
    fun fanCeaMissingIdAndEventIdReturnsFailure() {
        val payload = """{
            "Data": {
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 109.37,
                "latitude": 24.31,
                "magnitude": 5.4
            }
        }"""
        val result = FanCeaParser().parse(payload, "FAN-CEA")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun fanCeaMissingShockTimeReturnsFailureInsteadOfUsingCurrentTime() {
        val payload = """{
            "Data": {
                "id": "CEA.no-time",
                "longitude": 101.09,
                "latitude": 29.43,
                "placeName": "四川甘孜州雅江县",
                "magnitude": 4.0
            }
        }"""
        val result = FanCeaParser().parse(payload, "FAN-CEA")
        assertTrue(result is ParseResult.Failure)
    }

    // --- FanRegionalParser ---

    @Test
    fun fanRegionalNoDataReturnsSkip() {
        val payload = """{"md5":"xyz"}"""
        val result = FanRegionalParser().parse(payload, "FAN-Ningxia")
        assertTrue(result is ParseResult.Skip)
    }

    @Test
    fun fanRegionalMissingLatitudeReturnsFailure() {
        val payload = """{
            "Data": {
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 109.37,
                "magnitude": 4.8
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Ningxia")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun fanRegionalMissingMagnitudeReturnsFailure() {
        val payload = """{
            "Data": {
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 109.37,
                "latitude": 24.31
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Ningxia")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun fanRegionalMissingShockTimeReturnsFailureInsteadOfUsingCurrentTime() {
        val payload = """{
            "Data": {
                "longitude": 108.37,
                "latitude": 23.82,
                "placeName": "广西来宾市",
                "magnitude": 3.6,
                "depth": 10
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Guangxi")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun fanRegionalProvincialSampleParsesSuccess() {
        val payload = """{
            "Data": {
                "eventId": "NX.202605182144.1",
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 106.23,
                "latitude": 35.56,
                "placeName": "宁夏固原市",
                "magnitude": 4.8,
                "depth": 12
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Ningxia")
        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        assertEquals("FAN-Ningxia", event.source)
        assertEquals(4.8, event.magnitude.value, 0.0)
        assertTrue(event.id.startsWith("FAN-Ningxia_NX."))
    }

    @Test
    fun fanRegionalWithoutIdGeneratesStableId() {
        val payload = """{
            "Data": {
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 108.37,
                "latitude": 23.82,
                "placeName": "广西来宾市",
                "magnitude": 3.6,
                "depth": 10
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Guangxi")
        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        assertEquals("FAN-Guangxi", event.source)
        assertTrue(event.id.startsWith("FAN-Guangxi_FAN-Guangxi_"))
        assertEquals(3.6, event.magnitude.value, 0.0)
    }

    @Test
    fun fanRegionalWithMagnitudelTypoFieldParsesCorrectly() {
        val payload = """{
            "Data": {
                "id": "SX.202605182144.1",
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 112.55,
                "latitude": 37.87,
                "placeName": "山西太原市",
                "magnitudel": 3.2,
                "depth": 8
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Shanxi")
        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        assertEquals(3.2, event.magnitude.value, 0.0)
    }

    // --- QuakeTimeParser ---

    @Test
    fun quakeTimeParserParsesChinaStandardTimeCorrectly() {
        val epoch = QuakeTimeParser.parseChinaStandardTimeToEpochMillis("1970-01-01 08:00:00")
        assertEquals(0L, epoch)
    }

    @Test
    fun quakeTimeParserParsesKnownChinaStandardTimeCorrectly() {
        val epoch = QuakeTimeParser.parseChinaStandardTimeToEpochMillis("2026-05-18 21:44:25")
        val expected = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        }.parse("2026-05-18 21:44:25")!!.time
        assertEquals(expected, epoch)
    }

    @Test
    fun fanCencParseUsesChinaStandardTimeNotUtc() {
        val payload = """{
            "Data": {
                "eventId": "AU.test.timezone",
                "shockTime": "2026-01-01 00:00:00",
                "longitude": 109.37,
                "latitude": 24.31,
                "magnitude": 5.2
            }
        }"""
        val result = FanCencParser().parse(payload, "FAN-CENC")
        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event

        val utcEpoch = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.parse("2026-01-01 00:00:00")!!.time
        val shanghaiEpoch = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        }.parse("2026-01-01 00:00:00")!!.time

        assertEquals(shanghaiEpoch.toDouble(), event.occurredAtMillis.toDouble(), 0.0)
        assertTrue(event.occurredAtMillis != utcEpoch)
    }

    @Test
    fun fanCeaParseUsesChinaStandardTime() {
        val payload = """{
            "Data": {
                "id": "cea-timezone",
                "eventId": "202601010000.0001",
                "shockTime": "2026-01-01 00:00:00",
                "longitude": 101.09,
                "latitude": 29.43,
                "placeName": "四川甘孜州雅江县",
                "magnitude": 4.0
            }
        }"""
        val result = FanCeaParser().parse(payload, "FAN-CEA")
        assertTrue(result is ParseResult.Success)

        val expected = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        }.parse("2026-01-01 00:00:00")!!.time
        assertEquals(expected, (result as ParseResult.Success).event.occurredAtMillis)
    }

    @Test
    fun fanRegionalParseUsesChinaStandardTime() {
        val payload = """{
            "Data": {
                "shockTime": "2026-05-20 16:23:38",
                "longitude": 109.28,
                "latitude": 24.42,
                "placeName": "广西柳州市柳南区",
                "magnitude": 3.7,
                "depth": 5
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Guangxi")
        assertTrue(result is ParseResult.Success)

        val expected = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        }.parse("2026-05-20 16:23:38")!!.time
        assertEquals(expected, (result as ParseResult.Success).event.occurredAtMillis)
    }

    @Test
    fun wolfxParseUsesChinaStandardTime() {
        val payload = """{
            "type": "cenc_eew",
            "EventID": "202605202025.0001",
            "OriginTime": "2026-05-20 20:25:34",
            "HypoCenter": "台湾台东县海域",
            "Latitude": 23.23,
            "Longitude": 121.569,
            "Magnitude": 4.1,
            "Depth": 22
        }"""
        val result = WolfxEewParser().parse(payload, "Wolfx-CENC")
        assertTrue(result is ParseResult.Success)

        val expected = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        }.parse("2026-05-20 20:25:34")!!.time
        assertEquals(expected, (result as ParseResult.Success).event.occurredAtMillis)
    }

    @Test
    fun guangxiLogSampleIsExpiredNotFutureAfterChinaStandardParsing() {
        val payload = """{
            "Data": {
                "shockTime": "2026-05-20 16:23:38",
                "longitude": 109.28,
                "latitude": 24.42,
                "placeName": "广西柳州市柳南区",
                "magnitude": 3.7,
                "depth": 5
            }
        }"""
        val result = FanRegionalParser().parse(payload, "FAN-Guangxi")
        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        val nowMillis = QuakeTimeParser.parseChinaStandardTimeToEpochMillis("2026-05-20 22:31:11")!!

        val decision = WarningDecisionEngine().evaluate(event, nowMillis)

        assertFalse(decision.shouldNotify)
        assertTrue(decision.reason.contains("超过实时告警窗口"))
        assertFalse(decision.reason.contains("晚于当前时间"))
    }
}
