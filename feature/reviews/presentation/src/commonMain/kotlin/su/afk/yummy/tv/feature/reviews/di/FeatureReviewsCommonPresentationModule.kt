package su.afk.yummy.tv.feature.reviews.di

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.reviews_auth_required
import su.afk.yummy.tv.feature.reviews.resources.reviews_vote_error

val featureReviewsCommonPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val navigator = get<IReviewsNavigator>()
        val accountNavigator = get<IAccountNavigator>()
        val settingsStore = get<YaniAccountSettingsStore>()
        ReviewsListViewModel.Factory { animeId ->
            ReviewsListViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openReview = { nav.navigateDetail(navigator.details(it)) },
                openAuthor = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                getReviewFeed = get(),
                getAnimeReviews = get(),
                voteReview = get(),
                authRequired = { runBlocking { getString(Res.string.reviews_auth_required) } },
                voteError = { runBlocking { getString(Res.string.reviews_vote_error) } },
                pendingMutationQueue = get(),
                mutationNotifier = get(),
                userIds = settingsStore.yaniUserId,
            )
        }
    }
}
