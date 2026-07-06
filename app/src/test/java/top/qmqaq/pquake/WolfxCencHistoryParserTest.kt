package top.qmqaq.pquake.data.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.qmqaq.pquake.data.history.parser.WolfxCencHistoryParser

class WolfxCencHistoryParserTest {

    @Test
    fun parsesWolfxCencEqlistItemsAndKeepsOrder() {
        val payload = """{
            "No1": {
                "type": "reviewed",
                "EventID": "CD.20260706071531.566",
                "time": "2026-07-06 07:10:27",
                "location": "云南大理州宾川县",
                "placeName": "云南大理州宾川县",
                "magnitude": "3.2",
                "depth": "10",
                "latitude": "25.94",
                "longitude": "100.57",
                "intensity": "5"
            },
            "No2": {
                "type": "automatic",
                "EventID": "AU.20260705233015.1",
                "time": "2026-07-05 23:30:14",
                "location": "四川德阳市绵竹市",
                "placeName": "四川德阳市绵竹市",
                "magnitude": "4.5",
                "depth": "18",
                "latitude": "31.58",
                "longitude": "104.00",
                "intensity": "5"
            },
            "md5": "41c8737f87d5cac68d60796a69e3f23e"
        }"""

        val events = WolfxCencHistoryParser().parse(payload)

        assertEquals(2, events.size)
        val first = events[0]
        assertEquals("Wolfx-CENC_CD.20260706071531.566", first.id)
        assertEquals("Wolfx-CENC", first.source)
        assertEquals("云南大理州宾川县", first.epicenter.placeName)
        assertEquals(3.2, first.magnitude.value, 0.0)
        assertEquals(10.0, first.depthKm, 0.0)
        assertEquals("5", first.maxIntensity)
        assertFalse(first.isAutomatic)

        val second = events[1]
        assertEquals("(A)四川德阳市绵竹市", second.epicenter.placeName)
        assertTrue(second.isAutomatic)
    }

    @Test
    fun skipsMalformedItemsAndIgnoresMd5Field() {
        val payload = """{
            "No1": {"type": "reviewed", "time": "not-a-time", "magnitude": "3.0"},
            "No2": {
                "type": "reviewed",
                "EventID": "CD.1",
                "time": "2026-07-01 00:00:00",
                "placeName": "测试地点",
                "magnitude": "4.0",
                "depth": "8",
                "latitude": "30.00",
                "longitude": "104.00",
                "intensity": "4"
            },
            "md5": "abc"
        }"""

        val events = WolfxCencHistoryParser().parse(payload)

        assertEquals(1, events.size)
        assertEquals("CD.1", events.single().rawId)
    }
}
