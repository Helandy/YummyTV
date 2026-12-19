package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import org.jetbrains.compose.resources.stringResource
import org.koin.core.Koin
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_comments
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.comments.desktop.CommentsDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.image.DesktopImageSaver
import su.afk.yummy.tv.feature.main.desktop.view.ImageViewerDesktop
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel
import su.afk.yummy.tv.feature.reviews.desktop.ReviewsDesktopScreen
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel

@Composable
internal fun DesktopWindows(controller: DesktopAppController, koin: Koin) {
    controller.openImageDestination?.let { destination ->
        key(destination) {
            val saver = remember(koin) { koin.get<DesktopImageSaver>() }
            ImageViewerDesktop(destination, saver, onClose = controller::navigateBack)
        }
    }

    controller.openCommentsDestination?.let { destination ->
        key(destination, koin) {
            val vm = desktopViewModel {
                koin.get<CommentsViewModel.Factory>().create(
                    destination.targetType,
                    destination.targetId,
                    destination.totalCount,
                    destination.showDetailsAction,
                )
            }
            val state by vm.state.collectAsState()
            DialogWindow(
                onCloseRequest = controller::closeDiscussions,
                state = rememberDialogState(width = 740.dp, height = 640.dp),
                title = stringResource(Res.string.community_comments),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    CommentsDesktopScreen(
                        state = state,
                        effect = vm.effect,
                        onEvent = vm::setEvent,
                        onClose = controller::closeDiscussions,
                    )
                }
            }
        }
    }

    controller.openReviewsDestination?.let { destination ->
        key(destination, koin) {
            val vm = desktopViewModel {
                koin.get<ReviewsListViewModel.Factory>().create(destination.animeId)
            }
            val state by vm.state.collectAsState()
            DialogWindow(
                onCloseRequest = controller::closeDiscussions,
                state = rememberDialogState(width = 740.dp, height = 640.dp),
                title = stringResource(Res.string.community_reviews),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    ReviewsDesktopScreen(
                        state = state,
                        effect = vm.effect,
                        onEvent = vm::setEvent,
                        onClose = controller::closeDiscussions,
                    )
                }
            }
        }
    }
}
