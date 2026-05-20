package top.qmqaq.pquake.data.source

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import top.qmqaq.pquake.core.AppLog
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude

class WolfxEewParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) : QuakeParser {

    override fun parse(rawMessage: String, sourceName: String): ParseResult = runCatching {
        val obj = json.decodeFromString(JsonObject.serializer(), rawMessage)

        val type = obj["type"]?.jsonPrimitive?.content ?: ""
        if (type == "heartbeat" || type == "pong") {
            AppLog.d("Wolfx", "[$sourceName] 心跳/控制: $type")
            return ParseResult.Skip
        }

        val eventId = field(obj, "EventID", "eventId")
            ?: return ParseResult.Failure("Missing EventID in Wolfx EEW message")
        val originTime = field(obj, "OriginTime", "originTime")
            ?: return ParseResult.Failure("Missing OriginTime in Wolfx EEW message")
        val latitude = doubleField(obj, "Latitude", "latitude")
            ?: return ParseResult.Failure("Missing Latitude in Wolfx EEW message")
        val longitude = doubleField(obj, "Longitude", "longitude")
            ?: return ParseResult.Failure("Missing Longitude in Wolfx EEW message")
        val placeName = field(obj, "HypoCenter", "hypoCenter") ?: ""
        val magnitude = doubleField(obj, "Magnitude", "Magunitude", "magnitude")
            ?: return ParseResult.Failure("Missing Magnitude in Wolfx EEW message")
        val depth = doubleField(obj, "Depth", "depth") ?: 0.0
        val occurredAtMillis = QuakeTimeParser.parseChinaStandardTimeToEpochMillis(originTime)
            ?: System.currentTimeMillis()

        AppLog.i("Wolfx", "[$sourceName] 解析成功: id=$eventId M=$magnitude 位置=$placeName")

        ParseResult.Success(
            QuakeEvent(
                id = "${sourceName}_${eventId}",
                source = sourceName,
                epicenter = Epicenter(
                    latitude = latitude,
                    longitude = longitude,
                    placeName = placeName.ifBlank { "${latitude}, ${longitude}" },
                ),
                magnitude = QuakeMagnitude(magnitude),
                depthKm = depth,
                occurredAtMillis = occurredAtMillis,
            )
        )
    }.fold(
        onSuccess = { it },
        onFailure = {
            AppLog.w("Wolfx", "[$sourceName] 解析异常: ${it.message}", it)
            ParseResult.Failure(it.message ?: "Wolfx EEW parse error")
        },
    )

    private fun field(obj: JsonObject, vararg names: String): String? {
        for (name in names) {
            obj[name]?.jsonPrimitive?.content?.let { return it }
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
