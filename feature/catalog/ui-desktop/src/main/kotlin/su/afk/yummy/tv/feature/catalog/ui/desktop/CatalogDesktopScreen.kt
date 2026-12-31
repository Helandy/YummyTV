package su.afk.yummy.tv.feature.catalog.ui.desktop

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.ui.desktop.view.bar.CatalogDesktopTopBar
import su.afk.yummy.tv.feature.catalog.ui.desktop.view.grid.CatalogDesktopResultsGrid

@Composable
fun CatalogDesktopScreen(
    state: CatalogState.State,
    effect: Flow<CatalogState.Effect>,
    onEvent: (CatalogState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    val grid = rememberLazyGridState()
    val pagingItems = state.results.collectAsLazyPagingItems()
    val refreshState = pagingItems.loadState.refresh
    val isLoading = (refreshState is LoadState.Loading && pagingItems.itemCount == 0) || state.isSearchPending
    val isError = (refreshState is LoadState.Error && pagingItems.itemCount == 0) || state.error != null
    val isEmpty = !isLoading && !isError && pagingItems.itemCount == 0

    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(state.isSearchFocusRequested) {
        if (state.isSearchFocusRequested) {
            searchFocus.requestFocus()
            onEvent(CatalogState.Event.SearchFocusHandled)
        }
    }

    BaseDesktopScreen(
        isLoading = isLoading,
        isEmpty = isEmpty,
        error = if (isError) stringResource(Res.string.desktop_error) else null,
        onRetry = {
            onEvent(CatalogState.Event.RetrySelected)
            pagingItems.retry()
        },
        retryTag = "retry",
        topBarSpacing = 14.dp,
        loadingContent = { DesktopPosterGridSkeleton(cardSize) },
        topBar = {
            CatalogDesktopTopBar(
                state = state,
                isLoading = isLoading,
                searchFocus = searchFocus,
                onRefresh = {
                    onEvent(CatalogState.Event.PullRefreshed)
                    pagingItems.refresh()
                },
                onEvent = onEvent,
            )
        },
    ) {
        CatalogDesktopResultsGrid(
            pagingItems = pagingItems,
            grid = grid,
            cardSize = cardSize,
            titleCardLayout = state.titleCardLayout,
            showTitleYear = state.showTitleYear,
            onEvent = onEvent,
        )
    }
}
