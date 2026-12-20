package su.afk.yummy.tv.feature.comments.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.comments.CommentsAnalytics
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.comments.handler.CommentsMutationHandler
import su.afk.yummy.tv.feature.comments.model.CommentMessage
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_auth_required
import su.afk.yummy.tv.feature.comments.resources.comments_delete_error
import su.afk.yummy.tv.feature.comments.resources.comments_empty_text
import su.afk.yummy.tv.feature.comments.resources.comments_load_error
import su.afk.yummy.tv.feature.comments.resources.comments_permission_denied
import su.afk.yummy.tv.feature.comments.resources.comments_report_error
import su.afk.yummy.tv.feature.comments.resources.comments_report_sent
import su.afk.yummy.tv.feature.comments.resources.comments_vote_error
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator

val featureCommentsCommonPresentationModule = commentsPresentationModule(replaceDialog = false)

fun commentsPresentationModule(replaceDialog: Boolean) = module {
    factory { CommentsAnalytics(tracker = get()) }
    factory {
        CommentsMutationHandler(
            addComment = get(),
            updateComment = get(),
            deleteComment = get(),
            voteComment = get(),
            removeCommentVote = get(),
            reportComment = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val detailsNavigator = get<IDetailsNavigator>()
        val postsNavigator = get<IPostsNavigator>()
        val settingsStore = get<YaniAccountSettingsStore>()
        CommentsViewModel.Factory { targetType, targetId, initialTotalCount, showDetailsAction ->
            CommentsViewModel(
                targetType = targetType,
                targetId = targetId,
                initialTotalCount = initialTotalCount,
                showDetailsAction = showDetailsAction,
                errorHandler = get(),
                retryStorage = get(),
                back = nav::back,
                openAuthor = {
                    val profile = accountNavigator.getUserProfileDest(it)
                    if (replaceDialog) nav.replace(profile) else nav.navigate(profile)
                },
                openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                openPost = { nav.navigate(postsNavigator.details(it)) },
                userIds = settingsStore.yaniUserId,
                loadError = UiText.ComposeRes(Res.string.comments_load_error),
                message = { key ->
                    UiText.ComposeRes(
                        when (key) {
                            CommentMessage.AUTH_REQUIRED -> Res.string.comments_auth_required
                            CommentMessage.DELETE_ERROR -> Res.string.comments_delete_error
                            CommentMessage.EMPTY_TEXT -> Res.string.comments_empty_text
                            CommentMessage.PERMISSION_DENIED -> Res.string.comments_permission_denied
                            CommentMessage.REPORT_ERROR -> Res.string.comments_report_error
                            CommentMessage.REPORT_SENT -> Res.string.comments_report_sent
                            CommentMessage.VOTE_ERROR -> Res.string.comments_vote_error
                        },
                    )
                },
                getComments = get(),
                getCommentChildren = get(),
                mutationHandler = get(),
                analytics = get(),
            )
        }
    }
}
