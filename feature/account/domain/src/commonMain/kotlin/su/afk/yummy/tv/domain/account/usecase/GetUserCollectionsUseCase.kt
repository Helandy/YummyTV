package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository

/** Загружает страницу коллекций выбранного пользователя. */
class GetUserCollectionsUseCase(private val repository: UserProfileContentRepository) {
    suspend operator fun invoke(
        userId: Int,
        limit: Int,
        offset: Int,
    ) = repository.getCollections(userId, limit, offset)
}
