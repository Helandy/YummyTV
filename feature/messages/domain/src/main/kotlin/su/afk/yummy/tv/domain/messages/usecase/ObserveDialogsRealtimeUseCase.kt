package su.afk.yummy.tv.domain.messages.usecase

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent
import su.afk.yummy.tv.domain.messages.repository.MessagesRealtimeRepository
import javax.inject.Inject

/** Подписывается на real-time события всех личных диалогов пользователя. */
class ObserveDialogsRealtimeUseCase @Inject constructor(
    private val repository: MessagesRealtimeRepository,
) {
    operator fun invoke(): Flow<MessageRealtimeEvent> = repository.observeAllDialogEvents()
}
