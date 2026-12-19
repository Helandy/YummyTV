package su.afk.yummy.tv.feature.reviews.di

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.reviews.usecase.DeleteReviewUseCase
import su.afk.yummy.tv.domain.reviews.usecase.GetReviewDetailsUseCase
import su.afk.yummy.tv.domain.reviews.usecase.VoteReviewUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.reviews_auth_required
import su.afk.yummy.tv.feature.reviews.resources.reviews_delete_error
import su.afk.yummy.tv.feature.reviews.resources.reviews_vote_error

val desktopReviewDetailsPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val accounts = get<IAccountNavigator>()
        val comments = get<ICommentsNavigator>()
        val details = get<IDetailsNavigator>()
        val settings = get<YaniAccountSettingsStore>()
        ReviewDetailsViewModel.Factory { reviewId ->
            ReviewDetailsViewModel(
                reviewId = reviewId,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openAuthor = { nav.navigate(accounts.getUserProfileDest(it)) },
                openComments = {
                    nav.navigate(comments.getCommentsDest(CommentTargetType.REVIEW, reviewId, it))
                },
                openAnime = { nav.navigate(details.getDetailsDest(it)) },
                getReviewDetails = get<GetReviewDetailsUseCase>(),
                voteReview = get<VoteReviewUseCase>(),
                deleteReview = get<DeleteReviewUseCase>(),
                authRequired = { runBlocking { getString(Res.string.reviews_auth_required) } },
                voteError = { runBlocking { getString(Res.string.reviews_vote_error) } },
                deleteError = { runBlocking { getString(Res.string.reviews_delete_error) } },
                pendingMutationQueue = get<PendingMutationQueue>(),
                userIds = settings.yaniUserId,
            )
        }
    }
}
