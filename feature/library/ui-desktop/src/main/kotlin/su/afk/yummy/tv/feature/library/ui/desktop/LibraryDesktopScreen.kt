package su.afk.yummy.tv.feature.library.ui.desktop

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_removed
import su.afk.yummy.tv.core.designsystem.desktop.library_failed
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.ui.desktop.view.bar.LibraryDesktopTopBar
import su.afk.yummy.tv.feature.library.ui.desktop.view.grid.LibraryDesktopEmptyContent
import su.afk.yummy.tv.feature.library.ui.desktop.view.grid.LibraryDesktopGridContent
import su.afk.yummy.tv.feature.library.ui.desktop.view.grid.LibraryDesktopRemovalDialog
import su.afk.yummy.tv.feature.library.ui.desktop.view.grid.resolveLibraryDesktopTabStatus

@Composable
fun LibraryDesktopScreen(
    state: LibraryState.State,
    effect: Flow<LibraryState.Effect>,
    onEvent: (LibraryState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    val gridState = rememberLazyGridState()
    val historyPaging = if (state.isSignedIn) state.watchHistory.collectAsLazyPagingItems() else null

    val removedMessage = stringResource(Res.string.desktop_library_removed)
    var notice by remember { mutableStateOf<Pair<Long, String>?>(null) }
    LaunchedEffect(effect, removedMessage) {
        var serial = 0L
        effect.collect { event ->
            val message = when (event) {
                LibraryState.Effect.ItemRemoved -> removedMessage
                is LibraryState.Effect.ShowToast -> event.message.effectText()
            }
            notice = ++serial to message
        }
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_000)
            notice = null
        }
    }

    val selectedTab = state.selectedTab
    val needsLogin = !state.isSignedIn && selectedTab != LibraryTab.CONTINUE_WATCHING
    var pendingRemoval by remember(selectedTab) { mutableStateOf<PendingLibraryRemoval?>(null) }
    val listItems = state.tabItems[selectedTab].orEmpty()
    val tabStatus = resolveLibraryDesktopTabStatus(
        state = state,
        selectedTab = selectedTab,
        listItems = listItems,
        historyPaging = historyPaging,
        cardSize = cardSize,
    )

    BaseDesktopScreen(
        isLoading = tabStatus.isLoading,
        isEmpty = tabStatus.isEmpty,
        error = if (tabStatus.hasError) stringResource(Res.string.library_failed) else null,
        onRetry = {
            if (selectedTab == LibraryTab.HISTORY) historyPaging?.retry()
            onEvent(LibraryState.Event.RetrySelected)
        },
        retryTag = "libraryRefresh",
        loadingContent = { DesktopPosterGridSkeleton(cardSize) },
        emptyContent = {
            LibraryDesktopEmptyContent(
                needsLogin = needsLogin,
                selectedTab = selectedTab,
                onEvent = onEvent,
            )
        },
        topBar = {
            LibraryDesktopTopBar(
                state = state,
                selectedTab = selectedTab,
                historyCount = historyPaging?.itemCount ?: 0,
                hasError = tabStatus.hasError,
                isLoading = tabStatus.isLoading,
                noticeText = notice?.second,
                onEvent = onEvent,
            )
        },
    ) {
        LibraryDesktopGridContent(
            state = state,
            selectedTab = selectedTab,
            listItems = listItems,
            historyPaging = historyPaging,
            columns = tabStatus.columns,
            gridState = gridState,
            onRequestRemoval = { pendingRemoval = it },
            onEvent = onEvent,
        )
    }

    pendingRemoval?.let { removal ->
        LibraryDesktopRemovalDialog(
            removal = removal,
            state = state,
            onDismiss = { pendingRemoval = null },
            onConfirm = onEvent,
        )
    }
}
