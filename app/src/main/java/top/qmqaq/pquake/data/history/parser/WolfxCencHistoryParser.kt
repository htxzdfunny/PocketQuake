package top.qmqaq.pquake.data.history.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import top.qmqaq.pquake.data.history.HistoricalQuakeEvent
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeMagnitude
import top.qmqaq.pquake.data.source.QuakeTimeParser

/**
 * 解析 Wolfx 中国地震台网地震信息列表（https://api.wolfx.jp/cenc_eqlist.json）。
 *
 * 现网格式：顶层为 "No1".."No50" 对象加 "md5" 校验字段；条目字段均为字符串，
 * 含 type(automatic/reviewed)、EventID、time(UTC+8)、placeName、magnitude、depth、
 * latitude、longitude、intensity。
 */
class WolfxCencHistoryParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun parse(rawMessage: String): List<HistoricalQuakeEvent> {
        val root = json.decodeFromString(JsonObject.serializer(), rawMessage)
        return root.entries
            .filter { (key, _) -> key.startsWith("No") }
            .sortedBy { (key, _) -> key.removePrefix("No").toIntOrNull() ?: Int.MAX_VALUE }
            .mapNotNull { (_, element) ->
                runCatching { parseItem(element.jsonObject) }.getOrNull()
            }
    }

    private fun parseItem(item: JsonObject): HistoricalQuakeEvent? {
        val time = stringField(item, "time") ?: return null
        val occurredAt = QuakeTimeParser.parseChinaStandardTimeToEpochMillis(time) ?: return null
        val latitude = doubleField(item, "latitude") ?: return null
        val longitude = doubleField(item, "longitude") ?: return null
        val magnitude = doubleField(item, "magnitude") ?: return null
        val depth = doubleField(item, "depth") ?: 0.0
        val placeName = stringField(item, "placeName", "location") ?: return null
        val type = stringField(item, "type").orEmpty()
        val isAutomatic = type.equals("automatic", ignoreCase = true)
        val rawId = stringField(item, "EventID")
            ?: "${time}_${latitude}_${longitude}_$magnitude"
        return HistoricalQuakeEvent(
            id = "${SOURCE_NAME}_$rawId",
            rawId = rawId,
            source = SOURCE_NAME,
            epicenter = Epicenter(latitude, longitude, if (isAutomatic) "(A)$placeName" else placeName),
            magnitude = QuakeMagnitude(magnitude),
            depthKm = depth,
            occurredAtMillis = occurredAt,
            url = SOURCE_URL,
            maxIntensity = stringField(item, "intensity"),
            isAutomatic = isAutomatic,
            isCanceled = false,
        )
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

    companion object {
        const val SOURCE_NAME = "Wolfx-CENC"
        const val SOURCE_URL = "https://api.wolfx.jp/cenc_eqlist.json"
    }
}
