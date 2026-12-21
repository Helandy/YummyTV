package su.afk.yummy.tv.feature.catalog.ui.desktop

import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.Res as DRes
import su.afk.yummy.tv.core.designsystem.desktop.catalog_clear_history
import su.afk.yummy.tv.core.designsystem.desktop.catalog_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_random
import su.afk.yummy.tv.core.designsystem.desktop.catalog_reset_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_asc
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_desc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_catalog
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_find_similar
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_search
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
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.desktop_catalog),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onEvent(CatalogState.Event.PullRefreshed)
                        pagingItems.refresh()
                    }, enabled = !isLoading, modifier = Modifier.testTag("catalogRefresh")) {
                        Text(stringResource(DRes.string.visit_catalog))
                    }
                    OutlinedButton(
                        onClick = { onEvent(CatalogState.Event.RandomAnimeSelected) },
                        enabled = !state.isRandomAnimeLoading,
                        modifier = Modifier.testTag("catalogRandom"),
                    ) {
                        Text(stringResource(Res.string.catalog_random))
                    }
                    FilterChip(
                        selected = state.isFilterPanelOpen || state.filters.activeCount > 0,
                        onClick = {
                            if (state.isFilterPanelOpen) {
                                onEvent(CatalogState.Event.CloseFilters)
                            } else {
                                onEvent(CatalogState.Event.OpenFilters)
                            }
                        },
                        label = {
                            val badge = state.filters.activeCount
                            val label = stringResource(Res.string.catalog_filters)
                            Text(if (badge > 0) "$label ($badge)" else label)
                        },
                        modifier = Modifier.testTag("catalogFilters"),
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.filters.activeCount > 0) {
                    TextButton(
                        onClick = { onEvent(CatalogState.Event.ResetFilters) },
                        modifier = Modifier.testTag("catalogReset"),
                    ) { Text(stringResource(Res.string.catalog_reset_filters)) }
                }
                val sorts = SearchSort.options
                sorts.forEach { sort ->
                    FilterChip(
                        selected = state.filters.sort == sort,
                        onClick = {
                            onEvent(CatalogState.Event.SortSelected(sort))
                            onEvent(CatalogState.Event.ApplyFilters)
                        },
                        label = { Text(stringResource(sort.labelRes())) },
                        modifier = Modifier.testTag(sort.testTagName()),
                    )
                }
                FilterChip(
                    selected = !state.filters.sortForward,
                    onClick = {
                        onEvent(CatalogState.Event.SortDirectionToggled)
                        onEvent(CatalogState.Event.ApplyFilters)
                    },
                    label = {
                        Text(
                            stringResource(
                                if (state.filters.sortForward) Res.string.catalog_sort_asc else Res.string.catalog_sort_desc,
                            ),
                        )
                    },
                    modifier = Modifier.testTag("catalogSortDirection"),
                )
            }
            if (state.isFilterPanelOpen) {
                CatalogFilterPanel(state = state, onEvent = onEvent)
            }
            if (state.query.isBlank() && state.searchHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.searchHistory.forEach { entry ->
                        AssistChip(
                            onClick = { onEvent(CatalogState.Event.SearchHistorySelected(entry)) },
                            label = { Text(entry) },
                        )
                    }
                    AssistChip(
                        onClick = { onEvent(CatalogState.Event.SearchHistoryCleared) },
                        label = { Text(stringResource(Res.string.catalog_clear_history)) },
                        modifier = Modifier.testTag("catalogClearHistory"),
                    )
                }
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = { onEvent(CatalogState.Event.QueryChanged(it)) },
                modifier = Modifier.fillMaxWidth().focusRequester(searchFocus).onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter && event.type == KeyEventType.KeyDown) {
                        onEvent(CatalogState.Event.SearchSubmitted)
                        true
                    } else false
                }.testTag("search"),
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.desktop_search)) },
                leadingIcon = {
                    Icon(DesktopIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onEvent(CatalogState.Event.QueryChanged("")) }) {
                            Icon(DesktopIcons.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    null
                },
                shape = MaterialTheme.shapes.large,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = if (state.titleCardLayout == TitleCardLayout.ROW) GridCells.Fixed(1) else GridCells.Adaptive(cardSize.dp),
                state = grid,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(
                    count = pagingItems.itemCount,
                    key = { index -> pagingItems.peek(index)?.id ?: "idx_$index" },
                ) { index ->
                    val item = pagingItems[index] ?: return@items
                    val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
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
                            TextButton(onClick = {
                                onEvent(CatalogState.Event.ItemSelected(item.id, item.title))
                            }, modifier = Modifier.fillMaxWidth().testTag("title_${item.id}")) {
                                Text(listOfNotNull(item.title, item.year?.takeIf { state.showTitleYear }, item.rating).joinToString(" · "))
                            }
                        } else DesktopPosterCard(
                            title = item.title,
                            posterUrl = posterUrl,
                            year = if (state.showTitleYear) item.year?.toString().orEmpty() else "",
                            rating = item.rating,
                            type = null,
                            episodesLabel = null,
                            onClick = {
                                onEvent(CatalogState.Event.ItemSelected(item.id, item.title))
                            },
                            modifier = Modifier.testTag("title_${item.id}"),
                        )
                    }
                }

                when (appendState) {
                    is LoadState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(28.dp))
                        }
                    }

                    is LoadState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(stringResource(Res.string.desktop_error), color = MaterialTheme.colorScheme.error)
                            Button(
                                onClick = { pagingItems.retry() },
                                modifier = Modifier.testTag("retry"),
                            ) {
                                Text(stringResource(Res.string.desktop_retry))
                            }
                        }
                    }

                    else -> Unit
                }

                if (pagingItems.itemCount == 0 && refreshState is LoadState.NotLoading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(stringResource(Res.string.desktop_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
