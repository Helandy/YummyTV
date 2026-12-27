package su.afk.yummy.tv.feature.reviews.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.domain.reviews.usecase.DeleteReviewUseCase
import su.afk.yummy.tv.domain.reviews.usecase.GetReviewDetailsUseCase
import su.afk.yummy.tv.domain.reviews.usecase.VoteReviewUseCase
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel

val desktopReviewDetailsPresentationModule = module {
    factory {
        ReviewDetailsViewModel.Factory { reviewId ->
            ReviewDetailsViewModel(
                reviewId = reviewId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                commentsNavigator = get(),
                detailsNavigator = get(),
                getReviewDetails = get<GetReviewDetailsUseCase>(),
                voteReview = get<VoteReviewUseCase>(),
                deleteReview = get<DeleteReviewUseCase>(),
                pendingMutationQueue = get<PendingMutationQueue>(),
                settingsStore = get(),
            )
        }
    }
}
