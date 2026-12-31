package su.afk.yummy.tv.feature.catalog.ui.mobile

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.RandomAnimeFloatingButton
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.locals.LocalIsOffline
import su.afk.yummy.tv.core.designsystem.locals.LocalYaniMirrorActive
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileBottomBarDefaults
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterGrid
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.navigator.CatalogDestination
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_random_anime
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.CatalogMobileFilterPanel
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.grid.catalogMobileHeaderItems
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.grid.catalogMobileResultItems
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.grid.catalogMobileStatusItems

/** Предел ожидания конца pull-to-refresh: индикатор не должен зависнуть при потерянной смене состояния. */
private const val PULL_REFRESH_TIMEOUT_MS = 15_000L

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CatalogMobileScreen(
    dest: CatalogDestination,
    state: CatalogState.State,
    effect: Flow<CatalogState.Effect>,
    onEvent: (CatalogState.Event) -> Unit,
) {
    LaunchedEffect(dest.initialQuery) {
        if (dest.initialQuery.isNotBlank()) {
            onEvent(CatalogState.Event.ExternalSearchSubmitted(dest.initialQuery))
        }
    }

    val results = state.results.collectAsLazyPagingItems()
    val refreshState = results.loadState.refresh
    val isRowLayout = state.titleCardLayout == TitleCardLayout.ROW
    val isOffline = LocalIsOffline.current
    val isYaniMirrorActive = LocalYaniMirrorActive.current
    val initialError = (refreshState as? LoadState.Error)
        ?.takeIf { results.itemCount == 0 }
        ?.error
        ?.uiMessage()
    val gridState = rememberLazyGridState()
    // Индикатор тянем только за свайп пользователя: фоновая загрузка первой страницы (поиск, фильтры) его не показывает.
    // Гасим на первом не-Loading после старта обновления; таймаут страхует от зависшего индикатора.
    var isPullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isPullRefreshing) {
        if (!isPullRefreshing) return@LaunchedEffect
        withTimeoutOrNull(PULL_REFRESH_TIMEOUT_MS) {
            snapshotFlow { results.loadState.refresh is LoadState.Loading }
                .dropWhile { !it }
                .first { !it }
        }
        isPullRefreshing = false
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    val queryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.isSearchFocusRequested) {
        if (!state.isSearchFocusRequested) return@LaunchedEffect
        gridState.scrollToItem(0)
        // Поле — первый элемент ленивой сетки: ждём кадр, пока оно встанет в композицию.
        withFrameNanos { }
        runCatching { queryFocusRequester.requestFocus() }
        keyboardController?.show()
        onEvent(CatalogState.Event.SearchFocusHandled)
    }

    BaseScreen(
        isScroll = false,
        floatingActionButtonEnd = {
            RandomAnimeFloatingButton(
                description = stringResource(Res.string.search_random_anime),
                isLoading = state.isRandomAnimeLoading,
                onClick = { onEvent(CatalogState.Event.RandomAnimeSelected) },
            )
        },
        floatingActionButtonBottomPadding = 8.dp,
    ) {
        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                isPullRefreshing = true
                onEvent(CatalogState.Event.PullRefreshed)
                results.refresh()
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            MobilePosterGrid(
                contentPadding = PaddingValues(bottom = MobileBottomBarDefaults.contentBottomPadding),
                modifier = Modifier.imePadding(),
                state = gridState,
                singleColumn = isRowLayout,
            ) {
                catalogMobileHeaderItems(
                    state = state,
                    isOffline = isOffline,
                    isYaniMirrorActive = isYaniMirrorActive,
                    queryFocusRequester = queryFocusRequester,
                    keyboardController = keyboardController,
                    onEvent = onEvent,
                )
                catalogMobileStatusItems(
                    state = state,
                    results = results,
                    isRowLayout = isRowLayout,
                    initialError = initialError,
                    onEvent = onEvent,
                )
                catalogMobileResultItems(
                    results = results,
                    isRowLayout = isRowLayout,
                    showTitleYear = state.showTitleYear,
                    onEvent = onEvent,
                )
            }
        }
    }

    if (state.isFilterPanelOpen) {
        CatalogMobileFilterPanel(
            draftFilters = state.draftFilters,
            filterOptions = state.filterOptions,
            isLoadingFilterOptions = state.isLoadingFilterOptions,
            onClose = { onEvent(CatalogState.Event.ApplyFilters) },
            onReset = { onEvent(CatalogState.Event.ResetDraftFilters) },
            onGenreToggled = { onEvent(CatalogState.Event.GenreToggled(it)) },
            onExcludedGenreToggled = { onEvent(CatalogState.Event.ExcludedGenreToggled(it)) },
            onTypeToggled = { onEvent(CatalogState.Event.TypeToggled(it)) },
            onStatusToggled = { onEvent(CatalogState.Event.StatusToggled(it)) },
            onSeasonToggled = { onEvent(CatalogState.Event.SeasonToggled(it)) },
            onAgeRatingToggled = { onEvent(CatalogState.Event.AgeRatingToggled(it)) },
            onFromYearChanged = { onEvent(CatalogState.Event.FromYearChanged(it)) },
            onToYearChanged = { onEvent(CatalogState.Event.ToYearChanged(it)) },
            onSortSelected = { onEvent(CatalogState.Event.SortSelected(it)) },
            onSortDirectionToggled = { onEvent(CatalogState.Event.SortDirectionToggled) },
        )
    }
}
