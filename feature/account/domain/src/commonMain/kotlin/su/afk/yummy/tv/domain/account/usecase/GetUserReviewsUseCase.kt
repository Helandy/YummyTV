package su.afk.yummy.tv.domain.account.usecase

import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository

/** Загружает страницу рецензий выбранного пользователя. */
class GetUserReviewsUseCase(private val repository: UserProfileContentRepository) {
    suspend operator fun invoke(
        userId: Int,
        limit: Int,
        offset: Int,
    ) = repository.getReviews(userId, limit, offset)
}
