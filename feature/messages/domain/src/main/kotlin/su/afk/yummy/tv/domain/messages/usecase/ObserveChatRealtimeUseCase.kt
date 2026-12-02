package su.afk.yummy.tv.domain.messages.usecase

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent
import su.afk.yummy.tv.domain.messages.repository.MessagesRealtimeRepository
import javax.inject.Inject

/** Подписывается на real-time события конкретного диалога (или общего чата при `userId == 0`). */
class ObserveChatRealtimeUseCase @Inject constructor(
    private val repository: MessagesRealtimeRepository,
) {
    operator fun invoke(userId: Int): Flow<MessageRealtimeEvent> =
        repository.observeDialogEvents(userId)
}
