package su.afk.yummy.tv.domain.reviews.usecase

import su.afk.yummy.tv.domain.reviews.model.ReviewSort
import su.afk.yummy.tv.domain.reviews.repository.ReviewsRepository

/** Загружает страницу рецензий выбранного аниме с указанной сортировкой. */
class GetAnimeReviewsUseCase(private val repository: ReviewsRepository) {
    suspend operator fun invoke(
        animeId: Int,
        sort: ReviewSort,
        limit: Int,
        offset: Int,
    ) = repository.getAnimeReviews(animeId, sort, limit, offset)
}
