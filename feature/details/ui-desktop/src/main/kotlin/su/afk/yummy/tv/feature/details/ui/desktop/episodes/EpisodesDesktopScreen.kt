package su.afk.yummy.tv.feature.details.ui.desktop.episodes

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_hint
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.downloads_cancel
import su.afk.yummy.tv.core.designsystem.desktop.downloads_delete
import su.afk.yummy.tv.core.designsystem.desktop.ep_all
import su.afk.yummy.tv.core.designsystem.desktop.ep_missing
import su.afk.yummy.tv.core.designsystem.desktop.ep_remove
import su.afk.yummy.tv.core.designsystem.desktop.ep_seen
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter
import su.afk.yummy.tv.feature.details.ui.desktop.episodes.view.EpisodeRow
import su.afk.yummy.tv.feature.details.ui.desktop.utils.episodeJumpListIndex
import su.afk.yummy.tv.feature.details.ui.desktop.view.DownloadedEpisodeDialog
import su.afk.yummy.tv.feature.details.ui.desktop.view.EpisodeDownloadDialog
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed

@Composable
fun EpisodesDesktopScreen(
    state: EpisodesState.State,
    effect: Flow<EpisodesState.Effect>,
    onEvent: (EpisodesState.Event) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val lastKey = state.watchProgress.latestMeaningful(state.animeId)?.episode?.episodeGroupKey()
    val episodeGroups = state.visibleEpisodeGroups
    var notice by remember { mutableStateOf<String?>(null) }
    var jumped by rememberSaveable(state.animeId, state.scrollTarget) { mutableStateOf(false) }
    LaunchedEffect(state.scrollTarget, episodeGroups) {
        if (!jumped && episodeGroups.isNotEmpty() && state.scrollTarget != null) {
            val idx = (episodeJumpListIndex(episodeGroups.map { it.episode }, state.scrollTarget, 0) - 1)
                .coerceIn(0, episodeGroups.lastIndex)
            withFrameNanos { }
            if (idx > 0) {
                gridState.scrollToItem(idx)
            }
            jumped = true
        }
    }
    LaunchedEffect(effect) {
        effect.collect { if (it is EpisodesState.Effect.ShowToast) notice = it.message }
    }
    EpisodeDownloadDialog(state, onEvent)
    val saved = state.pendingDownloadedEpisodeAction
    var confirmingDelete by remember(saved?.downloadId) { mutableStateOf(false) }
    val dismiss = { onEvent(EpisodesState.Event.DownloadedEpisodeActionDismissed) }
    if (saved != null && !confirmingDelete) {
        DownloadedEpisodeDialog(
            action = saved,
            onDismiss = dismiss,
            onPlay = { onEvent(EpisodesState.Event.PlayDownloadedEpisodeSelected) },
            onDelete = { confirmingDelete = true },
            onDownloads = { onEvent(EpisodesState.Event.OpenDownloadsScreenSelected) },
            onDownload = { onEvent(EpisodesState.Event.DownloadAnotherCopySelected) },
        )
    }
    if (saved != null && confirmingDelete) {
        AlertDialog(
            onDismissRequest = { dismiss() },
            title = { Text(stringResource(Res.string.ep_remove)) },
            confirmButton = {
                Button(
                    onClick = { onEvent(EpisodesState.Event.DeleteDownloadedEpisodeSelected) },
                    modifier = Modifier.testTag("deleteEpisodeConfirm"),
                ) {
                    Text(stringResource(Res.string.downloads_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { dismiss() }) {
                    Text(stringResource(Res.string.downloads_cancel))
                }
            },
        )
    }

    BaseDesktopScreen(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    onClick = { onEvent(EpisodesState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("episodesBack"),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(Res.string.desktop_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Строка «Серии N» + TV-фильтры («Все», «Непросмотренные», «Просмотренные»)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${stringResource(Res.string.desktop_episodes)} ${state.visibleEpisodeGroups.size}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (state.videosState is VideosUiState.Content) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Res.string.ep_all, Res.string.ep_missing, Res.string.ep_seen).forEachIndexed {
                                i,
                                label,
                            ->
                            DesktopFilterPill(
                                text = stringResource(label),
                                selected = state.watchFilter.ordinal == i,
                                onClick = {
                                    onEvent(EpisodesState.Event.WatchFilterSelected(EpisodeWatchFilter.entries[i]))
                                },
                                modifier = Modifier.testTag("episodeFilter_$i"),
                            )
                        }
                    }
                }
            }

            if (state.videosState is VideosUiState.Content && state.episodeRanges.isNotEmpty()) {
                val activeRangeIndex = remember(state.episodeRanges, gridState.firstVisibleItemIndex) {
                    val firstVisible = gridState.firstVisibleItemIndex
                    state.episodeRanges.indexOfLast { it.startIndex <= firstVisible }.coerceAtLeast(0)
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lazyRowItemsIndexed(state.episodeRanges) { rangeIndex, range ->
                        val label = if (range.firstEpisode == range.lastEpisode) {
                            range.firstEpisode
                        } else {
                            "${range.firstEpisode}–${range.lastEpisode}"
                        }
                        DesktopFilterPill(
                            text = label,
                            selected = rangeIndex == activeRangeIndex,
                            onClick = {
                                scope.launch {
                                    gridState.scrollToItem(
                                        range.startIndex.coerceIn(0, (episodeGroups.size - 1).coerceAtLeast(0)),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            notice?.let { msg ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(292.dp),
                state = gridState,
                modifier = Modifier
                    .testTag("episodesList")
                    .fillMaxSize()
                    .padding(end = 10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (state.videosState) {
                    is VideosUiState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            DesktopPrimaryPill(
                                text = stringResource(Res.string.desktop_retry),
                                icon = DesktopIcons.Refresh,
                                onClick = { onEvent(EpisodesState.Event.RetryVideosSelected) },
                                modifier = Modifier.testTag("retryEpisodes"),
                            )
                        }
                    }

                    VideosUiState.NotLoaded, VideosUiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    VideosUiState.Empty -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(Res.string.desktop_empty),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is VideosUiState.Content -> {
                        itemsIndexed(
                            items = episodeGroups,
                            key = { _, group -> group.episode },
                        ) { index, group ->
                            val video = group.videos.firstOrNull { it.dubbing == state.bestDubbing }
                                ?: group.videos.first()
                            EpisodeRow(
                                index = index,
                                video = video,
                                group = group.videos,
                                isLast = group.episode == lastKey,
                                state = state,
                                onEvent = onEvent,
                                onDubbings = { onEvent(EpisodesState.Event.DubbingsSelected(video.episode)) },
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
