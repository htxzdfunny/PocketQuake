package top.qmqaq.pquake.data.station.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import top.qmqaq.pquake.data.source.QuakeTimeParser
import top.qmqaq.pquake.data.station.SeismicStation
import top.qmqaq.pquake.data.station.StationFrame
import top.qmqaq.pquake.data.station.StationObservation

/** CENC 烈度速报列表条目摘要，用于回放/详情匹配。 */
data class CencIntensityReportSummary(
    val id: String,
    val occurredAtMillis: Long?,
    val latitude: Double?,
    val longitude: Double?,
)

class CencIntensityStationParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun parseReportList(rawMessage: String): List<CencIntensityReportSummary> {
        val root = json.decodeFromString(JsonObject.serializer(), rawMessage)
        if (stringField(root, "type") != "cencirlist_response") return emptyList()
        val data = root["Data"]?.jsonArray ?: return emptyList()
        return data.mapNotNull { element ->
            val item = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
            val id = stringField(item, "id") ?: return@mapNotNull null
            CencIntensityReportSummary(
                id = id,
                occurredAtMillis = stringField(item, "oriTime", "eventTime", "shockTime")
                    ?.let { QuakeTimeParser.parseChinaStandardTimeToEpochMillis(it) },
                latitude = doubleField(item, "epiLat", "latitude", "stla"),
                longitude = doubleField(item, "epiLon", "longitude", "stlo"),
            )
        }
    }

    fun parseLatestReportId(rawMessage: String): String? =
        parseReportList(rawMessage).firstOrNull()?.id

    fun parseDetail(rawMessage: String): StationFrame {
        val root = json.decodeFromString(JsonObject.serializer(), rawMessage)
        require(stringField(root, "type") == "cencirdetail_response") { "Not a CENC intensity detail response." }
        val data = root["Data"]?.jsonObject ?: error("Missing Data in CENC intensity detail.")
        val observedAt = stringField(data, "oriTime", "eventTime", "shockTime", "reportTime")
            ?.let { QuakeTimeParser.parseChinaStandardTimeToEpochMillis(it) }
            ?: System.currentTimeMillis()
        val stations = stationArray(data["instrument_intensity_json"])
        return StationFrame(
            source = SOURCE_NAME,
            observedAtMillis = observedAt,
            observations = stations.map { item ->
                val id = stringField(item, "stID", "stationId", "id") ?: "unknown"
                val latitude = doubleField(item, "stla", "latitude", "lat") ?: 0.0
                val longitude = doubleField(item, "stlo", "longitude", "lng", "lon") ?: 0.0
                val intensity = doubleField(item, "INT", "intensity", "i", "I") ?: 0.0
                StationObservation(
                    station = SeismicStation(
                        id = id,
                        source = SOURCE_NAME,
                        latitude = latitude,
                        longitude = longitude,
                        name = stringField(item, "stName", "name") ?: id,
                    ),
                    observedAtMillis = observedAt,
                    rawValue = intensity.toString(),
                    intensity = intensity,
                    isActive = intensity >= ACTIVE_INTENSITY,
                )
            },
        )
    }

    fun responseType(rawMessage: String): String? =
        runCatching {
            stringField(json.decodeFromString(JsonObject.serializer(), rawMessage), "type")
        }.getOrNull()

    private fun stationArray(element: JsonElement?): List<JsonObject> {
        return when (element) {
            is JsonArray -> element.mapNotNull { it.jsonObject }
            else -> emptyList()
        }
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
        const val SOURCE_NAME = "FAN-CENC-IR"
        private const val ACTIVE_INTENSITY = 3.0
    }
}
