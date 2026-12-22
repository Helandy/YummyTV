package su.afk.yummy.tv.domain.messages.model

/** Состояние real-time канала сообщений: при [DISCONNECTED] включается запасной REST-поллинг. */
enum class MessageRealtimeConnectionState {
    CONNECTED,
    DISCONNECTED,
}
