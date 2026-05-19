package top.qmqaq.pquake.data.source

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import top.qmqaq.pquake.data.model.Epicenter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeMagnitude

class SourceMessageParser(
    private val json: Json = Json { ignoreUnknownKeys = true },
) : QuakeParser {
    fun parse(rawMessage: String): ParseResult = parse(rawMessage, "")

    override fun parse(rawMessage: String, sourceName: String): ParseResult = runCatching {
        val payload = json.decodeFromString(TemplateQuakePayload.serializer(), rawMessage)
        QuakeEvent(
            id = payload.id,
            source = payload.source.ifBlank { sourceName },
            epicenter = Epicenter(
                latitude = payload.latitude,
                longitude = payload.longitude,
                placeName = payload.placeName,
            ),
            magnitude = QuakeMagnitude(payload.magnitude),
            depthKm = payload.depthKm,
            occurredAtMillis = payload.occurredAtMillis,
        )
    }.fold(
        onSuccess = { ParseResult.Success(it) },
        onFailure = { ParseResult.Failure(it.message ?: "Unable to parse source message.") },
    )
}

@Serializable
private data class TemplateQuakePayload(
    val id: String,
    val source: String,
    val latitude: Double,
    val longitude: Double,
    val placeName: String,
    val magnitude: Double,
    val depthKm: Double,
    val occurredAtMillis: Long,
)