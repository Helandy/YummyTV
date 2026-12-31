package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository

/** Загружает страницу друзей выбранного пользователя. */
class GetUserFriendsUseCase(private val repository: UserProfileContentRepository) {
    suspend operator fun invoke(
        userId: Int,
        limit: Int,
        offset: Int,
    ) = repository.getFriends(userId, limit, offset)
}
