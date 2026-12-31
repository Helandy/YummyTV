package su.afk.yummy.tv.feature.library.ui.desktop.view.grid

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopContinueWatchingCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_catalog
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_cancel
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_confirm
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_continue_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_favorite_question
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_remove_list_question
import su.afk.yummy.tv.core.designsystem.desktop.library_empty
import su.afk.yummy.tv.core.designsystem.desktop.library_login
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.domain.library.model.WatchHistoryEntry
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.library_history_sign_in
import su.afk.yummy.tv.feature.library.ui.desktop.PendingLibraryRemoval
import java.util.Locale
import su.afk.yummy.tv.feature.library.resources.Res as LibraryRes

@Composable
internal fun LibraryDesktopEmptyContent(
    needsLogin: Boolean,
    selectedTab: LibraryTab,
    onEvent: (LibraryState.Event) -> Unit,
) {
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
}

@Composable
internal fun LibraryDesktopGridContent(
    state: LibraryState.State,
    selectedTab: LibraryTab,
    listItems: List<LibraryItem>,
    historyPaging: LazyPagingItems<WatchHistoryEntry>?,
    columns: GridCells,
    gridState: LazyGridState,
    onRequestRemoval: (PendingLibraryRemoval) -> Unit,
    onEvent: (LibraryState.Event) -> Unit,
) {
    val episodeWord = stringResource(Res.string.desktop_episode)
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
                        val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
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
                            "${formatLibraryTime(item.positionMs)} / ${formatLibraryTime(item.durationMs)}"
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
                                onRemove = { onRequestRemoval(PendingLibraryRemoval.Continue(item)) },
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
                                            onRequestRemoval(
                                                PendingLibraryRemoval.Entry(item.animeId, item.title, selectedTab),
                                            )
                                        },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = if (hovered) 0.78f else 0.42f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = DesktopIcons.Delete,
                                            contentDescription = stringResource(Res.string.desktop_library_remove),
                                            tint = if (hovered) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                Color.White.copy(alpha = 0.75f)
                                            },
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

@Composable
internal fun LibraryDesktopRemovalDialog(
    removal: PendingLibraryRemoval,
    state: LibraryState.State,
    onDismiss: () -> Unit,
    onConfirm: (LibraryState.Event) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
                    if (removal.isStillApplicable(state)) onConfirm(removal.event())
                    onDismiss()
                },
                modifier = Modifier.testTag("libraryRemovalConfirm"),
            ) {
                Text(stringResource(Res.string.desktop_library_remove), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("libraryRemovalCancel")) {
                Text(stringResource(Res.string.desktop_library_cancel))
            }
        },
    )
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

private fun formatLibraryTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
