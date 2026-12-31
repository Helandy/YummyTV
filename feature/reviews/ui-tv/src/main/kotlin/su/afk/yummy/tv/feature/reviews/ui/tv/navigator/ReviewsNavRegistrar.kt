package su.afk.yummy.tv.feature.reviews.ui.tv.navigator

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.reviews.ITvReviewsEntry
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.reviews.navigator.AnimeReviewsDestination
import su.afk.yummy.tv.feature.reviews.navigator.ReviewDetailsDestination
import su.afk.yummy.tv.feature.reviews.navigator.ReviewsDestination
import su.afk.yummy.tv.feature.reviews.ui.tv.details.ReviewDetailsTvScreen
import su.afk.yummy.tv.feature.reviews.ui.tv.list.ReviewsListTvScreen

class ReviewsNavRegistrar : ITvReviewsEntry {
    override fun register(
        builder: EntryProviderScope<NavKey>,
        nav: INavigationManager,
    ) = with(builder) {
        entry<ReviewsDestination> {
            val vm =
                appViewModel<ReviewsListViewModel, ReviewsListViewModel.Factory>(key = "tv-reviews-feed") {
                    it.create(null)
                }
            ScreenNavigator(vm) { state, effect, events ->
                ReviewsListTvScreen(state, effect, events)
            }
        }
        entry<AnimeReviewsDestination> { dest ->
            val vm =
                appViewModel<ReviewsListViewModel, ReviewsListViewModel.Factory>(key = "tv-reviews-${dest.animeId}") {
                    it.create(dest.animeId)
                }
            ScreenNavigator(vm) { state, effect, events ->
                ReviewsListTvScreen(
                    state,
                    effect,
                    events,
                )
            }
        }
        entry<ReviewDetailsDestination> { dest ->
            val vm =
                appViewModel<ReviewDetailsViewModel, ReviewDetailsViewModel.Factory>(
                    key = "tv-review-${dest.reviewId}",
                ) {
                    it.create(dest.reviewId)
                }
            ScreenNavigator(vm) { state, effect, events ->
                ReviewDetailsTvScreen(
                    state,
                    effect,
                    events,
                )
            }
        }
    }
}
