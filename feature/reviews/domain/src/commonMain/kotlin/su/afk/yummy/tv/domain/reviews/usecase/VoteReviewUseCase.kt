package su.afk.yummy.tv.domain.reviews.usecase

import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.domain.reviews.repository.ReviewMutationRepository
import su.afk.yummy.tv.domain.reviews.repository.ReviewsRepository

/** Сохраняет реакцию на рецензию и уведомляет наблюдателей об изменении списка. */
class VoteReviewUseCase(
    private val repository: ReviewsRepository,
    private val mutationNotifier: ReviewMutationRepository,
) {
    suspend operator fun invoke(
        reviewId: Int,
        vote: ReviewVote,
    ) = repository.vote(reviewId, vote).also { mutationNotifier.notifyChanged() }
}
