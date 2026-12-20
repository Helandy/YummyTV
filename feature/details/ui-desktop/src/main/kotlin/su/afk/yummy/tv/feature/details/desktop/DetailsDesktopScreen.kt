package su.afk.yummy.tv.feature.details.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_login
import su.afk.yummy.tv.core.designsystem.desktop.action_copied
import su.afk.yummy.tv.core.designsystem.desktop.action_copy_link
import su.afk.yummy.tv.core.designsystem.desktop.action_hints
import su.afk.yummy.tv.core.designsystem.desktop.action_later_remove
import su.afk.yummy.tv.core.designsystem.desktop.community_collapse
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_download
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode_dubbings
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_hint
import su.afk.yummy.tv.core.designsystem.desktop.desktop_library_removed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_play
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_add
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_add_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_added
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.core.designsystem.desktop.download_saved
import su.afk.yummy.tv.core.designsystem.desktop.downloads_cancel
import su.afk.yummy.tv.core.designsystem.desktop.downloads_delete
import su.afk.yummy.tv.core.designsystem.desktop.ep_all
import su.afk.yummy.tv.core.designsystem.desktop.ep_clear
import su.afk.yummy.tv.core.designsystem.desktop.ep_filler
import su.afk.yummy.tv.core.designsystem.desktop.ep_mark
import su.afk.yummy.tv.core.designsystem.desktop.ep_missing
import su.afk.yummy.tv.core.designsystem.desktop.ep_recap
import su.afk.yummy.tv.core.designsystem.desktop.ep_remove
import su.afk.yummy.tv.core.designsystem.desktop.ep_seen
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.settings.VideoDownloadPreset
import su.afk.yummy.tv.feature.details.desktop.utils.episodeJumpListIndex
import su.afk.yummy.tv.feature.details.desktop.utils.isDirectStream
import su.afk.yummy.tv.feature.details.desktop.view.DetailsLibraryBar
import su.afk.yummy.tv.feature.details.desktop.view.DetailsSectionAction
import su.afk.yummy.tv.feature.details.desktop.view.DownloadedEpisodeDialog
import su.afk.yummy.tv.feature.details.desktop.view.EpisodeDownloadDialog
import su.afk.yummy.tv.feature.details.desktop.view.MetaBadge
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.model.DownloadedEpisodeAction
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter
import su.afk.yummy.tv.feature.details.episodes.utils.visibleEpisodeVideos
import su.afk.yummy.tv.feature.details.resources.details_episode_watched_sync_failed
import su.afk.yummy.tv.feature.details.resources.details_full_description
import su.afk.yummy.tv.feature.details.resources.details_mark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_mobile_unmark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_new_search
import su.afk.yummy.tv.feature.details.resources.details_random_anime
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.Locale
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailsDesktopScreen(
    state: DetailsState.State,
    effect: Flow<DetailsState.Effect>,
    onEvent: (DetailsState.Event) -> Unit,
    wide: Boolean,
    fallbackTitle: String,
    fallbackPoster: String?,
    showEpisodes: Boolean,
    pendingEpisode: String?,
    selectedSource: VideoDownloadPreset?,
    episodeFlags: Map<String, EpisodeFlags>,
    heights: suspend (String) -> List<Int>,
    deleteFile: (String) -> Unit,
    playFile: (String) -> Unit,
    completedEpisodes: Map<Pair<String, String>, DownloadedEpisodeAction<String>>,
    onClearSource: () -> Unit,
    onOpenDownloads: () -> Unit,
    episodeInfo: Map<String, AnimeEpisodeInfo>,
    watchLater: Set<String>,
    onRemoveLater: suspend (String) -> Unit,
    onWatchedThrough: suspend (AnimeVideo, List<AnimeVideo>, Boolean) -> Boolean,
    onToggleWatched: suspend (AnimeVideo, List<AnimeVideo>, AnimeWatchProgress?) -> Boolean,
    onAddWatchLater: suspend (AnimeVideo) -> Unit,
    onPlayVideo: (AnimeVideo) -> Unit,
    onDownloadVideo: (AnimeVideo, Int?) -> Unit,
) {
    val listState = rememberLazyListState()
    val details = state.details
    val displayTitle = details?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle
    val displayPoster = details?.poster?.big ?: details?.poster?.medium ?: details?.poster?.small ?: fallbackPoster
    val lastWatchedEpisode = details?.let { state.watchProgress.latestMeaningful(it.id)?.episode }
    val videos = (state.videosState as? VideosUiState.Content)?.videos.orEmpty()
    val filter = state.episodeFilter
    val groups = remember(videos) { videos.groupBy { it.episode.episodeGroupKey() } }
    val sortedVideos = visibleEpisodeVideos(videos, state.watchProgress, filter).sortedByDescending { it.episode == lastWatchedEpisode }
    val orderedSections = state.sections.filter {
        (!state.minimalDetails || it !in setOf(DetailsSectionKind.INFO, DetailsSectionKind.DESCRIPTION, DetailsSectionKind.SCREENSHOTS)) &&
            (it != DetailsSectionKind.SCREENSHOTS || state.screenshots.any { frame -> !frame.url.isNullOrBlank() })
    }.let { if (showEpisodes && DetailsSectionKind.VIDEO !in it) it + DetailsSectionKind.VIDEO else it }
    val headingIndex = 2 + orderedSections.indexOf(DetailsSectionKind.VIDEO).coerceAtLeast(0)
    var episodeJumpDone by remember(details?.id, showEpisodes, pendingEpisode) { mutableStateOf(false) }
    var notice by remember(details?.id) { mutableStateOf<StringResource?>(null) }
    var changing by remember(details?.id) { mutableStateOf(false) }
    var download by remember(details?.id) { mutableStateOf<AnimeVideo?>(null) }
    download?.let { selected ->
        EpisodeDownloadDialog(
            heights = heights,
            selected = selected,
            // A saved preference must not override the dubbing chosen for a repeat download.
            preset = selectedSource.takeUnless {
                (selected.episode.episodeGroupKey() to selected.dubbing) in completedEpisodes
            },
            onClear = onClearSource,
            choices = groups[selected.episode.episodeGroupKey()].orEmpty().filter { it.isDirectStream() && it.iframeUrl.startsWith("http") },
            onDismiss = { download = null },
            onDownload = { video, height -> download = null; onDownloadVideo(video, height) },
        )
    }
    val scope = rememberCoroutineScope()
    var removal by remember { mutableStateOf<String?>(null) }
    state.downloadedEpisode?.let { action ->
        val dismiss = { onEvent(DetailsState.Event.DownloadedEpisodeSelected(null)) }
        DownloadedEpisodeDialog(
            action = action,
            onDismiss = dismiss,
            onPlay = { dismiss(); playFile(action.downloadId) },
            onDelete = { dismiss(); removal = action.downloadId },
            onDownloads = { dismiss(); onOpenDownloads() },
            onDownload = { dismiss(); download = it },
        )
    }
    removal?.let { id ->
        AlertDialog(
            onDismissRequest = { removal = null }, title = { Text(stringResource(Res.string.ep_remove)) },
            confirmButton = {
                Button(onClick = { deleteFile(id); removal = null }, modifier = Modifier.testTag("deleteEpisodeConfirm")) {
                    Text(stringResource(Res.string.downloads_delete))
                }
            }, dismissButton = { TextButton(onClick = { removal = null }) { Text(stringResource(Res.string.downloads_cancel)) } })
    }
    LaunchedEffect(showEpisodes, pendingEpisode, state.videosState, lastWatchedEpisode) {
        if (showEpisodes && !episodeJumpDone) {
            when (state.videosState) {
                is VideosUiState.Content, VideosUiState.Empty -> {
                    listState.scrollToItem(episodeJumpListIndex(sortedVideos.map { it.episode }, pendingEpisode, headingIndex))
                    episodeJumpDone = true
                }

                is VideosUiState.Error -> listState.scrollToItem(headingIndex) // Keep the jump pending for retry.
                VideosUiState.NotLoaded, VideosUiState.Loading -> Unit
            }
        }
    }

    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is DetailsState.Effect.ShareAnime -> {
                    notice = runCatching {
                        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(action.url), null)
                        Res.string.action_copied
                    }.getOrDefault(Res.string.desktop_error)
                }
            }
        }
    }

    BaseDesktopScreen(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = { onEvent(DetailsState.Event.BackSelected) },
                    modifier = Modifier.testTag("back"),
                ) {
                    Icon(DesktopIcons.Back, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(
                    modifier = Modifier.weight(1f),
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = { onEvent(DetailsState.Event.RefreshSelected) }, modifier = Modifier.testTag("detailsRefresh")) {
                    Text(stringResource(Res.string.community_refresh))
                }
                TextButton(onClick = { onEvent(DetailsState.Event.NewSearchSelected) }, modifier = Modifier.testTag("detailsSearch")) {
                    Text(stringResource(DetailsRes.string.details_new_search))
                }
                TextButton(onClick = { onEvent(DetailsState.Event.RandomAnimeSelected) }, modifier = Modifier.testTag("detailsRandom")) {
                    Text(stringResource(DetailsRes.string.details_random_anime))
                }
                TextButton(onClick = { onEvent(DetailsState.Event.ShareSelected) }, enabled = details != null, modifier = Modifier.testTag("copyTitleLink")) {
                    Text(stringResource(Res.string.action_copy_link))
                }
                if (!state.isSignedIn) TextButton(onClick = { onEvent(DetailsState.Event.SignInSelected) }, modifier = Modifier.testTag("detailsLogin")) {
                    Text(stringResource(Res.string.account_login))
                }
            }
            if (state.showSectionsHint) TextButton(
                onClick = { onEvent(DetailsState.Event.SectionsHintDismissed) },
                modifier = Modifier.testTag("hideSectionHint"),
            ) { Text(stringResource(Res.string.action_hints) + " ×") }
            notice?.let { Text(stringResource(it)) }
            if (state.error != null) {
                Text(stringResource(Res.string.desktop_error), color = MaterialTheme.colorScheme.error)
            }
            if (state.isLoading || state.isRefreshing) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.testTag("detailsList").fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            AsyncImage(
                                model = displayPoster,
                                contentDescription = displayTitle,
                                modifier = Modifier
                                    .width(if (wide) 210.dp else 136.dp)
                                    .aspectRatio(0.68f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(enabled = details?.poster != null) { onEvent(DetailsState.Event.PosterClicked) },
                                contentScale = ContentScale.Crop,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    details?.rating?.average?.takeIf { it > 0.0 }?.let { score ->
                                        val bg = when {
                                            score >= 8.0 -> YummySemanticColors.ScoreHigh
                                            score >= 5.0 -> YummySemanticColors.ScoreMid
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                        MetaBadge(
                                            text = "★ ${String.format(Locale.US, "%.1f", score)}",
                                            containerColor = bg,
                                            contentColor = YummySemanticColors.OnScoreBadge,
                                        )
                                    }
                                    details?.year?.takeIf { it > 0 }?.let { MetaBadge(it.toString()) }
                                    details?.type?.takeIf { it.isNotBlank() }?.let { MetaBadge(it) }
                                    details?.status?.takeIf { it.isNotBlank() }?.let { MetaBadge(it) }
                                    details?.episodes?.let { ep ->
                                        val label = listOfNotNull(ep.aired, ep.count).joinToString(" / ")
                                        if (label.isNotBlank()) {
                                            MetaBadge("${stringResource(Res.string.desktop_episodes)}: $label")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    DetailsLibraryBar(
                        details = details,
                        state = state,
                        onEvent = onEvent,
                    )
                }

                orderedSections.forEach { section ->
                    when (section) {
                        DetailsSectionKind.VIDEO -> {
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
                                        onClick = { onEvent(DetailsState.Event.RetrySelected) },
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
                                                selected = filter.ordinal == i, onClick = { onEvent(DetailsState.Event.EpisodeFilterSelected(EpisodeWatchFilter.entries[i])) },
                                                label = { Text(stringResource(label)) }, modifier = Modifier.testTag("episodeFilter_$i")
                                            )
                                        }
                                    }
                                }
                            }

                            itemsIndexed(sortedVideos) { index, video ->
                                val isLast = lastWatchedEpisode != null && video.episode == lastWatchedEpisode
                                val direct = video.isDirectStream()
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isLast) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isLast) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (isLast) {
                                            Icon(
                                                imageVector = DesktopIcons.Player,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "${stringResource(Res.string.desktop_episode)} ${video.episode}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                                Text(
                                                    text = listOf(video.dubbing, video.player).filter { it.isNotBlank() }.joinToString(" · "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val key = video.episode.episodeGroupKey()
                                                episodeFlags[key]?.let { flags ->
                                                    if (flags.filler) Text(stringResource(Res.string.ep_filler))
                                                    if (flags.recap) Text(stringResource(Res.string.ep_recap))
                                                }
                                                val group = groups.getValue(key)
                                                val progress = state.watchProgress.bestFor(group)
                                                val inLater = key in watchLater
                                                var expanded by remember(video.id) { mutableStateOf(false) }
                                                episodeInfo[video.episode]?.let { info ->
                                                    info.title?.let { Text(it) }
                                                    info.description?.takeIf { it.isNotBlank() }?.let { description ->
                                                        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("episodeDescription_$index")) {
                                                            Text(stringResource(if (expanded) Res.string.community_collapse else DetailsRes.string.details_full_description))
                                                        }
                                                        if (expanded) Text(description)
                                                    }
                                                }
                                                TextButton(
                                                    enabled = !changing && details != null && video.episode.isNotBlank(),
                                                    modifier = Modifier.testTag("episodeWatched_$index"),
                                                    onClick = {
                                                        scope.launch {
                                                            changing = true
                                                            try {
                                                                notice = if (runSuspendCatching { onToggleWatched(video, group, progress) }.getOrDefault(false)) null
                                                                else DetailsRes.string.details_episode_watched_sync_failed
                                                            } finally {
                                                                changing = false
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Text(
                                                        stringResource(
                                                            if (progress?.isWatchedProgress() == true)
                                                                DetailsRes.string.details_mobile_unmark_episode_watched else DetailsRes.string.details_mark_episode_watched
                                                        )
                                                    )
                                                }
                                                TextButton(
                                                    enabled = !changing && details != null && video.episode.isNotBlank(),
                                                    modifier = Modifier.testTag("watchLater_$index"),
                                                    onClick = {
                                                        scope.launch {
                                                            changing = true
                                                            try {
                                                                notice = runSuspendCatching {
                                                                    if (inLater) onRemoveLater(video.episode) else onAddWatchLater(video)
                                                                    if (inLater) Res.string.desktop_library_removed else Res.string.desktop_watch_later_added
                                                                }.getOrDefault(Res.string.desktop_watch_later_add_error)
                                                            } finally {
                                                                changing = false
                                                            }
                                                        }
                                                    },
                                                ) { Text(stringResource(if (inLater) Res.string.action_later_remove else Res.string.desktop_watch_later_add)) }
                                            }
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = { onEvent(DetailsState.Event.EpisodeDubbingsSelected(video.episode)) },
                                                    modifier = Modifier.testTag("episodeDubbings_$index"),
                                                    enabled = video.episode.isNotBlank(),
                                                ) { Text(stringResource(Res.string.desktop_episode_dubbings)) }
                                                val seen = state.watchProgress.bestFor(groups.getValue(video.episode.episodeGroupKey()))?.isWatchedProgress() == true
                                                TextButton(enabled = !changing, modifier = Modifier.testTag("watchedThrough_$index"), onClick = {
                                                    scope.launch {
                                                        changing = true
                                                        try {
                                                            if (!runSuspendCatching { onWatchedThrough(video, videos, !seen) }.getOrDefault(false)) {
                                                                notice = DetailsRes.string.details_episode_watched_sync_failed
                                                            }
                                                        } finally {
                                                            changing = false
                                                        }
                                                    }
                                                }) { Text(stringResource(if (seen) Res.string.ep_clear else Res.string.ep_mark)) }
                                                val saved = completedEpisodes[video.episode.episodeGroupKey() to video.dubbing]
                                                if (saved != null) {
                                                    TextButton(
                                                        onClick = { onEvent(DetailsState.Event.DownloadedEpisodeSelected(saved)) },
                                                        modifier = Modifier.testTag("downloaded_$index"),
                                                    ) {
                                                        Text(stringResource(Res.string.download_saved))
                                                    }
                                                } else if (direct && video.iframeUrl.startsWith("http")) {
                                                    OutlinedButton(
                                                        onClick = { download = video },
                                                        modifier = Modifier.testTag("download_$index"),
                                                    ) {
                                                        Icon(DesktopIcons.Downloads, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringResource(Res.string.desktop_download))
                                                    }
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        onPlayVideo(video)
                                                    },
                                                    modifier = Modifier.testTag("episode_$index"),
                                                ) {
                                                    Icon(
                                                        imageVector = DesktopIcons.Player,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(stringResource(Res.string.desktop_play))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        DetailsSectionKind.SCREENSHOTS -> {
                            if (state.screenshots.any { !it.url.isNullOrBlank() }) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onEvent(DetailsState.Event.ScreenshotsSelected) }, modifier = Modifier.testTag("openScreenshots")) {
                                            Text(stringResource(Res.string.details_screenshots), style = MaterialTheme.typography.titleLarge)
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            itemsIndexed(state.screenshots) { index, screenshot ->
                                                if (!screenshot.url.isNullOrBlank()) {
                                                    DesktopScreenshot(
                                                        screenshot = screenshot,
                                                        contentDescription = stringResource(Res.string.details_screenshots),
                                                        modifier = Modifier.width(180.dp).aspectRatio(16f / 9f)
                                                            .clip(MaterialTheme.shapes.medium)
                                                            .clickable { onEvent(DetailsState.Event.ScreenshotSelected(index)) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        DetailsSectionKind.DESCRIPTION -> item {
                            details?.description?.takeIf { it.isNotBlank() }?.let { Text(it) }
                        }

                        else -> item {
                            if (details != null) DetailsSectionAction(section, details, onEvent)
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
