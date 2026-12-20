package su.afk.yummy.tv.feature.comments.desktop.navigator

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_comments
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.scene.dialogWindow
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.comments.IDesktopCommentsEntry
import su.afk.yummy.tv.feature.comments.desktop.CommentsDesktopScreen
import su.afk.yummy.tv.feature.comments.navigator.CommentsDestination

class CommentsDesktopNavRegistrar : IDesktopCommentsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommentsDestination>(metadata = dialogWindow()) { dest ->
                val targetType = CommentTargetType.valueOf(dest.targetType)
                val vm = appViewModel<CommentsViewModel, CommentsViewModel.Factory>(
                    key = "comments-${targetType.apiValue}-${dest.targetId}",
                    creationCallback = {
                        it.create(targetType, dest.targetId, dest.totalCount, dest.showDetailsAction)
                    },
                )
                val state by vm.state.collectAsState()
                DialogWindow(
                    onCloseRequest = nav::back,
                    state = rememberDialogState(width = 740.dp, height = 640.dp),
                    title = stringResource(Res.string.community_comments),
                ) {
                    Surface(Modifier.fillMaxSize()) {
                        CommentsDesktopScreen(
                            state = state,
                            effect = vm.effect,
                            onEvent = vm::setEvent,
                            onClose = nav::back,
                        )
                    }
                }
            }
        }
}
