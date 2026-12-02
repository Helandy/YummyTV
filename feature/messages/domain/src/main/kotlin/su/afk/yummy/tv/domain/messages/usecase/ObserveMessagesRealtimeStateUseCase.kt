package su.afk.yummy.tv.domain.messages.usecase

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.repository.MessagesRealtimeRepository
import javax.inject.Inject

/** Наблюдает за состоянием real-time подключения сообщений для управления fallback-поллингом. */
class ObserveMessagesRealtimeStateUseCase @Inject constructor(
    private val repository: MessagesRealtimeRepository,
) {
    operator fun invoke(): StateFlow<MessageRealtimeConnectionState> = repository.connectionState
}
