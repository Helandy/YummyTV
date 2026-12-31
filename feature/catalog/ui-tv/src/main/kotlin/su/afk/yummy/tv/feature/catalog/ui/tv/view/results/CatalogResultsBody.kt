package su.afk.yummy.tv.feature.catalog.ui.tv.view.results

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.motion.rememberStateChangeFade
import su.afk.yummy.tv.core.designsystem.motion.stateChangeFade
import su.afk.yummy.tv.core.designsystem.skeleton.TvPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.skeleton.TvTitleRowListSkeleton
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchFilters
import su.afk.yummy.tv.domain.catalog.model.SearchItem
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_empty
import su.afk.yummy.tv.feature.catalog.ui.tv.view.CatalogResultsGrid
import su.afk.yummy.tv.feature.catalog.ui.tv.view.FilterPanel
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Composable
internal fun CatalogResultsBody(
    results: LazyPagingItems<SearchItem>,
    isFilterPanelOpen: Boolean,
    isLoading: Boolean,
    isSearchPending: Boolean,
    hasActiveSearch: Boolean,
    initialError: String?,
    showTitleYear: Boolean,
    isRowLayout: Boolean,
    draftFilters: SearchFilters,
    filterOptions: SearchFilterOptions,
    isLoadingFilterOptions: Boolean,
    gridState: LazyGridState,
    gridFocusRequester: FocusRequester,
    focusRequesters: List<FocusRequester>,
    mainMenuFocusRequester: FocusRequester?,
    filterPanelInitialFocusRequester: FocusRequester,
    retryFocusRequester: FocusRequester,
    gridFallbackFocusRequester: FocusRequester,
    gridHasFocus: Boolean,
    isRestoringFocus: Boolean,
    onGridHasFocusChanged: (Boolean) -> Unit,
    onLastFocusedIndexChanged: (Int) -> Unit,
    onRestoreGridFocus: () -> Unit,
    onRetry: () -> Unit,
    onItemSelected: (SearchItem) -> Unit,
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
) {
    val itemCount = results.itemCount
    val resultsFade = rememberStateChangeFade(!isFilterPanelOpen && itemCount > 0)

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isFilterPanelOpen -> FilterPanel(
                draftFilters = draftFilters,
                filterOptions = filterOptions,
                isLoadingFilterOptions = isLoadingFilterOptions,
                initialFocusRequester = filterPanelInitialFocusRequester,
                onClose = onCloseFilters,
                onApply = onApplyFilters,
                onReset = onResetFilters,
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
                modifier = Modifier.align(Alignment.TopCenter),
            )

            itemCount == 0 && (isLoading || isSearchPending) ->
                if (isRowLayout) TvTitleRowListSkeleton() else TvPosterGridSkeleton()

            initialError != null -> TvStateMessage(
                title = initialError,
                icon = Icons.Filled.Warning,
                retryLabel = androidStringResource(CoreR.string.common_retry),
                onRetry = onRetry,
                retryFocusRequester = retryFocusRequester,
                fillMaxSize = false,
                modifier = Modifier.align(Alignment.Center),
            )

            itemCount == 0 && hasActiveSearch -> TvStateMessage(
                title = stringResource(Res.string.search_empty),
                icon = Icons.Filled.Search,
                modifier = Modifier.align(Alignment.Center),
            )

            else -> CatalogResultsGrid(
                results = results,
                isLoading = results.loadState.append is LoadState.Loading,
                gridState = gridState,
                gridFocusRequester = gridFocusRequester,
                focusRequesters = focusRequesters,
                mainMenuFocusRequester = mainMenuFocusRequester,
                onLastFocusedIndexChanged = onLastFocusedIndexChanged,
                gridHasFocus = gridHasFocus,
                onGridHasFocusChanged = onGridHasFocusChanged,
                isRestoringFocus = isRestoringFocus,
                onRestoreGridFocus = onRestoreGridFocus,
                gridFallbackFocusRequester = gridFallbackFocusRequester,
                onItemSelected = onItemSelected,
                showTitleYear = showTitleYear,
                isRowLayout = isRowLayout,
                modifier = Modifier.stateChangeFade(resultsFade),
            )
        }
    }
}
