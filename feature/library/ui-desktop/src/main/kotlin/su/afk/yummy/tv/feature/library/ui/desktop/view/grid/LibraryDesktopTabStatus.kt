package su.afk.yummy.tv.feature.library.ui.desktop.view.grid

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.domain.library.model.WatchHistoryEntry
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryTab

internal data class LibraryDesktopTabStatus(
    val isLoading: Boolean,
    val isEmpty: Boolean,
    val hasError: Boolean,
    val columns: GridCells,
)

internal fun resolveLibraryDesktopTabStatus(
    state: LibraryState.State,
    selectedTab: LibraryTab,
    listItems: List<LibraryItem>,
    historyPaging: LazyPagingItems<WatchHistoryEntry>?,
    cardSize: Int,
): LibraryDesktopTabStatus {
    val isLoading = isLibraryDesktopTabLoading(state, selectedTab, listItems, historyPaging)
    val isEmpty = isLibraryDesktopTabEmpty(state, selectedTab, listItems, historyPaging, isLoading)
    val hasError = hasLibraryDesktopTabError(state, selectedTab, listItems, historyPaging)
    val columns = resolveLibraryDesktopColumns(selectedTab, state.continueWatchingCardSize, cardSize)
    return LibraryDesktopTabStatus(isLoading, isEmpty, hasError, columns)
}

private fun isLibraryDesktopTabLoading(
    state: LibraryState.State,
    selectedTab: LibraryTab,
    listItems: List<LibraryItem>,
    historyPaging: LazyPagingItems<WatchHistoryEntry>?,
): Boolean = when (selectedTab) {
    LibraryTab.HISTORY ->
        state.isSignedIn &&
            historyPaging?.loadState?.refresh is LoadState.Loading &&
            historyPaging.itemCount == 0
    LibraryTab.CONTINUE_WATCHING -> !state.isContinueWatchingLoaded && state.continueWatching.isEmpty()
    else -> (!state.isLibraryLoaded || state.isRemoteLoading) && listItems.isEmpty()
}

private fun isLibraryDesktopTabEmpty(
    state: LibraryState.State,
    selectedTab: LibraryTab,
    listItems: List<LibraryItem>,
    historyPaging: LazyPagingItems<WatchHistoryEntry>?,
    isLoading: Boolean,
): Boolean = when (selectedTab) {
    LibraryTab.HISTORY ->
        !state.isSignedIn ||
            (
                !isLoading && (historyPaging?.itemCount ?: 0) == 0 &&
                    historyPaging?.loadState?.refresh !is LoadState.Error
                )
    LibraryTab.CONTINUE_WATCHING -> !isLoading && state.continueWatching.isEmpty()
    else -> !isLoading && listItems.isEmpty() && state.remoteError == null
}

private fun hasLibraryDesktopTabError(
    state: LibraryState.State,
    selectedTab: LibraryTab,
    listItems: List<LibraryItem>,
    historyPaging: LazyPagingItems<WatchHistoryEntry>?,
): Boolean = when (selectedTab) {
    LibraryTab.HISTORY ->
        state.isSignedIn &&
            historyPaging?.loadState?.refresh is LoadState.Error &&
            historyPaging.itemCount == 0
    LibraryTab.CONTINUE_WATCHING -> false
    else -> state.remoteError != null && listItems.isEmpty()
}

private fun resolveLibraryDesktopColumns(
    selectedTab: LibraryTab,
    continueWatchingCardSize: LibraryContinueWatchingCardSize,
    cardSize: Int,
): GridCells {
    val isWideCardTab = selectedTab == LibraryTab.CONTINUE_WATCHING || selectedTab == LibraryTab.HISTORY
    if (!isWideCardTab) return GridCells.Adaptive(cardSize.dp)
    val baseWidth = when (continueWatchingCardSize) {
        LibraryContinueWatchingCardSize.COMPACT -> 290
        LibraryContinueWatchingCardSize.LARGE -> 400
        LibraryContinueWatchingCardSize.STANDARD -> 340
    }
    return GridCells.Adaptive(baseWidth.dp)
}
