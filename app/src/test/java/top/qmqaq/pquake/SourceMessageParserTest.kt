package top.qmqaq.pquake.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.model.WarningLevel

class SourceMessageParserTest {
    @Test
    fun parseTemplateJsonMapsPayloadToQuakeEvent() {
        val parser = SourceMessageParser()
        val payload = """
            {
              "id": "evt-1",
              "source": "template",
              "latitude": 31.2,
              "longitude": 103.8,
              "placeName": "四川阿坝附近",
              "magnitude": 5.8,
              "depthKm": 10.0,
              "occurredAtMillis": 1700000000000
            }
        """.trimIndent()

        val result = parser.parse(payload)

        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        assertEquals("evt-1", event.id)
        assertEquals("四川阿坝附近", event.epicenter.placeName)
        assertEquals(WarningLevel.WARNING, event.warningLevel)
    }

    @Test
    fun parseInvalidPayloadReturnsFailureInsteadOfThrowing() {
        val result = SourceMessageParser().parse("not-json")

        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun fanCencSuccessPayloadReturnsParseResultSuccess() {
        val payload = """
            {
              "Data": {
                "eventId": "AU.20260518214425.4",
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 109.37,
                "latitude": 24.31,
                "placeName": "广西柳州市柳南区",
                "magnitude": 5.2,
                "depth": 10
              }
            }
        """.trimIndent()

        val result = FanCencParser().parse(payload, "FAN-CENC")

        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        assertEquals("FAN-CENC_AU.20260518214425.4", event.id)
        assertEquals("广西柳州市柳南区", event.epicenter.placeName)
        assertEquals(5.2, event.magnitude.value, 0.0)
    }

    @Test
    fun fanCeaSuccessPayloadReturnsParseResultSuccess() {
        val payload = """
            {
              "Data": {
                "id": "202605182144.0001",
                "shockTime": "2026-05-18 21:44:25",
                "longitude": 109.37,
                "latitude": 24.31,
                "placeName": "广西柳州市柳南区",
                "magnitude": 5.4,
                "epiIntensity": 7.1,
                "depth": 10
              }
            }
        """.trimIndent()

        val result = FanCeaParser().parse(payload, "FAN-CEA")

        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        assertEquals("FAN-CEA_202605182144.0001", event.id)
        assertEquals("广西柳州市柳南区", event.epicenter.placeName)
        assertEquals(5.4, event.magnitude.value, 0.0)
    }

    @Test
    fun wolfxSuccessPayloadReturnsParseResultSuccess() {
        val payload = """
            {
              "EventID": "20260518214425",
              "OriginTime": "2026-05-18 21:44:25",
              "Longitude": 109.37,
              "Latitude": 24.31,
              "HypoCenter": "广西柳州市柳南区",
              "Magnitude": 5.3,
              "Depth": 10
            }
        """.trimIndent()

        val result = WolfxEewParser().parse(payload, "Wolfx-CENC")

        assertTrue(result is ParseResult.Success)
        val event = (result as ParseResult.Success).event
        assertEquals("Wolfx-CENC_20260518214425", event.id)
        assertEquals("广西柳州市柳南区", event.epicenter.placeName)
        assertEquals(5.3, event.magnitude.value, 0.0)
    }
}