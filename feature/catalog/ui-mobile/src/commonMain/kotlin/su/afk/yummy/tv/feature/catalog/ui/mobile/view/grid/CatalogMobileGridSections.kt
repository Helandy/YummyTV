package su.afk.yummy.tv.feature.catalog.ui.mobile.view.grid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.ErrorBanner
import su.afk.yummy.tv.core.designsystem.components.OfflineBanner
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterCard
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterYear
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileTitleRowCard
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileSectionLoading
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.paging.safeItemKey
import su.afk.yummy.tv.core.designsystem.skeleton.MobilePosterCardSkeleton
import su.afk.yummy.tv.core.designsystem.skeleton.MobileTitleRowSkeleton
import su.afk.yummy.tv.core.designsystem.skeleton.rememberSkeletonShimmer
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.domain.catalog.model.SearchItem
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_empty
import su.afk.yummy.tv.feature.catalog.resources.search_mobile_reset_filters
import su.afk.yummy.tv.feature.catalog.resources.search_mobile_submit
import su.afk.yummy.tv.feature.catalog.resources.search_mobile_submit_with_filters
import su.afk.yummy.tv.feature.catalog.resources.search_placeholder
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.CATALOG_SKELETON_ITEMS
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.CatalogMobileClearButton
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.CatalogMobileFilterButton
import su.afk.yummy.tv.feature.catalog.ui.mobile.view.CatalogMobileSearchHistory
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

internal fun LazyGridScope.catalogMobileHeaderItems(
    state: CatalogState.State,
    isOffline: Boolean,
    isYaniMirrorActive: Boolean,
    queryFocusRequester: FocusRequester,
    keyboardController: SoftwareKeyboardController?,
    onEvent: (CatalogState.Event) -> Unit,
) {
    if (isOffline || isYaniMirrorActive) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "offline_banner") {
            OfflineBanner(isOffline = isOffline, horizontalPadding = 0.dp)
        }
    }
    item(span = { GridItemSpan(maxLineSpan) }, contentType = "query_field") {
        CatalogMobileQueryField(
            query = state.query,
            activeFiltersCount = state.filters.activeCount,
            queryFocusRequester = queryFocusRequester,
            keyboardController = keyboardController,
            onEvent = onEvent,
        )
    }
    item(span = { GridItemSpan(maxLineSpan) }, contentType = "submit_button") {
        Button(
            onClick = {
                keyboardController?.hide()
                onEvent(CatalogState.Event.SearchSubmitted)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (state.filters.activeCount > 0) {
                    stringResource(
                        Res.string.search_mobile_submit_with_filters,
                        state.filters.activeCount,
                    )
                } else {
                    stringResource(Res.string.search_mobile_submit)
                },
            )
        }
    }
    if (state.query.isEmpty() && state.searchHistory.isNotEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "search_history") {
            CatalogMobileSearchHistory(
                queries = state.searchHistory,
                onQuerySelected = {
                    keyboardController?.hide()
                    onEvent(CatalogState.Event.SearchHistorySelected(it))
                },
                onClear = { onEvent(CatalogState.Event.SearchHistoryCleared) },
            )
        }
    }
}

@Composable
private fun CatalogMobileQueryField(
    query: String,
    activeFiltersCount: Int,
    queryFocusRequester: FocusRequester,
    keyboardController: SoftwareKeyboardController?,
    onEvent: (CatalogState.Event) -> Unit,
) {
    OutlinedTextField(
        shape = MaterialTheme.shapes.large,
        value = query,
        onValueChange = { onEvent(CatalogState.Event.QueryChanged(it)) },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(queryFocusRequester),
        placeholder = { Text(stringResource(Res.string.search_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            keyboardController?.hide()
            onEvent(CatalogState.Event.SearchSubmitted)
        }),
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (query.isNotEmpty()) {
                    CatalogMobileClearButton(
                        onClick = { onEvent(CatalogState.Event.QueryChanged("")) },
                    )
                }
                CatalogMobileFilterButton(
                    activeCount = activeFiltersCount,
                    modifier = Modifier.padding(end = 6.dp),
                    onClick = {
                        keyboardController?.hide()
                        onEvent(CatalogState.Event.OpenFilters)
                    },
                )
            }
        },
    )
}

