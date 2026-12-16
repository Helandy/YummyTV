package su.afk.yummy.tv.core.network.yani.realtime

import kotlinx.serialization.json.JsonObject

/** Разобранный входящий JSON-фрейм WebSocket-шлюза YummyAnime. */
data class YaniSocketFrame(
    val event: String,
    val payload: JsonObject,
)
