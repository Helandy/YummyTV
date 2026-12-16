package su.afk.yummy.tv.feature.reviews.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel
import su.afk.yummy.tv.feature.reviews.details.createAndroidReviewDetailsViewModel
import su.afk.yummy.tv.feature.reviews.navigator.ReviewsNavigator

val featureReviewsPresentationModule = module {
    includes(featureReviewsCommonPresentationModule)
    factory {
        ReviewDetailsViewModel.Factory { reviewId ->
            createAndroidReviewDetailsViewModel(
                reviewId = reviewId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                commentsNavigator = get(),
                detailsNavigator = get(),
                getReviewDetails = get(),
                voteReview = get(),
                deleteReview = get(),
                strings = get(),
                pendingMutationQueue = get(),
                settingsStore = get(),
            )
        }
    }
    factory { ReviewsNavigator() }
    single<IReviewsNavigator> { get<ReviewsNavigator>() }
}
