package su.afk.yummy.tv.domain.messages.usecase

import su.afk.yummy.tv.domain.messages.repository.MessagesRepository

/** Изменяет текст ранее отправленного сообщения. */
class EditMessageUseCase(private val repository: MessagesRepository) {
    suspend operator fun invoke(
        messageId: Int,
        text: String,
    ) = repository.editMessage(messageId, text)
}
