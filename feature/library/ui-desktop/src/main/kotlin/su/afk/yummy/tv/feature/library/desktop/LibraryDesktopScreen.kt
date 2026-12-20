package su.afk.yummy.tv.feature.library.desktop

import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize

import su.afk.yummy.tv.core.designsystem.desktop.*
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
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
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_cancel
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_confirm
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_list_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_favorite_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_continue_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_removed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_update_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_removal_error
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.core.model.settings.LibrarySortDirection
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.resources.Res as LibraryRes
import su.afk.yummy.tv.feature.library.resources.library_transfer_title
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
    onOpenListTransfer: () -> Unit = {},
) {
    val gridState = rememberLazyGridState()
    val historyPaging = state.watchHistory.collectAsLazyPagingItems()

    val removedMessage = stringResource(Res.string.desktop_library_removed)
    var notice by remember { mutableStateOf<Pair<Long, String>?>(null) }
    LaunchedEffect(effect, removedMessage) {
        var serial = 0L
        effect.collect { event ->
            val message = when (event) {
                LibraryState.Effect.ItemRemoved -> removedMessage
                is LibraryState.Effect.ShowToast -> event.message.effectText()
            }
            notice = ++serial to message
        }
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_000)
            notice = null
        }
    }

    val selectedTab = state.selectedTab
    var pendingRemoval by remember(selectedTab) { mutableStateOf<PendingLibraryRemoval?>(null) }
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
        LibraryTab.CONTINUE_WATCHING -> false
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
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (!state.isSignedIn) TextButton(onClick = { onEvent(LibraryState.Event.SignInSelected) }, modifier = Modifier.testTag("libraryLogin")) {
                    Text(stringResource(Res.string.library_login))
                }
                TextButton(onClick = { onEvent(LibraryState.Event.OpenCatalogSelected) }, modifier = Modifier.testTag("libraryCatalog")) {
                    Text(stringResource(Res.string.desktop_catalog))
                }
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenListTransfer,
                        modifier = Modifier.testTag("libraryListTransfer"),
                    ) {
                        Text(stringResource(LibraryRes.string.library_transfer_title))
                    }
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
            }
            notice?.let { Text(it.second, modifier = Modifier.testTag("libraryNotice")) }
            if (state.localRemovalError != null) {
                Text(stringResource(Res.string.desktop_library_removal_error), color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("libraryRemovalError"))
            }
            if (state.remoteError != null && !hasError) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.desktop_library_update_error), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { onEvent(LibraryState.Event.RetrySelected) }) { Text(stringResource(Res.string.library_refresh)) }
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
                columns = GridCells.Adaptive((if (selectedTab != LibraryTab.CONTINUE_WATCHING) cardSize else when (state.continueWatchingCardSize) {
                    LibraryContinueWatchingCardSize.COMPACT -> cardSize * 3 / 4
                    LibraryContinueWatchingCardSize.LARGE -> cardSize * 5 / 4
                    LibraryContinueWatchingCardSize.STANDARD -> cardSize
                }).dp),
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
                            Column {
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
                            TextButton(onClick = { onEvent(LibraryState.Event.HistorySelected(item)) }, modifier = Modifier.testTag("resumeHistory_$index")) {
                                Text(stringResource(Res.string.desktop_continue_watching))
                            }
                            }
                        }
                    }

                    LibraryTab.CONTINUE_WATCHING -> {
                        items(state.continueWatching, key = { it.animeId }) { item ->
                            val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                            Column {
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
                                TextButton(onClick = { onEvent(LibraryState.Event.ContinueWatchingSelected(item)) }, modifier = Modifier.testTag("resumeLibrary_${item.animeId}")) {
                                    Text(stringResource(Res.string.desktop_continue_watching))
                                }
                                TextButton(
                                    enabled = item.animeId !in state.pendingProgressRemovalIds,
                                    onClick = { pendingRemoval = PendingLibraryRemoval.Continue(item) },
                                    modifier = Modifier.testTag("libraryRemoveProgress_${item.animeId}"),
                                ) { Text(stringResource(Res.string.desktop_library_remove)) }
                            }
                        }
                    }

                    else -> {
                        items(listItems, key = { it.animeId }) { item ->
                            val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                            val yearStr = item.year?.toString().orEmpty()
                            Column {
                                DesktopPosterCard(
                                    title = item.title,
                                    posterUrl = posterUrl,
                                    year = if (state.showTitleYear) yearStr else "",
                                    rating = item.rating,
                                    type = item.kind,
                                    onClick = {
                                        onEvent(LibraryState.Event.AnimeSelected(item.animeId, item.title))
                                        onOpenAnime(item.animeId, item.title, posterUrl, yearStr)
                                    },
                                    modifier = Modifier.testTag("libraryTitle_${item.animeId}"),
                                )
                                TextButton(
                                    enabled = item.animeId !in state.pendingRemovalAnimeIds,
                                    onClick = { pendingRemoval = PendingLibraryRemoval.Entry(item.animeId, item.title, selectedTab) },
                                    modifier = Modifier.testTag("libraryRemoveEntry_${item.animeId}"),
                                ) { Text(stringResource(Res.string.desktop_library_remove)) }
                            }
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

    pendingRemoval?.let { removal ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(stringResource(Res.string.desktop_library_confirm)) },
            text = {
                val resource = when {
                    removal is PendingLibraryRemoval.Continue -> Res.string.desktop_library_remove_continue_question
                    removal.tab == LibraryTab.FAVORITES -> Res.string.desktop_library_remove_favorite_question
                    else -> Res.string.desktop_library_remove_list_question
                }
                Text(stringResource(resource, removal.title))
            },
            confirmButton = {
                TextButton(
                    enabled = removal.isStillApplicable(state),
                    onClick = {
                        if (removal.isStillApplicable(state)) onEvent(removal.event())
                        pendingRemoval = null
                    },
                    modifier = Modifier.testTag("libraryRemovalConfirm"),
                ) { Text(stringResource(Res.string.desktop_library_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }, modifier = Modifier.testTag("libraryRemovalCancel")) {
                    Text(stringResource(Res.string.desktop_library_cancel))
                }
            },
        )
    }
}
