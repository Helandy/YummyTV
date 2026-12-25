package su.afk.yummy.tv.feature.messages.chat.model

import su.afk.yummy.tv.domain.messages.model.ChatMessage
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent

/** Обновление переписки в чате: либо REST-снимок (fallback/catch-up), либо live-событие сокета. */
sealed interface ChatRealtimeUpdate {
    data class Snapshot(val messages: List<ChatMessage>) : ChatRealtimeUpdate
    data class LiveEvent(val event: MessageRealtimeEvent) : ChatRealtimeUpdate
}
