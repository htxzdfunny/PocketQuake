package top.qmqaq.pquake.data.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.history.parser.FanHistoryEndpoint
import top.qmqaq.pquake.data.history.parser.FanHistoryParser
import top.qmqaq.pquake.data.model.QuakeEventKind

class FanHistoryParserTest {

    @Test
    fun cencListResponseNormalizesNationalHistoryEvents() {
        val payload = """{
            "type": "cenclist_response",
            "Data": [
                {
                    "id": "CENC-1",
                    "shockTime": "2026-05-21 12:34:56",
                    "latitude": "30.12",
                    "longitude": "103.45",
                    "placeName": "四川成都市都江堰市",
                    "depth": "10",
                    "magnitude": "4.6",
                    "infoTypeName": "自动测定"
                }
            ]
        }"""

        val events = FanHistoryParser().parse(payload, FanHistoryEndpoint.CENC)

        assertEquals(1, events.size)
        val event = events.single()
        assertEquals("FAN-CENC_CENC-1", event.id)
        assertEquals("FAN-CENC", event.source)
        assertEquals(QuakeEventKind.HISTORY, event.kind)
        assertEquals("(A)四川成都市都江堰市", event.epicenter.placeName)
        assertEquals(30.12, event.epicenter.latitude, 0.0)
        assertEquals(103.45, event.epicenter.longitude, 0.0)
        assertEquals(10.0, event.depthKm, 0.0)
        assertEquals(4.6, event.magnitude.value, 0.0)
        assertFalse(event.isCanceled)
        assertTrue(event.isAutomatic)
    }

    @Test
    fun fssnListResponseKeepsReceiveTypeAndCanceledState() {
        val payload = """{
            "type": "fssnlist_response",
            "Data": [
                {
                    "ID": "FSSN-1",
                    "shockTime": "2026-05-21 13:00:00",
                    "latitude": "23.5",
                    "longitude": "121.2",
                    "placeName": "Hualien",
                    "placeName_zh": "台湾花莲县近海",
                    "depth": "18",
                    "magnitude": "5.2",
                    "infoTypeName": "正式(已核实)"
                },
                {
                    "ID": "FSSN-2",
                    "shockTime": "2026-05-21 13:10:00",
                    "latitude": "24.0",
                    "longitude": "122.0",
                    "placeName": "Taiwan region",
                    "depth": "20",
                    "magnitude": "4.1",
                    "infoTypeName": "取消"
                }
            ]
        }"""

        val events = FanHistoryParser().parse(payload, FanHistoryEndpoint.FSSN)

        assertEquals(2, events.size)
        assertEquals("台湾花莲县近海", events[0].epicenter.placeName)
        assertFalse(events[0].isAutomatic)
        assertFalse(events[0].isCanceled)
        assertEquals("FSSN-2", events[1].rawId)
        assertTrue(events[1].isCanceled)
    }

    @Test
    fun cwaListResponseExtractsTaiwanHypocenterFromPlaceName() {
        val payload = """{
            "type": "cwalist_response",
            "Data": [
                {
                    "id": "CWA-1",
                    "shockTime": "2026-05-21 14:00:00",
                    "latitude": 23.89,
                    "longitude": 121.55,
                    "placeName": "花蓮縣政府南南西方 10.0 公里 (位於花蓮縣壽豐鄉)",
                    "depth": 12.3,
                    "magnitude": 4.8,
                    "maxIntensity": "4級"
                }
            ]
        }"""

        val event = FanHistoryParser().parse(payload, FanHistoryEndpoint.CWA).single()

        assertEquals("FAN-CWA_CWA-1", event.id)
        assertEquals("FAN-CWA", event.source)
        assertEquals("花蓮縣壽豐鄉", event.epicenter.placeName)
        assertEquals("4級", event.maxIntensity)
    }
}
