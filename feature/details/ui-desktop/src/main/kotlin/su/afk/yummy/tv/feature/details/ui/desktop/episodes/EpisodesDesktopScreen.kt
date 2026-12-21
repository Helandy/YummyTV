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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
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
import su.afk.yummy.tv.feature.details.ui.desktop.episodes.view.EpisodeRow
import su.afk.yummy.tv.feature.details.ui.desktop.utils.episodeJumpListIndex
import su.afk.yummy.tv.feature.details.ui.desktop.view.DownloadedEpisodeDialog
import su.afk.yummy.tv.feature.details.ui.desktop.view.EpisodeDownloadDialog
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter

@Composable
fun EpisodesDesktopScreen(
    state: EpisodesState.State,
    effect: Flow<EpisodesState.Effect>,
    onEvent: (EpisodesState.Event) -> Unit,
) {
    val listState = rememberLazyListState()
    val last = state.watchProgress.latestMeaningful(state.animeId)?.episode
    val groups = remember(state.episodeGroups) { state.episodeGroups.associate { it.episode to it.videos } }
    val sortedVideos = remember(state.visibleEpisodeGroups, last) {
        state.visibleEpisodeGroups.flatMap { it.videos }.sortedByDescending { it.episode == last }
    }
    var notice by remember { mutableStateOf<String?>(null) }
    var jumped by rememberSaveable(state.animeId, state.scrollTarget) { mutableStateOf(false) }
    LaunchedEffect(state.scrollTarget, sortedVideos) {
        if (!jumped && sortedVideos.isNotEmpty() && state.scrollTarget != null) {
            listState.requestScrollToItem(episodeJumpListIndex(sortedVideos.map { it.episode }, state.scrollTarget, 0))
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
            onDismissRequest = { dismiss() }, title = { Text(stringResource(Res.string.ep_remove)) },
            confirmButton = {
                Button(onClick = { onEvent(EpisodesState.Event.DeleteDownloadedEpisodeSelected) }, modifier = Modifier.testTag("deleteEpisodeConfirm")) {
                    Text(stringResource(Res.string.downloads_delete))
                }
            }, dismissButton = { TextButton(onClick = { dismiss() }) { Text(stringResource(Res.string.downloads_cancel)) } })
    }

    BaseDesktopScreen(
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { onEvent(EpisodesState.Event.BackSelected) },
                    modifier = Modifier.testTag("episodesBack"),
                ) { Text(stringResource(Res.string.desktop_back)) }
                Text(state.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            notice?.let { Text(it) }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.testTag("episodesList").fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(Res.string.desktop_episodes),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(Res.string.desktop_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    when (val videosState = state.videosState) {
                        is VideosUiState.Error -> Button(
                            onClick = { onEvent(EpisodesState.Event.RetryVideosSelected) },
                            modifier = Modifier.padding(top = 8.dp).testTag("retryEpisodes"),
                        ) { Text(stringResource(Res.string.desktop_retry)) }

                        VideosUiState.NotLoaded, VideosUiState.Loading -> Box(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }

                        VideosUiState.Empty -> Text(
                            text = stringResource(Res.string.desktop_empty),
                            modifier = Modifier.padding(top = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        is VideosUiState.Content -> Row {
                            listOf(Res.string.ep_all, Res.string.ep_missing, Res.string.ep_seen).forEachIndexed { i, label ->
                                FilterChip(
                                    selected = state.watchFilter.ordinal == i, onClick = { onEvent(EpisodesState.Event.WatchFilterSelected(EpisodeWatchFilter.entries[i])) },
                                    label = { Text(stringResource(label)) }, modifier = Modifier.testTag("episodeFilter_$i")
                                )
                            }
                        }
                    }
                }

                itemsIndexed(sortedVideos) { index, video ->
                    val key = video.episode.episodeGroupKey()
                    EpisodeRow(
                        index, video, groups.getValue(key), video.episode == last, state,
                        onEvent,
                        onDubbings = { onEvent(EpisodesState.Event.DubbingsSelected(video.episode)) },
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
