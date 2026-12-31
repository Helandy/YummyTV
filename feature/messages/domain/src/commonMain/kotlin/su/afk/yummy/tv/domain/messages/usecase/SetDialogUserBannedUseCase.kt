package su.afk.yummy.tv.domain.messages.usecase

import su.afk.yummy.tv.domain.messages.repository.MessagesRepository

/** Блокирует или разблокирует пользователя в диалоге. */
class SetDialogUserBannedUseCase(private val repository: MessagesRepository) {
    suspend operator fun invoke(
        userId: Int,
        banned: Boolean,
    ) = repository.setUserBanned(userId, banned)
}
