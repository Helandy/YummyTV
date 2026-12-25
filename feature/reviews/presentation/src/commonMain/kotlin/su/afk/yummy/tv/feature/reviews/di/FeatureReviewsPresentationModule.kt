package su.afk.yummy.tv.feature.reviews.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel
import su.afk.yummy.tv.feature.reviews.navigator.ReviewsNavigator
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.reviews_auth_required
import su.afk.yummy.tv.feature.reviews.resources.reviews_delete_error
import su.afk.yummy.tv.feature.reviews.resources.reviews_vote_error

val featureReviewsPresentationModule = module {
    includes(featureReviewsCommonPresentationModule)
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val commentsNavigator = get<ICommentsNavigator>()
        val detailsNavigator = get<IDetailsNavigator>()
        val settingsStore = get<YaniAccountSettingsStore>()
        ReviewDetailsViewModel.Factory { reviewId ->
            ReviewDetailsViewModel(
                reviewId = reviewId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openAuthor = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                openComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.REVIEW, reviewId, it)) },
                openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                getReviewDetails = get(),
                voteReview = get(),
                deleteReview = get(),
                authRequired = { UiText.ComposeRes(Res.string.reviews_auth_required) },
                voteError = { UiText.ComposeRes(Res.string.reviews_vote_error) },
                deleteError = { UiText.ComposeRes(Res.string.reviews_delete_error) },
                pendingMutationQueue = get(),
                userIds = settingsStore.yaniUserId,
            )
        }
    }
    factory { ReviewsNavigator() }
    single<IReviewsNavigator> { get<ReviewsNavigator>() }
}
