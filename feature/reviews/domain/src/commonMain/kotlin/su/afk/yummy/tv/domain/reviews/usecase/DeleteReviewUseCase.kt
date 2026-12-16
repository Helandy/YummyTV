package su.afk.yummy.tv.domain.reviews.usecase

import su.afk.yummy.tv.domain.reviews.repository.ReviewMutationRepository
import su.afk.yummy.tv.domain.reviews.repository.ReviewsRepository

/** Удаляет выбранную рецензию и уведомляет наблюдателей об изменении списка. */
class DeleteReviewUseCase(
    private val repository: ReviewsRepository,
    private val mutationNotifier: ReviewMutationRepository,
) {
    suspend operator fun invoke(reviewId: Int) = repository.delete(reviewId).also { deleted ->
        if (deleted) mutationNotifier.notifyChanged()
    }
}
