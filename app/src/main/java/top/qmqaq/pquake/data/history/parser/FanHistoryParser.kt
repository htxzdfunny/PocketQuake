package top.qmqaq.pquake.data.history.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import top.qmqaq.pquake.data.history.HistoricalQuakeEvent
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeMagnitude
import top.qmqaq.pquake.data.source.QuakeTimeParser

enum class FanHistoryEndpoint(
    val sourceName: String,
    val command: String,
    val responseType: String,
    val url: String,
) {
    CENC(
        sourceName = "FAN-CENC",
        command = "cenclist",
        responseType = "cenclist_response",
        url = "https://news.ceic.ac.cn/",
    ),
    FSSN(
        sourceName = "FAN-FSSN",
        command = "fssnlist",
        responseType = "fssnlist_response",
        url = "https://seismic.fanstudio.tech/",
    ),
    CWA(
        sourceName = "FAN-CWA",
        command = "cwalist",
        responseType = "cwalist_response",
        url = "https://scweb.cwa.gov.tw/zh-tw/earthquake/data",
    );

    companion object {
        val defaultEnabled: Set<String> = entries.map { it.sourceName }.toSet()
        val websocketUrls: List<String> = listOf(
            "wss://ws.fanstudio.tech/all",
            "wss://ws.fanstudio.hk/all",
        )
    }
}

class FanHistoryParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun parse(rawMessage: String, endpoint: FanHistoryEndpoint): List<HistoricalQuakeEvent> {
        val root = json.decodeFromString(JsonObject.serializer(), rawMessage)
        val type = stringField(root, "type") ?: return emptyList()
        if (type != endpoint.responseType) return emptyList()
        val data = root["Data"]?.jsonArray ?: return emptyList()
        return data.mapNotNull { element ->
            when (endpoint) {
                FanHistoryEndpoint.CENC -> parseCenc(element, endpoint)
                FanHistoryEndpoint.FSSN -> parseFssn(element, endpoint)
                FanHistoryEndpoint.CWA -> parseCwa(element, endpoint)
            }
        }
    }

    fun responseType(rawMessage: String): String? =
        runCatching {
            stringField(json.decodeFromString(JsonObject.serializer(), rawMessage), "type")
        }.getOrNull()

    private fun parseCenc(element: JsonElement, endpoint: FanHistoryEndpoint): HistoricalQuakeEvent? {
        val item = element.jsonObject
        val rawId = stringField(item, "id") ?: return null
        val latitude = doubleField(item, "latitude") ?: return null
        val longitude = doubleField(item, "longitude") ?: return null
        val magnitude = doubleField(item, "magnitude") ?: return null
        val depth = doubleField(item, "depth") ?: 0.0
        val shockTime = stringField(item, "shockTime") ?: return null
        val occurredAt = QuakeTimeParser.parseChinaStandardTimeToEpochMillis(shockTime) ?: return null
        val infoTypeName = stringField(item, "infoTypeName").orEmpty()
        val placeName = stringField(item, "placeName").orEmpty()
        val isAutomatic = !infoTypeName.contains("正式")
        return HistoricalQuakeEvent(
            id = "${endpoint.sourceName}_$rawId",
            rawId = rawId,
            source = endpoint.sourceName,
            epicenter = Epicenter(latitude, longitude, if (isAutomatic) "(A)$placeName" else placeName),
            magnitude = QuakeMagnitude(magnitude),
            depthKm = depth,
            occurredAtMillis = occurredAt,
            url = endpoint.url,
            maxIntensity = calcCsisLevel(magnitude, depth).toString(),
            isAutomatic = isAutomatic,
            isCanceled = infoTypeName.contains("取消"),
        )
    }

    private fun parseFssn(element: JsonElement, endpoint: FanHistoryEndpoint): HistoricalQuakeEvent? {
        val item = element.jsonObject
        val rawId = stringField(item, "ID", "id") ?: return null
        val latitude = doubleField(item, "latitude") ?: return null
        val longitude = doubleField(item, "longitude") ?: return null
        val magnitude = doubleField(item, "magnitude") ?: 0.0
        val depth = doubleField(item, "depth") ?: 0.0
        val shockTime = stringField(item, "shockTime") ?: return null
        val occurredAt = QuakeTimeParser.parseChinaStandardTimeToEpochMillis(shockTime) ?: return null
        val infoTypeName = stringField(item, "infoTypeName").orEmpty()
        val isCanceled = infoTypeName == "取消"
        val isAutomatic = infoTypeName != "正式(已核实)"
        val placeName = stringField(item, "placeName_zh", "placeName").orEmpty()
        val prefix = when (infoTypeName) {
            "已确认" -> "(A)"
            "正式(已核实)" -> ""
            "取消" -> "(X)"
            else -> infoTypeName.takeIf { it.isNotBlank() }.orEmpty()
        }
        return HistoricalQuakeEvent(
            id = "${endpoint.sourceName}_$rawId",
            rawId = rawId,
            source = endpoint.sourceName,
            epicenter = Epicenter(latitude, longitude, "$prefix$placeName"),
            magnitude = QuakeMagnitude(magnitude),
            depthKm = depth,
            occurredAtMillis = occurredAt,
            url = endpoint.url,
            maxIntensity = if (magnitude > 0.0) calcCsisLevel(magnitude, depth).toString() else "不明",
            isAutomatic = isAutomatic,
            isCanceled = isCanceled,
        )
    }

    private fun parseCwa(element: JsonElement, endpoint: FanHistoryEndpoint): HistoricalQuakeEvent? {
        val item = element.jsonObject
        val rawId = stringField(item, "id") ?: return null
        val latitude = doubleField(item, "latitude") ?: return null
        val longitude = doubleField(item, "longitude") ?: return null
        val magnitude = doubleField(item, "magnitude") ?: return null
        val depth = doubleField(item, "depth") ?: 0.0
        val shockTime = stringField(item, "shockTime") ?: return null
        val occurredAt = QuakeTimeParser.parseChinaStandardTimeToEpochMillis(shockTime) ?: return null
        val placeName = stringField(item, "placeName").orEmpty()
        return HistoricalQuakeEvent(
            id = "${endpoint.sourceName}_$rawId",
            rawId = rawId,
            source = endpoint.sourceName,
            epicenter = Epicenter(latitude, longitude, extractCwaHypocenter(placeName)),
            magnitude = QuakeMagnitude(magnitude),
            depthKm = depth,
            occurredAtMillis = occurredAt,
            url = endpoint.url,
            maxIntensity = stringField(item, "maxIntensity"),
            isAutomatic = false,
            isCanceled = false,
        )
    }

    private fun extractCwaHypocenter(placeName: String): String {
        val start = placeName.indexOf("(位於")
        val end = placeName.indexOf(")", startIndex = (start + 1).coerceAtLeast(0))
        return if (start == -1 || end == -1 || start + 3 >= end) {
            placeName
        } else {
            placeName.substring(start + 3, end)
        }
    }

    private fun calcCsisLevel(magnitude: Double, depthKm: Double): Int {
        if (magnitude <= 0.0) return 0
        val depthPenalty = when {
            depthKm <= 10.0 -> 0
            depthKm <= 30.0 -> 1
            depthKm <= 70.0 -> 2
            else -> 3
        }
        return (magnitude * 1.4 - depthPenalty).toInt().coerceIn(0, 12)
    }

    private fun stringField(obj: JsonObject, vararg names: String): String? {
        for (name in names) {
            obj[name]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    private fun doubleField(obj: JsonObject, vararg names: String): Double? {
        for (name in names) {
            obj[name]?.jsonPrimitive?.doubleOrNull?.let { return it }
        }
        return null
    }
}
