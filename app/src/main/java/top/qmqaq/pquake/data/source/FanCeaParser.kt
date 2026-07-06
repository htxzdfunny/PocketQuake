package top.qmqaq.pquake.data.source

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import top.qmqaq.pquake.core.AppLog
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude

class FanCeaParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) : QuakeParser {

    override fun parse(rawMessage: String, sourceName: String): ParseResult = runCatching {
        val wrapper = json.decodeFromString(FanCeaWrapper.serializer(), rawMessage)
        val data = wrapper.Data
            ?: return ParseResult.Skip

        val eventId = data.eventId ?: data.id
            ?: return ParseResult.Failure("Missing eventId in FAN CEA message")
        val latitude = data.latitude
            ?: return ParseResult.Failure("Missing latitude in FAN CEA message")
        val longitude = data.longitude
            ?: return ParseResult.Failure("Missing longitude in FAN CEA message")
        val placeName = data.placeName ?: ""
        val magnitude = data.magnitude
            ?: return ParseResult.Failure("Missing magnitude in FAN CEA message")
        val depth = data.depth?.toDouble() ?: 0.0
        val occurredAtMillis = data.shockTime?.let { QuakeTimeParser.parseChinaStandardTimeToEpochMillis(it) }
            ?: return ParseResult.Failure("Missing or invalid shockTime in FAN CEA message")

        AppLog.i("FAN-CEA", "[$sourceName] 解析成功: id=$eventId M=$magnitude 位置=$placeName epiIntensity=${data.epiIntensity}")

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
            AppLog.w("FAN-CEA", "[$sourceName] 解析异常: ${it.message}", it)
            ParseResult.Failure(it.message ?: "FAN CEA parse error")
        },
    )
}

@Serializable
private data class FanCeaWrapper(
    val Data: FanCeaData? = null,
    val md5: String? = null,
)

@Serializable
private data class FanCeaData(
    val id: String? = null,
    val eventId: String? = null,
    val shockTime: String? = null,
    val longitude: Double? = null,
    val latitude: Double? = null,
    val placeName: String? = null,
    val magnitude: Double? = null,
    val epiIntensity: Double? = null,
    val depth: Int? = null,
    val updates: Int? = null,
)
