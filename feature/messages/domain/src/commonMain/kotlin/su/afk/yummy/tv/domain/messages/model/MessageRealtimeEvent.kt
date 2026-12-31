package su.afk.yummy.tv.domain.messages.model

/** События реального времени по сообщениям и диалогам, поступающие из WebSocket. */
sealed interface MessageRealtimeEvent {
    data class MessageReceived(val message: ChatMessage) : MessageRealtimeEvent
    data class MessageEdited(val message: ChatMessage) : MessageRealtimeEvent
    data class MessageDeleted(val message: ChatMessage) : MessageRealtimeEvent
    data class MessagesRead(
        val peerUserId: Int,
        val isOwner: Boolean,
    ) : MessageRealtimeEvent
    data object Reconnected : MessageRealtimeEvent
}
