package su.afk.yummy.tv.feature.reviews.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel

val featureReviewsCommonPresentationModule = module {
    factory {
        ReviewsListViewModel.Factory { animeId ->
            ReviewsListViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                reviewsNavigator = get(),
                accountNavigator = get(),
                getReviewFeed = get(),
                getAnimeReviews = get(),
                voteReview = get(),
                pendingMutationQueue = get(),
                mutationNotifier = get(),
                settingsStore = get(),
            )
        }
    }
}
