package top.qmqaq.pquake.data.source

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import top.qmqaq.pquake.core.AppLog
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude

class FanRegionalParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) : QuakeParser {

    override fun parse(rawMessage: String, sourceName: String): ParseResult = runCatching {
        val obj = json.decodeFromString(JsonObject.serializer(), rawMessage)

        val data = obj["Data"]?.jsonObject
            ?: return ParseResult.Skip

        val latitude = doubleField(data, "latitude", "lat")
            ?: return ParseResult.Failure("Missing latitude in $sourceName message")
        val longitude = doubleField(data, "longitude", "lng", "lon")
            ?: return ParseResult.Failure("Missing longitude in $sourceName message")
        val magnitude = doubleField(data, "magnitude", "magnitudel", "mag")
            ?: return ParseResult.Failure("Missing magnitude in $sourceName message")
        val placeName = stringField(data, "placeName", "place_name", "location") ?: ""
        val depthKm = doubleField(data, "depth", "depthKm") ?: 0.0
        val occurredAtMillis = stringField(data, "shockTime", "shock_time", "time")
            ?.let { QuakeTimeParser.parseChinaStandardTimeToEpochMillis(it) }
            ?: return ParseResult.Failure("Missing or invalid shockTime in $sourceName message")

        val rawEventId = stringField(data, "eventId", "id", "event_id")
            ?: generateRawId(sourceName, occurredAtMillis, latitude, longitude, magnitude)

        AppLog.i("FAN-Regional", "[$sourceName] 解析成功: id=$rawEventId M=$magnitude 位置=$placeName")

        ParseResult.Success(
            QuakeEvent(
                id = "${sourceName}_${rawEventId}",
                source = sourceName,
                epicenter = Epicenter(
                    latitude = latitude,
                    longitude = longitude,
                    placeName = placeName.ifBlank { "${latitude}, ${longitude}" },
                ),
                magnitude = QuakeMagnitude(magnitude),
                depthKm = depthKm,
                occurredAtMillis = occurredAtMillis,
            )
        )
    }.fold(
        onSuccess = { it },
        onFailure = {
            AppLog.w("FAN-Regional", "[$sourceName] 解析异常: ${it.message}", it)
            ParseResult.Failure(it.message ?: "FAN Regional parse error")
        },
    )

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

    private fun generateRawId(
        sourceName: String,
        occurredAtMillis: Long,
        latitude: Double,
        longitude: Double,
        magnitude: Double,
    ): String {
        val timePart = QuakeTimeParser.formatEpochToUtcCompact(occurredAtMillis)
        val latPart = (latitude * 100).toInt()
        val lngPart = (longitude * 100).toInt()
        val magPart = (magnitude * 10).toInt()
        return "${sourceName}_${timePart}_${latPart}_${lngPart}_m${magPart}"
    }
}
