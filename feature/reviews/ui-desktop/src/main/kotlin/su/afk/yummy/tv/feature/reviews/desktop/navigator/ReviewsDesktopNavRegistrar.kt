package su.afk.yummy.tv.feature.reviews.desktop.navigator

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.scene.dialogWindow
import su.afk.yummy.tv.feature.reviews.IDesktopReviewsEntry
import su.afk.yummy.tv.feature.reviews.desktop.ReviewDetailsDesktopScreen
import su.afk.yummy.tv.feature.reviews.desktop.ReviewsDesktopScreen
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.reviews.navigator.AnimeReviewsDestination
import su.afk.yummy.tv.feature.reviews.navigator.ReviewDetailsDestination
import su.afk.yummy.tv.feature.reviews.navigator.ReviewsDestination

class ReviewsDesktopNavRegistrar : IDesktopReviewsEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<ReviewsDestination>(metadata = dialogWindow()) {
                ReviewsDialogEntry(animeId = null, onClose = nav::back)
            }
            entry<AnimeReviewsDestination>(metadata = dialogWindow()) { dest ->
                ReviewsDialogEntry(animeId = dest.animeId, onClose = nav::back)
            }
            entry<ReviewDetailsDestination> { dest ->
                val presenter = appViewModel<ReviewDetailsViewModel, ReviewDetailsViewModel.Factory>(
                    key = "review-${dest.reviewId}",
                    creationCallback = { it.create(dest.reviewId) },
                )
                val state by presenter.state.collectAsState()
                ReviewDetailsDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
        }
}

@Composable
private fun ReviewsDialogEntry(animeId: Int?, onClose: () -> Unit) {
    val vm = appViewModel<ReviewsListViewModel, ReviewsListViewModel.Factory>(
        key = "reviews-${animeId ?: "feed"}",
        creationCallback = { it.create(animeId) },
    )
    val state by vm.state.collectAsState()
    DialogWindow(
        onCloseRequest = onClose,
        state = rememberDialogState(width = 740.dp, height = 640.dp),
        title = stringResource(Res.string.community_reviews),
    ) {
        Surface(Modifier.fillMaxSize()) {
            ReviewsDesktopScreen(
                state = state,
                effect = vm.effect,
                onEvent = vm::setEvent,
                onClose = onClose,
            )
        }
    }
}
