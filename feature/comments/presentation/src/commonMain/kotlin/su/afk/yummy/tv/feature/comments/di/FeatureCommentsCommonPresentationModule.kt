package su.afk.yummy.tv.feature.comments.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.comments.CommentsAnalytics
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.comments.handler.CommentsMutationHandler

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
        CommentsViewModel.Factory { targetType, targetId, initialTotalCount, showDetailsAction ->
            CommentsViewModel(
                targetType = targetType,
                targetId = targetId,
                initialTotalCount = initialTotalCount,
                showDetailsAction = showDetailsAction,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                detailsNavigator = get(),
                postsNavigator = get(),
                settingsStore = get(),
                getComments = get(),
                getCommentChildren = get(),
                mutationHandler = get(),
                analytics = get(),
                replaceDialog = replaceDialog,
            )
        }
    }
}
