package su.afk.yummy.tv.feature.catalog.ui.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopListRowCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.catalog_clear_history
import su.afk.yummy.tv.core.designsystem.desktop.catalog_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_random
import su.afk.yummy.tv.core.designsystem.desktop.catalog_reset_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_asc
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_desc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_find_similar
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_search
import su.afk.yummy.tv.core.designsystem.desktop.visit_catalog
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.ui.desktop.utils.labelRes
import su.afk.yummy.tv.feature.catalog.ui.desktop.utils.testTagName
import su.afk.yummy.tv.feature.catalog.ui.desktop.view.CatalogFilterPanel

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
    val appendState = pagingItems.loadState.append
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

    val detailsLabel = stringResource(Res.string.desktop_details)
    val findSimilarLabel = stringResource(Res.string.desktop_find_similar)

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
            // TV-стиль: единая верхняя строка — поиск + Фильтры + Случайное + Обновить
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { onEvent(CatalogState.Event.QueryChanged(it)) },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocus)
                        .onPreviewKeyEvent { event ->
                            if (event.key == Key.Enter && event.type == KeyEventType.KeyDown) {
                                onEvent(CatalogState.Event.SearchSubmitted)
                                true
                            } else {
                                false
                            }
                        }
                        .testTag("search"),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.desktop_search),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = DesktopIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    },
                    trailingIcon = if (state.query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onEvent(CatalogState.Event.QueryChanged("")) }) {
                                Icon(
                                    imageVector = DesktopIcons.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    ),
                )

                DesktopSquareIconButton(
                    icon = DesktopIcons.Sliders,
                    contentDescription = stringResource(Res.string.catalog_filters),
                    selected = state.isFilterPanelOpen || state.filters.activeCount > 0,
                    badgeCount = state.filters.activeCount,
                    onClick = {
                        if (state.isFilterPanelOpen) {
                            onEvent(CatalogState.Event.CloseFilters)
                        } else {
                            onEvent(CatalogState.Event.OpenFilters)
                        }
                    },
                    size = 52.dp,
                    modifier = Modifier.testTag("catalogFilters"),
                )

                DesktopSquareIconButton(
                    icon = DesktopIcons.Dice,
                    contentDescription = stringResource(Res.string.catalog_random),
                    enabled = !state.isRandomAnimeLoading,
                    onClick = { onEvent(CatalogState.Event.RandomAnimeSelected) },
                    size = 52.dp,
                    modifier = Modifier.testTag("catalogRandom"),
                )

                DesktopSquareIconButton(
                    icon = DesktopIcons.Refresh,
                    contentDescription = stringResource(Res.string.visit_catalog),
                    enabled = !isLoading,
                    onClick = {
                        onEvent(CatalogState.Event.PullRefreshed)
                        pagingItems.refresh()
                    },
                    size = 52.dp,
                    modifier = Modifier.testTag("catalogRefresh"),
                )
            }

            // Компактная полоса сортировки (одна строка, без нагромождения Material FilterChip)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchSort.options.forEach { sort ->
                    DesktopFilterPill(
                        text = stringResource(sort.labelRes()),
                        selected = state.filters.sort == sort,
                        onClick = {
                            onEvent(CatalogState.Event.SortSelected(sort))
                            onEvent(CatalogState.Event.ApplyFilters)
                        },
                        modifier = Modifier.testTag(sort.testTagName()),
                    )
                }
                DesktopFilterPill(
                    text = stringResource(
                        if (state.filters.sortForward) Res.string.catalog_sort_asc else Res.string.catalog_sort_desc,
                    ),
                    selected = !state.filters.sortForward,
                    onClick = {
                        onEvent(CatalogState.Event.SortDirectionToggled)
                        onEvent(CatalogState.Event.ApplyFilters)
                    },
                    modifier = Modifier.testTag("catalogSortDirection"),
                )
                if (state.filters.activeCount > 0) {
                    TextButton(
                        onClick = { onEvent(CatalogState.Event.ResetFilters) },
                        modifier = Modifier.testTag("catalogReset"),
                    ) {
                        Text(
                            text = stringResource(Res.string.catalog_reset_filters),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = state.isFilterPanelOpen) {
                CatalogFilterPanel(state = state, onEvent = onEvent)
            }

            if (state.query.isBlank() && state.searchHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.searchHistory.forEach { entry ->
                        DesktopTonalPill(
                            text = entry,
                            icon = DesktopIcons.History,
                            onClick = { onEvent(CatalogState.Event.SearchHistorySelected(entry)) },
                            height = 32.dp,
                        )
                    }
                    TextButton(
                        onClick = { onEvent(CatalogState.Event.SearchHistoryCleared) },
                        modifier = Modifier.testTag("catalogClearHistory"),
                    ) {
                        Text(
                            text = stringResource(Res.string.catalog_clear_history),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = if (state.titleCardLayout == TitleCardLayout.ROW) {
                    GridCells.Fixed(1)
                } else {
                    GridCells.Adaptive(cardSize.dp)
                },
                state = grid,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(
                    count = pagingItems.itemCount,
                    key = { index -> pagingItems.peek(index)?.id ?: "idx_$index" },
                ) { index ->
                    val item = pagingItems[index] ?: return@items
                    val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                    val yearStr = if (state.showTitleYear) item.year?.toString().orEmpty() else ""
                    ContextMenuArea(items = {
                        listOf(
                            ContextMenuItem(detailsLabel) {
                                onEvent(CatalogState.Event.ItemSelected(item.id, item.title))
                            },
                            ContextMenuItem(findSimilarLabel) {
                                onEvent(CatalogState.Event.ExternalSearchSubmitted(item.title))
                            },
                        )
                    }) {
                        if (state.titleCardLayout == TitleCardLayout.ROW) {
                            DesktopListRowCard(
                                title = item.title,
                                posterUrl = posterUrl,
                                year = yearStr,
                                rating = item.rating,
                                onClick = { onEvent(CatalogState.Event.ItemSelected(item.id, item.title)) },
                                modifier = Modifier.testTag("title_${item.id}"),
                            )
                        } else {
                            DesktopPosterCard(
                                title = item.title,
                                posterUrl = posterUrl,
                                year = yearStr,
                                rating = item.rating,
                                type = null,
                                episodesLabel = null,
                                onClick = { onEvent(CatalogState.Event.ItemSelected(item.id, item.title)) },
                                modifier = Modifier.testTag("title_${item.id}"),
                            )
                        }
                    }
                }

                when (appendState) {
                    is LoadState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp,
                            )
                        }
                    }

                    is LoadState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        ) {
                            Text(
                                text = stringResource(Res.string.desktop_error),
                                color = MaterialTheme.colorScheme.error,
                            )
                            DesktopPrimaryPill(
                                text = stringResource(Res.string.desktop_retry),
                                onClick = { pagingItems.retry() },
                                height = 36.dp,
                                modifier = Modifier.testTag("retry"),
                            )
                        }
                    }

                    else -> Unit
                }

                if (pagingItems.itemCount == 0 && refreshState is LoadState.NotLoading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(Res.string.desktop_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(grid),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
