package su.afk.yummy.tv.feature.library.ui.tv.view.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryRemoveTarget
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_tv_card_open
import su.afk.yummy.tv.feature.library.ui.tv.model.LibraryTvCardActions
import su.afk.yummy.tv.feature.library.ui.tv.model.LibraryTvChoice
import su.afk.yummy.tv.feature.library.ui.tv.model.PendingLibraryTvRemoval
import su.afk.yummy.tv.feature.library.ui.tv.utils.focusStateKey
import su.afk.yummy.tv.feature.library.ui.tv.view.ContinueWatchingGrid
import su.afk.yummy.tv.feature.library.ui.tv.view.LibraryGrid
import su.afk.yummy.tv.feature.library.ui.tv.view.LibraryTvChoiceOverlay
import su.afk.yummy.tv.feature.library.ui.tv.view.LibraryTvRemoveConfirmDialog
import su.afk.yummy.tv.feature.library.utils.isLocalLoading
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

private const val LibraryFocusSourceLocal = "local"

@Composable
internal fun LibraryTvTabContent(
    state: LibraryState.State,
    selectedTab: LibraryTab,
    gridFocusRequester: FocusRequester,
    selectedTabFocusRequester: FocusRequester,
    onRestoreGridFocusOnResume: () -> Unit,
    onCardActions: (LibraryTvCardActions) -> Unit,
    confirmRemoval: (String, () -> Unit) -> Unit,
    onEvent: (LibraryState.Event) -> Unit,
) {
    val isInitialLoading = state.isLocalLoading(selectedTab) ||
        (
            state.isRemoteLoading &&
                state.remoteError == null &&
                state.items.isEmpty() &&
                state.continueWatching.isEmpty()
            )
    if (isInitialLoading) {
        TvLoadingScreen()
        return
    }

    when (selectedTab) {
        LibraryTab.CONTINUE_WATCHING -> ContinueWatchingGrid(
            entries = state.continueWatching,
            launchingAnimeId = state.launchingContinueWatchingAnimeId,
            cardSize = state.continueWatchingCardSize,
            gridFocusRequester = gridFocusRequester,
            selectedTabFocusRequester = selectedTabFocusRequester,
            focusStateKey = LibraryTab.CONTINUE_WATCHING.focusStateKey(LibraryFocusSourceLocal),
            onEntrySelected = {
                onRestoreGridFocusOnResume()
                onEvent(LibraryState.Event.ContinueWatchingSelected(it))
            },
            onDetailsSelected = {
                onRestoreGridFocusOnResume()
                onEvent(LibraryState.Event.ContinueWatchingDetailsSelected(it))
            },
            onRemoveWatchProgress = { onEvent(LibraryState.Event.RemoveWatchProgress(it)) },
            confirmRemoval = confirmRemoval,
        )

        // Не показывается на ТВ: выше вкладка подменяется на первую из tvTabs.
        LibraryTab.HISTORY -> Unit

        else -> {
            val removeTarget = if (selectedTab == LibraryTab.FAVORITES) {
                LibraryRemoveTarget.FAVORITE
            } else {
                LibraryRemoveTarget.LIST
            }
            LibraryGrid(
                tab = selectedTab,
                items = state.tabItems[selectedTab].orEmpty(),
                gridFocusRequester = gridFocusRequester,
                selectedTabFocusRequester = selectedTabFocusRequester,
                focusStateKey = selectedTab.focusStateKey(LibraryFocusSourceLocal),
                showTitleYear = state.showTitleYear,
                onAnimeSelected = { animeId, animeName ->
                    onRestoreGridFocusOnResume()
                    onEvent(LibraryState.Event.AnimeSelected(animeId, animeName))
                },
                onRemoveEntry = { onEvent(LibraryState.Event.RemoveEntry(it, removeTarget)) },
                onCardActions = onCardActions,
                confirmRemoval = confirmRemoval,
            )
        }
    }
}

@Composable
internal fun LibraryTvOverlaysHost(
    cardActions: LibraryTvCardActions?,
    pendingRemoval: PendingLibraryTvRemoval?,
    scope: CoroutineScope,
    onDismissCardActions: () -> Unit,
    onDismissPendingRemoval: () -> Unit,
) {
    cardActions?.let { actions ->
        val choices = listOf(
            LibraryTvChoice(
                label = stringResource(Res.string.library_tv_card_open),
                icon = Icons.Filled.PlayArrow,
            ),
            LibraryTvChoice(
                label = androidStringResource(CoreR.string.common_delete),
                icon = Icons.Filled.Delete,
                destructive = true,
            ),
        )
        LibraryTvChoiceOverlay(
            title = actions.title,
            choices = choices,
            onSelected = { index ->
                onDismissCardActions()
                // Действие — после закрытия окна, иначе фокус уходит в исчезающее окно.
                scope.launch {
                    withFrameNanos { }
                    if (index == 0) actions.open() else actions.remove()
                }
            },
            onDismiss = onDismissCardActions,
        )
    }

    pendingRemoval?.let { removal ->
        LibraryTvRemoveConfirmDialog(
            title = removal.title,
            listTitle = removal.listTitle,
            onConfirm = {
                onDismissPendingRemoval()
                // Перенос фокуса на соседнюю карточку — после закрытия окна диалога, иначе
                // запрос уходит в окно, которое вот-вот исчезнет.
                scope.launch {
                    withFrameNanos { }
                    removal.proceed()
                }
            },
            onDismiss = onDismissPendingRemoval,
        )
    }
}
