package su.afk.yummy.tv.core.network.yani.realtime

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import su.afk.yummy.tv.core.network.yani.YaniApiJson

/**
 * Протокол WebSocket-шлюза YummyAnime: список хостов, исходящие команды и разбор входящих фреймов.
 */
internal object YaniSocketProtocol {

    val HOSTS = listOf(
        "socket1.yani.tv",
        "socket2.yani.tv",
        "socket3.yani.tv",
        "socket1.yummyani.me",
        "socket2.yummyani.me",
        "socket3.yummyani.me",
    )

    const val DEFAULT_LANG = "ru"
    const val CLOSE_NORMAL = 1000
    const val CLOSE_TOKEN_DENIED = 1008

    const val FRAME_SUBSCRIBE_EVENTS = """{"event":"subscribe-events"}"""
    const val FRAME_UNSUBSCRIBE_EVENTS = """{"event":"unsubscribe-events"}"""
    const val FRAME_PING = """{"event":"ping"}"""
    const val FRAME_CHAT_SUBSCRIBE = """{"event":"chat-subscribe","subscribe":true}"""
    const val FRAME_CHAT_UNSUBSCRIBE = """{"event":"chat-subscribe","subscribe":false}"""

    private const val EVENT_PONG = "pong"
    private const val MAX_FRAME_CHARS = 1_048_576

    sealed interface ParsedFrame {
        data object Pong : ParsedFrame
        data class Event(val frame: YaniSocketFrame) : ParsedFrame
    }

    /** Разбирает сырой текстовый фрейм; слишком большие и некорректные пакеты отбрасывает. */
    fun parseFrame(text: String): ParsedFrame? {
        if (text.length > MAX_FRAME_CHARS) return null
        val payload = runCatching { YaniApiJson.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return null
        val event = payload["event"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        return if (event == EVENT_PONG) {
            ParsedFrame.Pong
        } else {
            ParsedFrame.Event(YaniSocketFrame(event = event, payload = payload))
        }
    }
}
