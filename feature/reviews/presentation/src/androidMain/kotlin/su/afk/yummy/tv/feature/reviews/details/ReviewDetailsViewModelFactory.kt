package su.afk.yummy.tv.feature.reviews.details

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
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
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.reviews_auth_required
import su.afk.yummy.tv.feature.reviews.resources.reviews_delete_error
import su.afk.yummy.tv.feature.reviews.resources.reviews_vote_error
internal fun createAndroidReviewDetailsViewModel(
    reviewId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    accountNavigator: IAccountNavigator,
    commentsNavigator: ICommentsNavigator,
    detailsNavigator: IDetailsNavigator,
    getReviewDetails: GetReviewDetailsUseCase,
    voteReview: VoteReviewUseCase,
    deleteReview: DeleteReviewUseCase,
    strings: StringProvider,
    pendingMutationQueue: PendingMutationQueue,
    settingsStore: YaniAccountSettingsStore,
): ReviewDetailsViewModel = ReviewDetailsViewModel(
    reviewId = reviewId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = nav::back,
    openAuthor = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
    openComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.REVIEW, reviewId, it)) },
    openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    getReviewDetails = getReviewDetails,
    voteReview = voteReview,
    deleteReview = deleteReview,
    authRequired = { runBlocking { getString(Res.string.reviews_auth_required) } },
    voteError = { runBlocking { getString(Res.string.reviews_vote_error) } },
    deleteError = { runBlocking { getString(Res.string.reviews_delete_error) } },
    pendingMutationQueue = pendingMutationQueue,
    userIds = settingsStore.yaniUserId,
)