internal fun LazyGridScope.catalogMobileStatusItems(
    state: CatalogState.State,
    results: LazyPagingItems<SearchItem>,
    isRowLayout: Boolean,
    initialError: String?,
    onEvent: (CatalogState.Event) -> Unit,
) {
    val refreshState = results.loadState.refresh
    val appendState = results.loadState.append
    val hasActiveSearch = state.isSearchActive
    val isFirstPageLoading = state.isSearchPending ||
        (hasActiveSearch && refreshState is LoadState.Loading && results.itemCount == 0)

    // Лоадер внутри сетки: полноэкранный увёл бы поле поиска из-под пальца при наборе
    if (isFirstPageLoading && results.itemCount == 0) {
        items(count = CATALOG_SKELETON_ITEMS, contentType = { "poster_skeleton" }) {
            if (isRowLayout) {
                MobileTitleRowSkeleton(shimmer = rememberSkeletonShimmer())
            } else {
                MobilePosterCardSkeleton(
                    shimmer = rememberSkeletonShimmer(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else if (isFirstPageLoading) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "loading") {
            MobileSectionLoading()
        }
    }
    if (hasActiveSearch && refreshState is LoadState.NotLoading && results.itemCount == 0) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "empty_state") {
            val hasFilters = state.filters.activeCount > 0
            MobileMessage(
                title = stringResource(Res.string.search_empty),
                icon = Icons.Filled.SearchOff,
                actionLabel = stringResource(Res.string.search_mobile_reset_filters)
                    .takeIf { hasFilters },
                onAction = { onEvent(CatalogState.Event.ResetFilters) }.takeIf { hasFilters },
                fillMaxSize = false,
            )
        }
    }
    // Ошибка внутри сетки: экран корневой, строка поиска не должна пропадать
    if (initialError != null) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "refresh_error") {
            MobileMessage(
                title = initialError,
                actionLabel = stringResource(DesignSystemRes.string.common_retry),
                onAction = {
                    onEvent(CatalogState.Event.RetrySelected)
                    results.retry()
                },
                fillMaxSize = false,
            )
        }
    }
    val error = (appendState as? LoadState.Error)?.error
    if (error != null && results.itemCount > 0) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "append_error") {
            ErrorBanner(
                message = error.uiMessage(),
                onRetry = { results.retry() },
            )
        }
    }
}

internal fun LazyGridScope.catalogMobileResultItems(
    results: LazyPagingItems<SearchItem>,
    isRowLayout: Boolean,
    showTitleYear: Boolean,
    onEvent: (CatalogState.Event) -> Unit,
) {
    items(
        count = results.itemCount,
        key = results.safeItemKey("search") { it.id },
        contentType = { if (isRowLayout) "title_row" else "poster" },
    ) { index ->
        results.getOrNull(index)?.let { item ->
            if (isRowLayout) {
                MobileTitleRowCard(
                    title = item.title,
                    posterUrls = item.poster.posterUrls(),
                    description = item.description,
                    year = item.year,
                    rating = item.rating,
                    animeId = item.id,
                    onClick = { onEvent(CatalogState.Event.ItemSelected(item.id, item.title)) },
                )
            } else {
                MobilePosterCard(
                    title = item.title,
                    posterUrls = item.poster.posterUrls(),
                    animeId = item.id,
                    rating = item.rating,
                    posterOverlay = {
                        item.year?.takeIf { showTitleYear }?.let { MobilePosterYear(it) }
                    },
                    onClick = { onEvent(CatalogState.Event.ItemSelected(item.id, item.title)) },
                )
            }
        }
    }
    if (results.loadState.append is LoadState.Loading && results.itemCount > 0) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "append_loader") {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }
    }
}
