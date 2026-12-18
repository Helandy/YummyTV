package su.afk.yummy.tv.feature.library.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_asc
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_desc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library
import su.afk.yummy.tv.core.designsystem.desktop.library_empty
import su.afk.yummy.tv.core.designsystem.desktop.library_failed
import su.afk.yummy.tv.core.designsystem.desktop.library_refresh
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.core.model.settings.LibrarySortDirection
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.desktop.utils.accentColor
import su.afk.yummy.tv.feature.library.desktop.utils.labelRes
import su.afk.yummy.tv.feature.library.model.LibraryTab

@Composable
fun LibraryDesktopScreen(
    state: LibraryState.State,
    effect: Flow<LibraryState.Effect>,
    onEvent: (LibraryState.Event) -> Unit,
    cardSize: Int,
    onOpenAnime: (animeId: Int, title: String, posterUrl: String?, year: String) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val historyPaging = state.watchHistory.collectAsLazyPagingItems()

    LaunchedEffect(effect) {
        effect.collect {}
    }

    val selectedTab = state.selectedTab
    val listItems = state.tabItems[selectedTab].orEmpty()
    val isLoading = when (selectedTab) {
        LibraryTab.HISTORY -> historyPaging.loadState.refresh is LoadState.Loading && historyPaging.itemCount == 0
        LibraryTab.CONTINUE_WATCHING -> !state.isContinueWatchingLoaded && state.continueWatching.isEmpty()
        else -> (!state.isLibraryLoaded || state.isRemoteLoading) && listItems.isEmpty()
    }
    val isEmpty = when (selectedTab) {
        LibraryTab.HISTORY -> !isLoading && historyPaging.itemCount == 0 && historyPaging.loadState.refresh !is LoadState.Error
        LibraryTab.CONTINUE_WATCHING -> !isLoading && state.continueWatching.isEmpty()
        else -> !isLoading && listItems.isEmpty() && state.remoteError == null
    }
    val hasError = when (selectedTab) {
        LibraryTab.HISTORY -> historyPaging.loadState.refresh is LoadState.Error && historyPaging.itemCount == 0
        else -> state.remoteError != null && listItems.isEmpty()
    }

    BaseDesktopScreen(
        isLoading = isLoading,
        isEmpty = isEmpty,
        error = if (hasError) stringResource(Res.string.library_failed) else null,
        onRetry = {
            if (selectedTab == LibraryTab.HISTORY) historyPaging.retry()
            onEvent(LibraryState.Event.RetrySelected)
        },
        retryTag = "libraryRefresh",
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.library_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.desktop_library),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!hasError && !isLoading) {
                    OutlinedButton(
                        onClick = { onEvent(LibraryState.Event.RefreshRequested) },
                        modifier = Modifier.testTag("libraryRefresh"),
                    ) {
                        Icon(DesktopIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.library_refresh))
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.tabs.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { onEvent(LibraryState.Event.TabSelected(tab)) },
                        label = { Text(stringResource(tab.labelRes())) },
                        leadingIcon = {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(tab.accentColor()),
                            )
                        },
                        modifier = Modifier.testTag("library_${tab.name.lowercase()}"),
                    )
                }
            }
            if (selectedTab != LibraryTab.HISTORY && selectedTab != LibraryTab.CONTINUE_WATCHING) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(LibrarySort.ADDED_DATE, LibrarySort.TITLE, LibrarySort.RATING).forEach { sortOption ->
                        FilterChip(
                            selected = state.sort == sortOption,
                            onClick = { onEvent(LibraryState.Event.SortSelected(sortOption)) },
                            label = { Text(stringResource(sortOption.labelRes())) },
                        )
                    }
                    FilterChip(
                        selected = state.sortDirection == LibrarySortDirection.ASC,
                        onClick = { onEvent(LibraryState.Event.SortDirectionToggled) },
                        label = {
                            Text(
                                stringResource(
                                    if (state.sortDirection == LibrarySortDirection.ASC) {
                                        Res.string.catalog_sort_asc
                                    } else {
                                        Res.string.catalog_sort_desc
                                    },
                                ),
                            )
                        },
                    )
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(cardSize.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (selectedTab) {
                    LibraryTab.HISTORY -> {
                        items(
                            count = historyPaging.itemCount,
                            key = { index -> historyPaging.peek(index)?.animeId ?: "hist_$index" },
                        ) { index ->
                            val item = historyPaging[index] ?: return@items
                            val posterUrl = item.posterUrl ?: item.screenshotUrl
                            DesktopPosterCard(
                                title = item.title,
                                posterUrl = posterUrl,
                                year = "",
                                rating = null,
                                type = null,
                                onClick = {
                                    onEvent(LibraryState.Event.HistoryDetailsSelected(item.animeId))
                                    onOpenAnime(item.animeId, item.title, posterUrl, "")
                                },
                                modifier = Modifier.testTag("libraryTitle_${item.animeId}"),
                            )
                        }
                    }

                    LibraryTab.CONTINUE_WATCHING -> {
                        items(state.continueWatching, key = { it.animeId }) { item ->
                            val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                            DesktopPosterCard(
                                title = item.animeTitle,
                                posterUrl = posterUrl,
                                year = "",
                                rating = null,
                                type = null,
                                onClick = {
                                    onEvent(LibraryState.Event.ContinueWatchingDetailsSelected(item))
                                    onOpenAnime(item.animeId, item.animeTitle, posterUrl, "")
                                },
                                modifier = Modifier.testTag("libraryTitle_${item.animeId}"),
                            )
                        }
                    }

                    else -> {
                        items(listItems, key = { it.animeId }) { item ->
                            val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                            val yearStr = item.year?.toString().orEmpty()
                            DesktopPosterCard(
                                title = item.title,
                                posterUrl = posterUrl,
                                year = yearStr,
                                rating = item.rating,
                                type = item.kind,
                                onClick = {
                                    onEvent(LibraryState.Event.AnimeSelected(item.animeId, item.title))
                                    onOpenAnime(item.animeId, item.title, posterUrl, yearStr)
                                },
                                modifier = Modifier.testTag("libraryTitle_${item.animeId}"),
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(gridState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
