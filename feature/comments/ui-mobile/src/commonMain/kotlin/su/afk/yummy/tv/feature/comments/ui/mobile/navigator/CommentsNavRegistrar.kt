package su.afk.yummy.tv.feature.comments.ui.mobile.navigator

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.comments.IMobileCommentsEntry
import su.afk.yummy.tv.feature.comments.navigator.CommentsDestination
import su.afk.yummy.tv.feature.comments.ui.mobile.CommentsMobileScreen

class CommentsNavRegistrar : IMobileCommentsEntry {
    override fun register(
        builder: EntryProviderScope<NavKey>,
        nav: INavigationManager,
    ) = with(builder) {
        entry<CommentsDestination> { dest ->
            val targetType = CommentTargetType.valueOf(dest.targetType)
            val viewModel = appViewModel<CommentsViewModel, CommentsViewModel.Factory>(
                key = "comments-${targetType.apiValue}-${dest.targetId}",
                creationCallback = { factory ->
                    factory.create(targetType, dest.targetId, dest.totalCount, dest.showDetailsAction)
                },
            )
            ScreenNavigator(viewModel) { state, effect, onEvent ->
                CommentsMobileScreen(state = state, effect = effect, onEvent = onEvent)
            }
        }
    }
}
