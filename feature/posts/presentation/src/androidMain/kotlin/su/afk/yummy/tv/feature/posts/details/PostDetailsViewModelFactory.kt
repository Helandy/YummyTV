package su.afk.yummy.tv.feature.posts.details

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.domain.posts.model.PostDetails
import su.afk.yummy.tv.domain.posts.usecase.GetPostDetailsUseCase
import su.afk.yummy.tv.domain.posts.usecase.RemovePostVoteUseCase
import su.afk.yummy.tv.domain.posts.usecase.VotePostUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_auth_required
import su.afk.yummy.tv.feature.posts.resources.posts_vote_error
import su.afk.yummy.tv.feature.posts.utils.imageUrls

internal fun createAndroidPostDetailsViewModel(
    postId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    getPostDetails: GetPostDetailsUseCase,
    votePost: VotePostUseCase,
    removePostVote: RemovePostVoteUseCase,
    accountNavigator: IAccountNavigator,
    detailsNavigator: IDetailsNavigator,
    commentsNavigator: ICommentsNavigator,
    imageViewNavigator: IImageViewNavigator,
    strings: StringProvider,
    settingsStore: YaniAccountSettingsStore,
): PostDetailsViewModel = PostDetailsViewModel(
    postId = postId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = nav::back,
    getPostDetails = getPostDetails,
    votePost = votePost,
    removePostVote = removePostVote,
    openAuthor = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
    openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    openComments = { count ->
        nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.POST, postId, count))
    },
    imagesFor = PostDetails::imageUrls,
    showImage = { url, images, index ->
        nav.navigate(imageViewNavigator(imageUrl = url, imageUrls = images, selectedIndex = index))
    },
    authRequired = { runBlocking { getString(Res.string.posts_auth_required) } },
    voteError = { runBlocking { getString(Res.string.posts_vote_error) } },
    userIds = settingsStore.yaniUserId,
)
