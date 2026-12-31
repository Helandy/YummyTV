package su.afk.yummy.tv.domain.messages.usecase

import su.afk.yummy.tv.domain.messages.repository.MessagesRepository

/** Отправляет сообщение выбранному пользователю. */
class SendMessageUseCase(private val repository: MessagesRepository) {
    suspend operator fun invoke(
        userId: Int,
        text: String,
        answerMessageId: Int = 0,
    ) = repository.sendMessage(userId, text, answerMessageId)
}
