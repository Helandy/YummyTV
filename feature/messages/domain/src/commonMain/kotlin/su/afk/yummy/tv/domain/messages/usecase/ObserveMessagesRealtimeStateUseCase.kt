package su.afk.yummy.tv.domain.messages.usecase

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.repository.MessagesRealtimeRepository

/** Наблюдает за состоянием real-time подключения сообщений для управления fallback-поллингом. */
class ObserveMessagesRealtimeStateUseCase(
    private val repository: MessagesRealtimeRepository,
) {
    operator fun invoke(): StateFlow<MessageRealtimeConnectionState> = repository.connectionState
}
