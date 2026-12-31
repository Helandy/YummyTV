package su.afk.yummy.tv.feature.catalog.ui.desktop.view.grid

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.VerticalScrollbar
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
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopListRowCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_find_similar
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.domain.catalog.model.SearchItem
import su.afk.yummy.tv.feature.catalog.CatalogState

@Composable
internal fun CatalogDesktopResultsGrid(
    pagingItems: LazyPagingItems<SearchItem>,
    grid: LazyGridState,
    cardSize: Int,
    titleCardLayout: TitleCardLayout,
    showTitleYear: Boolean,
    onEvent: (CatalogState.Event) -> Unit,
) {
    val refreshState = pagingItems.loadState.refresh
    val appendState = pagingItems.loadState.append
    val detailsLabel = stringResource(Res.string.desktop_details)
    val findSimilarLabel = stringResource(Res.string.desktop_find_similar)

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = if (titleCardLayout == TitleCardLayout.ROW) {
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
                CatalogDesktopResultCard(
                    item = item,
                    titleCardLayout = titleCardLayout,
                    showTitleYear = showTitleYear,
                    detailsLabel = detailsLabel,
                    findSimilarLabel = findSimilarLabel,
                    onEvent = onEvent,
                )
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

@Composable
private fun CatalogDesktopResultCard(
    item: SearchItem,
    titleCardLayout: TitleCardLayout,
    showTitleYear: Boolean,
    detailsLabel: String,
    findSimilarLabel: String,
    onEvent: (CatalogState.Event) -> Unit,
) {
    val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
    val yearStr = if (showTitleYear) item.year?.toString().orEmpty() else ""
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
        if (titleCardLayout == TitleCardLayout.ROW) {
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
