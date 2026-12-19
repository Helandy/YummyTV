package su.afk.yummy.tv.core.network.yani.realtime

import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** Фабрика WebSocket-соединений: позволяет подменять OkHttp в unit-тестах. */
internal fun interface YaniWebSocketFactory {
    fun open(host: String, lang: String, token: String, listener: WebSocketListener): WebSocket
}
