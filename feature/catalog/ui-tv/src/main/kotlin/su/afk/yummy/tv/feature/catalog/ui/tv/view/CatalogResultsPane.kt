package su.afk.yummy.tv.feature.catalog.ui.tv.view

import su.afk.yummy.tv.core.designsystem.motion.rememberStateChangeFade
import su.afk.yummy.tv.core.designsystem.motion.stateChangeFade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyGridKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester
import su.afk.yummy.tv.core.designsystem.skeleton.TvPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.skeleton.TvTitleRowListSkeleton
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchFilters
import su.afk.yummy.tv.domain.catalog.model.SearchItem
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_empty
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.focusStateKey
import su.afk.yummy.tv.core.designsystem.R as CoreR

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
    val appendState = results.loadState.append
    val itemCount = results.itemCount
    val snapshotItems = results.itemSnapshotList.items
    val hasActiveSearch = isSearchActive
    val isLoading = hasActiveSearch && refreshState is LoadState.Loading
    val itemIds = remember(snapshotItems) { snapshotItems.map { it.id } }
    val focusRequesters = remember(itemCount) { List(itemCount) { FocusRequester() } }
    val gridFocusRequester = remember { FocusRequester() }
    val searchFieldFocusRequester = remember { FocusRequester() }
    val filterButtonFocusRequester = remember { FocusRequester() }
    val randomButtonFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current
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

    fun restoreTargetIndex(): Int {
        if (itemCount == 0) return 0
        return focusRestoreState.targetIndex(itemIds)?.coerceIn(0, itemCount - 1) ?: 0
    }

    fun gridFallbackFocusRequester(): FocusRequester =
        focusRequesters.getOrNull(restoreTargetIndex()) ?: searchFieldFocusRequester

    fun requestResultFocus(
        index: Int,
        fallbackFocusRequester: FocusRequester? = null,
    ) {
        if (itemCount == 0) return
        val target = index.coerceIn(0, itemCount - 1)
        rememberFocusedItem(target)
        isRestoringFocus = true
        restoreFocusJob = launchTvLazyGridKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = itemIds,
            gridState = gridState,
            itemFocusRequesters = itemFocusRequesters,
            fallbackFocusRequester = fallbackFocusRequester ?: gridFallbackFocusRequester(),
            fallbackIndex = target,
            onRestoreFinished = {
                isRestoringFocus = false
            },
        )
    }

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

    DisposableEffect(preferredContentFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(preferredContentFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }

    DisposableEffect(Unit) {
        onDispose { restoreFocusJob?.cancel() }
    }

    LaunchedEffect(isSearchFocusRequested) {
        if (!isSearchFocusRequested) return@LaunchedEffect
        // Запрос важнее восстановления фокуса на карточке, оставшейся от прошлого поиска.
        restoreFocusJob?.cancel()
        isRestoringFocus = false
        gridState.scrollToItem(0)
        // Скаффолд при входе фокуса в контент возвращает его на прошлую карточку уже после первой
        // попытки, поэтому повторяем, пока поле не удержит фокус.
        var attempts = 0
        while (!searchFieldFocused && attempts < SearchFocusMaxAttempts) {
            requestFocusUntilTimeout(searchFieldFocusRequester)
            delay(SearchFocusSettleMillis)
            attempts++
        }
        onSearchFocusHandled()
    }

    LaunchedEffect(restoreFilterButtonFocusToken, isFilterPanelOpen) {
        if (restoreFilterButtonFocusToken <= 0 || isFilterPanelOpen) return@LaunchedEffect
        if (requestFocusUntilTimeout(filterButtonFocusRequester)) {
            restoreFilterButtonFocusToken = 0
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        CatalogTvHeaderRow(
            query = query,
            filters = filters,
            searchFieldFocusRequester = searchFieldFocusRequester,
            filterButtonFocusRequester = filterButtonFocusRequester,
            randomButtonFocusRequester = randomButtonFocusRequester,
            mainMenuFocusRequester = mainMenuFocusRequester,
            downFocusRequester = if (itemCount > 0 && !isFilterPanelOpen) gridFocusRequester else FocusRequester.Default,
            onSearchFieldFocusChanged = { searchFieldFocused = it },
            onQueryChanged = onQueryChanged,
            onSearchSubmitted = onSearchSubmitted,
            onOpenFilters = onOpenFilters,
            isRandomAnimeLoading = isRandomAnimeLoading,
            onRandomAnimeSelected = onRandomAnimeSelected,
        )

        val resultsFade = rememberStateChangeFade(!isFilterPanelOpen && itemCount > 0)
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                isFilterPanelOpen -> FilterPanel(
                    draftFilters = draftFilters,
                    filterOptions = filterOptions,
                    isLoadingFilterOptions = isLoadingFilterOptions,
                    initialFocusRequester = filterPanelInitialFocusRequester,
                    onClose = {
                        runCatching { filterButtonFocusRequester.requestFocus() }
                        restoreFilterButtonFocusToken += 1
                        onCloseFilters()
                    },
                    onApply = {
                        runCatching { filterButtonFocusRequester.requestFocus() }
                        restoreFilterButtonFocusToken += 1
                        onApplyFilters()
                    },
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
                initialError != null -> SearchErrorMessage(
                    message = initialError,
                    retryFocusRequester = retryFocusRequester,
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center),
                )

                itemCount == 0 && hasActiveSearch -> {
                    TvStateMessage(
                        title = stringResource(Res.string.search_empty),
                        icon = Icons.Filled.Search,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                else -> {
                    CatalogResultsGrid(
                        results = results,
                        isLoading = appendState is LoadState.Loading,
                        gridState = gridState,
                        gridFocusRequester = gridFocusRequester,
                        focusRequesters = focusRequesters,
                        mainMenuFocusRequester = mainMenuFocusRequester,
                        onLastFocusedIndexChanged = ::rememberFocusedItem,
                        gridHasFocus = gridHasFocus,
                        onGridHasFocusChanged = { gridHasFocus = it },
                        isRestoringFocus = isRestoringFocus,
                        onRestoreGridFocus = {
                            requestResultFocus(
                                index = restoreTargetIndex(),
                                fallbackFocusRequester = gridFallbackFocusRequester(),
                            )
                        },
                        gridFallbackFocusRequester = gridFallbackFocusRequester(),
                        onItemSelected = onItemSelected,
                        showTitleYear = showTitleYear,
                        isRowLayout = isRowLayout,
                        modifier = Modifier.stateChangeFade(resultsFade),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchErrorMessage(
    message: String,
    retryFocusRequester: FocusRequester,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TvStateMessage(
        title = message,
        icon = Icons.Filled.Warning,
        retryLabel = androidStringResource(CoreR.string.common_retry),
        onRetry = onRetry,
        retryFocusRequester = retryFocusRequester,
        fillMaxSize = false,
        modifier = modifier,
    )
}

private const val SearchFocusMaxAttempts = 10
private const val SearchFocusSettleMillis = 150L
