package su.afk.yummy.tv.domain.messages.usecase

import su.afk.yummy.tv.domain.messages.repository.MessagesRepository

/** Загружает страницу сообщений диалога с выбранным пользователем. */
class GetMessagesUseCase(private val repository: MessagesRepository) {
    suspend operator fun invoke(
        userId: Int,
        limit: Int,
        startFrom: Int = 0,
    ) = repository.messages(userId, limit, startFrom)
}
