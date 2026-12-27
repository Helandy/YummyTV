package su.afk.yummy.tv.feature.library.ui.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopContinueWatchingCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_asc
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_desc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_catalog
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_cancel
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_confirm
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_removal_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_continue_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_favorite_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_list_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_removed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_update_error
import su.afk.yummy.tv.core.designsystem.desktop.library_empty
import su.afk.yummy.tv.core.designsystem.desktop.library_failed
import su.afk.yummy.tv.core.designsystem.desktop.library_login
import su.afk.yummy.tv.core.designsystem.desktop.library_refresh
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.LibrarySort
import su.afk.yummy.tv.core.model.settings.LibrarySortDirection
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.Res as LibraryRes
import su.afk.yummy.tv.feature.library.resources.library_history_sign_in
import su.afk.yummy.tv.feature.library.resources.library_transfer_title
import su.afk.yummy.tv.feature.library.ui.desktop.utils.accentColor
import su.afk.yummy.tv.feature.library.ui.desktop.utils.labelRes

@Composable
fun LibraryDesktopScreen(
    state: LibraryState.State,
    effect: Flow<LibraryState.Effect>,
    onEvent: (LibraryState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    val gridState = rememberLazyGridState()
    val historyPaging = if (state.isSignedIn) state.watchHistory.collectAsLazyPagingItems() else null
    val episodeWord = stringResource(Res.string.desktop_episode)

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
    val needsLogin = !state.isSignedIn && selectedTab != LibraryTab.CONTINUE_WATCHING
    var pendingRemoval by remember(selectedTab) { mutableStateOf<PendingLibraryRemoval?>(null) }
    val listItems = state.tabItems[selectedTab].orEmpty()
    val isLoading = when (selectedTab) {
        LibraryTab.HISTORY -> state.isSignedIn &&
            historyPaging?.loadState?.refresh is LoadState.Loading &&
            historyPaging.itemCount == 0
        LibraryTab.CONTINUE_WATCHING -> !state.isContinueWatchingLoaded && state.continueWatching.isEmpty()
        else -> (!state.isLibraryLoaded || state.isRemoteLoading) && listItems.isEmpty()
    }
    val isEmpty = when (selectedTab) {
        LibraryTab.HISTORY -> !state.isSignedIn ||
            (!isLoading && (historyPaging?.itemCount ?: 0) == 0 && historyPaging?.loadState?.refresh !is LoadState.Error)
        LibraryTab.CONTINUE_WATCHING -> !isLoading && state.continueWatching.isEmpty()
        else -> !isLoading && listItems.isEmpty() && state.remoteError == null
    }
    val hasError = when (selectedTab) {
        LibraryTab.HISTORY -> state.isSignedIn &&
            historyPaging?.loadState?.refresh is LoadState.Error &&
            historyPaging.itemCount == 0
        LibraryTab.CONTINUE_WATCHING -> false
        else -> state.remoteError != null && listItems.isEmpty()
    }

    val isWideCardTab = selectedTab == LibraryTab.CONTINUE_WATCHING || selectedTab == LibraryTab.HISTORY
    val columns = if (isWideCardTab) {
        val baseWidth = when (state.continueWatchingCardSize) {
            LibraryContinueWatchingCardSize.COMPACT -> 290
            LibraryContinueWatchingCardSize.LARGE -> 400
            LibraryContinueWatchingCardSize.STANDARD -> 340
        }
        GridCells.Adaptive(baseWidth.dp)
    } else {
        GridCells.Adaptive(cardSize.dp)
    }

    BaseDesktopScreen(
        isLoading = isLoading,
        isEmpty = isEmpty,
        error = if (hasError) stringResource(Res.string.library_failed) else null,
        onRetry = {
            if (selectedTab == LibraryTab.HISTORY) historyPaging?.retry()
            onEvent(LibraryState.Event.RetrySelected)
        },
        retryTag = "libraryRefresh",
        loadingContent = { DesktopPosterGridSkeleton(cardSize) },
        emptyContent = {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                if (needsLogin && selectedTab == LibraryTab.HISTORY) {
                    Text(
                        text = stringResource(LibraryRes.string.library_history_sign_in),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!needsLogin) {
                    Text(
                        text = stringResource(Res.string.library_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (needsLogin) {
                        DesktopPrimaryPill(
                            text = stringResource(Res.string.library_login),
                            icon = DesktopIcons.Account,
                            onClick = { onEvent(LibraryState.Event.SignInSelected) },
                            modifier = Modifier.testTag("libraryLogin"),
                        )
                    }
                    DesktopTonalPill(
                        text = stringResource(Res.string.desktop_catalog),
                        icon = DesktopIcons.CatalogGrid,
                        onClick = { onEvent(LibraryState.Event.OpenCatalogSelected) },
                        modifier = Modifier.testTag("libraryCatalog"),
                    )
                }
            }
        },
        topBar = {
            // TV-стиль: верхняя полоса вкладок с иконкой, счётчиком и акцентным подчёркиванием + кнопки действий справа
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.tabs.forEach { tab ->
                        val count = when (tab) {
                            LibraryTab.CONTINUE_WATCHING -> state.continueWatching.size
                            LibraryTab.HISTORY -> historyPaging?.itemCount ?: 0
                            else -> state.tabItems[tab]?.size ?: 0
                        }
                        LibraryTabItem(
                            tab = tab,
                            count = count,
                            selected = selectedTab == tab,
                            onClick = { onEvent(LibraryState.Event.TabSelected(tab)) },
                        )
                    }
                }
                DesktopTonalPill(
                    text = stringResource(LibraryRes.string.library_transfer_title),
                    onClick = { onEvent(LibraryState.Event.ListTransferSelected) },
                    height = 40.dp,
                    modifier = Modifier.testTag("libraryListTransfer"),
                )
                if (!hasError && !isLoading) {
                    DesktopSquareIconButton(
                        icon = DesktopIcons.Refresh,
                        contentDescription = stringResource(Res.string.library_refresh),
                        onClick = { onEvent(LibraryState.Event.RefreshRequested) },
                        size = 40.dp,
                        modifier = Modifier.testTag("libraryRefresh"),
                    )
                }
            }

            if (selectedTab != LibraryTab.HISTORY && selectedTab != LibraryTab.CONTINUE_WATCHING) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(LibrarySort.ADDED_DATE, LibrarySort.TITLE, LibrarySort.RATING).forEach { sortOption ->
                        DesktopFilterPill(
                            text = stringResource(sortOption.labelRes()),
                            selected = state.sort == sortOption,
                            onClick = { onEvent(LibraryState.Event.SortSelected(sortOption)) },
                        )
                    }
                    DesktopFilterPill(
                        text = stringResource(
                            if (state.sortDirection == LibrarySortDirection.ASC) {
                                Res.string.catalog_sort_asc
                            } else {
                                Res.string.catalog_sort_desc
                            },
                        ),
                        selected = state.sortDirection == LibrarySortDirection.ASC,
                        onClick = { onEvent(LibraryState.Event.SortDirectionToggled) },
                    )
                }
            }

            notice?.let {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = it.second,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp).testTag("libraryNotice"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            if (state.localRemovalError != null) {
                Text(
                    text = stringResource(Res.string.desktop_library_removal_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("libraryRemovalError"),
                )
            }
            if (state.remoteError != null && !hasError) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.desktop_library_update_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = { onEvent(LibraryState.Event.RetrySelected) }) {
                        Text(stringResource(Res.string.library_refresh))
                    }
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = columns,
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (selectedTab) {
                    LibraryTab.HISTORY -> {
                        if (historyPaging != null) {
                            items(
                                count = historyPaging.itemCount,
                                key = { index ->
                                    historyPaging.peek(index)
                                        ?.let { "${it.animeId}:${it.episode}:${it.watchedAtSeconds}" }
                                        ?: "hist_$index"
                                },
                            ) { index ->
                                val item = historyPaging[index] ?: return@items
                                val thumbnail = remember(item.animeId, item.episode, item.screenshotUrl) {
                                    episodeThumbnailOf(
                                        animeId = item.animeId,
                                        episode = item.episode,
                                        screenshotUrl = item.screenshotUrl.orEmpty(),
                                    ).takeIf { it.isResolvable }
                                }
                                val epLabel = item.episode.takeIf { it.isNotBlank() }?.let { "$episodeWord $it" }.orEmpty()
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DesktopContinueWatchingCard(
                                        title = item.title,
                                        imageUrl = item.posterUrl,
                                        imageModel = thumbnail,
                                        episodeLabel = epLabel,
                                        timingLabel = "",
                                        progress = 0f,
                                        fillWidth = true,
                                        onClick = { onEvent(LibraryState.Event.HistorySelected(item)) },
                                        modifier = Modifier.testTag("resumeHistory_$index"),
                                    )
                                    LibraryCardActionBar(
                                        detailsText = stringResource(Res.string.desktop_details),
                                        onDetails = { onEvent(LibraryState.Event.HistoryDetailsSelected(item.animeId)) },
                                        detailsTag = "libraryTitle_${item.animeId}",
                                    )
                                }
                            }
                        }
                    }

                    LibraryTab.CONTINUE_WATCHING -> {
                        items(state.continueWatching, key = { it.animeId }) { item ->
                            val posterUrl = item.poster?.big
                                ?: item.poster?.medium
                                ?: item.poster?.small
                            val thumbnail = remember(item.animeId, item.episode, item.screenshotUrl, item.episodeUrl) {
                                episodeThumbnailOf(
                                    animeId = item.animeId,
                                    episode = item.episode,
                                    screenshotUrl = item.screenshotUrl,
                                    episodeUrl = item.episodeUrl,
                                ).takeIf { it.isResolvable }
                            }
                            val progress = if (item.durationMs > 0L) {
                                (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val epLabel = item.episode.takeIf { it.isNotBlank() }?.let { "$episodeWord $it" }.orEmpty()
                            val timing = if (item.durationMs > 0L) {
                                "${formatTime(item.positionMs)} / ${formatTime(item.durationMs)}"
                            } else {
                                ""
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DesktopContinueWatchingCard(
                                    title = item.animeTitle,
                                    imageUrl = posterUrl,
                                    imageModel = thumbnail,
                                    episodeLabel = epLabel,
                                    timingLabel = timing,
                                    progress = progress,
                                    fillWidth = true,
                                    onClick = { onEvent(LibraryState.Event.ContinueWatchingSelected(item)) },
                                    modifier = Modifier.testTag("resumeLibrary_${item.animeId}"),
                                )
                                LibraryCardActionBar(
                                    detailsText = stringResource(Res.string.desktop_details),
                                    onDetails = { onEvent(LibraryState.Event.ContinueWatchingDetailsSelected(item)) },
                                    detailsTag = "libraryTitle_${item.animeId}",
                                    removeText = stringResource(Res.string.desktop_library_remove),
                                    removeEnabled = item.animeId !in state.pendingProgressRemovalIds,
                                    onRemove = { pendingRemoval = PendingLibraryRemoval.Continue(item) },
                                    removeTag = "libraryRemoveProgress_${item.animeId}",
                                )
                            }
                        }
                    }

                    else -> {
                        items(listItems, key = { it.animeId }) { item ->
                            val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                            val yearStr = item.year?.toString().orEmpty()
                            DesktopPosterCard(
                                title = item.title,
                                posterUrl = posterUrl,
                                year = if (state.showTitleYear) yearStr else "",
                                rating = item.rating,
                                type = item.kind,
                                hoverOverlay = { hovered ->
                                    val removeEnabled = item.animeId !in state.pendingRemovalAnimeIds
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .pointerHoverIcon(PointerIcon.Hand)
                                            .testTag("libraryRemoveEntry_${item.animeId}")
                                            .clickable(enabled = removeEnabled) {
                                                pendingRemoval = PendingLibraryRemoval.Entry(item.animeId, item.title, selectedTab)
                                            },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = if (hovered) 0.78f else 0.42f),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = DesktopIcons.Delete,
                                                contentDescription = stringResource(Res.string.desktop_library_remove),
                                                tint = if (hovered) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.75f),
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                },
                                onClick = { onEvent(LibraryState.Event.AnimeSelected(item.animeId, item.title)) },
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
                ) { Text(stringResource(Res.string.desktop_library_remove), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }, modifier = Modifier.testTag("libraryRemovalCancel")) {
                    Text(stringResource(Res.string.desktop_library_cancel))
                }
            },
        )
    }
}

@Composable
private fun LibraryTabItem(
    tab: LibraryTab,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val accent = tab.accentColor()
    val textColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onBackground
            hovered -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(140),
    )

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .testTag("library_${tab.name.lowercase()}")
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            if (count > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = count.toString(),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            text = stringResource(tab.labelRes()),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
        )
    }
}

@Composable
private fun LibraryCardActionBar(
    detailsText: String,
    onDetails: () -> Unit,
    detailsTag: String,
    removeText: String? = null,
    removeEnabled: Boolean = true,
    onRemove: (() -> Unit)? = null,
    removeTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .testTag(detailsTag)
                .clickable(onClick = onDetails),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = DesktopIcons.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = detailsText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (removeText != null && onRemove != null && removeTag != null) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .pointerHoverIcon(if (removeEnabled) PointerIcon.Hand else PointerIcon.Default)
                    .testTag(removeTag)
                    .clickable(enabled = removeEnabled, onClick = onRemove),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = DesktopIcons.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = removeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
