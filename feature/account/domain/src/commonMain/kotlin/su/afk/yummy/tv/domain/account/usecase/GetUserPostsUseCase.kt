package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository

/** Загружает страницу постов выбранного пользователя. */
class GetUserPostsUseCase(private val repository: UserProfileContentRepository) {
    suspend operator fun invoke(
        userId: Int,
        limit: Int,
        offset: Int,
    ) = repository.getPosts(userId, limit, offset)
}
