package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.UserDirectoryRepository

/** Добавляет выбранного пользователя в друзья. */
class AddFriendUseCase(private val repository: UserDirectoryRepository) {
    suspend operator fun invoke(
        userId: Int,
        friendId: Int,
    ) = repository.addFriend(userId, friendId)
}
