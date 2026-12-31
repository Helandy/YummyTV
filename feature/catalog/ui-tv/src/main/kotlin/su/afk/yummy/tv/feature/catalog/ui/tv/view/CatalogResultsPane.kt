package su.afk.yummy.tv.feature.catalog.ui.tv.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.Job
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyGridKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchFilters
import su.afk.yummy.tv.domain.catalog.model.SearchItem
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.focusStateKey
import su.afk.yummy.tv.feature.catalog.ui.tv.view.results.CatalogResultsBody
import su.afk.yummy.tv.feature.catalog.ui.tv.view.results.CatalogResultsFocusEffects

@Composable
internal fun CatalogResultsPane(
    query: String,
    results: LazyPagingItems<SearchItem>,
    filters: SearchFilters,
    isSearchActive: Boolean,
    showTitleYear: Boolean,
    isRowLayout: Boolean,
    isSearchPending: Boolean,
    draftFilters: SearchFilters,
    filterOptions: SearchFilterOptions,
    isFilterPanelOpen: Boolean,
    isLoadingFilterOptions: Boolean,
    isRandomAnimeLoading: Boolean,
    /** Из другой фичи попросили открыть поиск: поле запроса должно получить фокус. */
    isSearchFocusRequested: Boolean,
    onSearchFocusHandled: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onRandomAnimeSelected: () -> Unit,
    onRetry: () -> Unit,
    onItemSelected: (SearchItem) -> Unit,
    onOpenFilters: () -> Unit,
    onCloseFilters: () -> Unit,
    onApplyFilters: () -> Unit,
    onResetFilters: () -> Unit,
    onGenreToggled: (String) -> Unit,
    onExcludedGenreToggled: (String) -> Unit,
    onTypeToggled: (String) -> Unit,
    onStatusToggled: (String) -> Unit,
    onSeasonToggled: (String) -> Unit,
    onAgeRatingToggled: (Int) -> Unit,
    onFromYearChanged: (Int?) -> Unit,
    onToYearChanged: (Int?) -> Unit,
    onSortSelected: (SearchSort) -> Unit,
    onSortDirectionToggled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val refreshState = results.loadState.refresh
    val itemCount = results.itemCount
    val snapshotItems = results.itemSnapshotList.items
    val isLoading = isSearchActive && refreshState is LoadState.Loading
    val itemIds = remember(snapshotItems) { snapshotItems.map { it.id } }
    val focusRequesters = remember(itemCount) { List(itemCount) { FocusRequester() } }
    val gridFocusRequester = remember { FocusRequester() }
    val searchFieldFocusRequester = remember { FocusRequester() }
    val filterButtonFocusRequester = remember { FocusRequester() }
    val randomButtonFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val filterPanelInitialFocusRequester = remember { FocusRequester() }
    val focusStateKey = remember(query, filters) { "${query.trim()}|${filters.focusStateKey()}" }
    val focusRestoreState = rememberTvLazyFocusRestoreState<Int>(focusStateKey)
    val itemFocusRequesters = remember(itemIds, focusRequesters) {
        itemIds.zip(focusRequesters).toMap()
    }
    var gridHasFocus by remember { mutableStateOf(false) }
    var searchFieldFocused by remember { mutableStateOf(false) }
    var isRestoringFocus by remember { mutableStateOf(false) }
    var restoreFilterButtonFocusToken by rememberSaveable { mutableIntStateOf(0) }
    var restoreFocusJob by remember { mutableStateOf<Job?>(null) }

    fun rememberFocusedItem(index: Int) {
        itemIds.getOrNull(index)?.let { key ->
            focusRestoreState.onItemFocused(key, index)
        }
    }

    fun restoreTargetIndex(): Int =
        if (itemCount == 0) 0 else focusRestoreState.targetIndex(itemIds)?.coerceIn(0, itemCount - 1) ?: 0

    val gridFallbackFocusRequester = focusRequesters.getOrNull(restoreTargetIndex()) ?: searchFieldFocusRequester

    val preferredContentFocusRequester = when {
        isFilterPanelOpen -> filterPanelInitialFocusRequester
        isSearchFocusRequested -> searchFieldFocusRequester
        restoreFilterButtonFocusToken > 0 -> filterButtonFocusRequester
        refreshState is LoadState.Error && itemCount == 0 && !isLoading -> retryFocusRequester
        itemCount > 0 -> gridFocusRequester
        else -> searchFieldFocusRequester
    }
    val initialError = (refreshState as? LoadState.Error)
        ?.takeIf { itemCount == 0 }
        ?.error
        ?.uiMessage()

    CatalogResultsFocusEffects(
        preferredContentFocusRequester = preferredContentFocusRequester,
        isSearchFocusRequested = isSearchFocusRequested,
        isSearchFieldFocused = { searchFieldFocused },
        searchFieldFocusRequester = searchFieldFocusRequester,
        gridState = gridState,
        onCancelRestoreFocus = {
            restoreFocusJob?.cancel()
            isRestoringFocus = false
        },
        onSearchFocusHandled = onSearchFocusHandled,
        restoreFilterButtonFocusToken = restoreFilterButtonFocusToken,
        isFilterPanelOpen = isFilterPanelOpen,
        filterButtonFocusRequester = filterButtonFocusRequester,
        onFilterButtonFocusRestored = { restoreFilterButtonFocusToken = 0 },
    )

    Column(modifier = modifier.fillMaxSize()) {
        CatalogTvHeaderRow(
            query = query,
            filters = filters,
            searchFieldFocusRequester = searchFieldFocusRequester,
            filterButtonFocusRequester = filterButtonFocusRequester,
            randomButtonFocusRequester = randomButtonFocusRequester,
            mainMenuFocusRequester = mainMenuFocusRequester,
            downFocusRequester = if (itemCount > 0 && !isFilterPanelOpen) {
                gridFocusRequester
            } else {
                FocusRequester.Default
            },
            onSearchFieldFocusChanged = { searchFieldFocused = it },
            onQueryChanged = onQueryChanged,
            onSearchSubmitted = onSearchSubmitted,
            onOpenFilters = onOpenFilters,
            isRandomAnimeLoading = isRandomAnimeLoading,
            onRandomAnimeSelected = onRandomAnimeSelected,
        )

        CatalogResultsBody(
            results = results,
            isFilterPanelOpen = isFilterPanelOpen,
            isLoading = isLoading,
            isSearchPending = isSearchPending,
            hasActiveSearch = isSearchActive,
            initialError = initialError,
            showTitleYear = showTitleYear,
            isRowLayout = isRowLayout,
            draftFilters = draftFilters,
            filterOptions = filterOptions,
            isLoadingFilterOptions = isLoadingFilterOptions,
            gridState = gridState,
            gridFocusRequester = gridFocusRequester,
            focusRequesters = focusRequesters,
            mainMenuFocusRequester = mainMenuFocusRequester,
            filterPanelInitialFocusRequester = filterPanelInitialFocusRequester,
            retryFocusRequester = retryFocusRequester,
            gridFallbackFocusRequester = gridFallbackFocusRequester,
            gridHasFocus = gridHasFocus,
            isRestoringFocus = isRestoringFocus,
            onGridHasFocusChanged = { gridHasFocus = it },
            onLastFocusedIndexChanged = ::rememberFocusedItem,
            onRestoreGridFocus = {
                if (itemCount == 0) return@CatalogResultsBody
                val target = restoreTargetIndex()
                rememberFocusedItem(target)
                isRestoringFocus = true
                restoreFocusJob = launchTvLazyGridKeyFocusRestore(
                    previousJob = restoreFocusJob,
                    scope = scope,
                    restoreState = focusRestoreState,
                    keys = itemIds,
                    gridState = gridState,
                    itemFocusRequesters = itemFocusRequesters,
                    fallbackFocusRequester = gridFallbackFocusRequester,
                    fallbackIndex = target,
                    onRestoreFinished = { isRestoringFocus = false },
                )
            },
            onRetry = onRetry,
            onItemSelected = onItemSelected,
            onCloseFilters = {
                runCatching { filterButtonFocusRequester.requestFocus() }
                restoreFilterButtonFocusToken += 1
                onCloseFilters()
            },
            onApplyFilters = {
                runCatching { filterButtonFocusRequester.requestFocus() }
                restoreFilterButtonFocusToken += 1
                onApplyFilters()
            },
            onResetFilters = onResetFilters,
            onGenreToggled = onGenreToggled,
            onExcludedGenreToggled = onExcludedGenreToggled,
            onTypeToggled = onTypeToggled,
            onStatusToggled = onStatusToggled,
            onSeasonToggled = onSeasonToggled,
            onAgeRatingToggled = onAgeRatingToggled,
            onFromYearChanged = onFromYearChanged,
            onToYearChanged = onToYearChanged,
            onSortSelected = onSortSelected,
            onSortDirectionToggled = onSortDirectionToggled,
        )
    }
}
