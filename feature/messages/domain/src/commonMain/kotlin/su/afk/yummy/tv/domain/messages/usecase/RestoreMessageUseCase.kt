package su.afk.yummy.tv.domain.messages.usecase

import su.afk.yummy.tv.domain.messages.repository.MessagesRepository

/** Восстанавливает ранее удалённое сообщение. */
class RestoreMessageUseCase(private val repository: MessagesRepository) {
    suspend operator fun invoke(messageId: Int) = repository.restoreMessage(messageId)
}
