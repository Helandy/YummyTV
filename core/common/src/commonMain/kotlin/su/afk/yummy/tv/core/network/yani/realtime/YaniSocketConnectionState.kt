package su.afk.yummy.tv.core.network.yani.realtime

/** Состояние подключения к WebSocket-шлюзу YummyAnime. */
enum class YaniSocketConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}
