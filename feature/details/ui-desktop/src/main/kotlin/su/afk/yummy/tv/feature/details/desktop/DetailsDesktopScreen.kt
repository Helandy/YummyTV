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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_browser
import su.afk.yummy.tv.core.designsystem.desktop.desktop_download
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode_dubbings
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_hint
import su.afk.yummy.tv.core.designsystem.desktop.desktop_play
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_add
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_added
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_add_error
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.desktop.utils.isDirectStream
import su.afk.yummy.tv.feature.details.desktop.utils.episodeJumpListIndex
import su.afk.yummy.tv.feature.details.desktop.view.DetailsLibraryBar
import su.afk.yummy.tv.feature.details.desktop.view.MetaBadge
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import java.util.Locale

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
    onAddWatchLater: suspend (AnimeVideo) -> Unit,
    onPlayVideo: (AnimeVideo) -> Unit,
    onDownloadVideo: (AnimeVideo) -> Unit,
) {
    val handler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val details = state.details
    val displayTitle = details?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle
    val displayPoster = details?.poster?.big ?: details?.poster?.medium ?: details?.poster?.small ?: fallbackPoster
    val lastWatchedEpisode = details?.let { state.watchProgress.latestMeaningful(it.id)?.episode }
    val videos = (state.videosState as? VideosUiState.Content)?.videos.orEmpty()
    val sortedVideos = videos.sortedByDescending { it.episode == lastWatchedEpisode }
    var episodeJumpDone by remember(details?.id, showEpisodes, pendingEpisode) { mutableStateOf(false) }
    var watchLaterResult by remember(details?.id) { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(showEpisodes, pendingEpisode, state.videosState, lastWatchedEpisode) {
        if (showEpisodes && !episodeJumpDone) {
            when (state.videosState) {
                is VideosUiState.Content, VideosUiState.Empty -> {
                    listState.scrollToItem(episodeJumpListIndex(sortedVideos.map { it.episode }, pendingEpisode))
                    episodeJumpDone = true
                }
                is VideosUiState.Error -> listState.scrollToItem(2) // Keep the jump pending for retry.
                VideosUiState.NotLoaded, VideosUiState.Loading -> Unit
            }
        }
    }

    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is DetailsState.Effect.ShareAnime -> runCatching { handler.openUri(action.url) }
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
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            watchLaterResult?.let { success ->
                Text(stringResource(if (success) Res.string.desktop_watch_later_added else Res.string.desktop_watch_later_add_error))
            }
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
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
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
                                details?.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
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

                        is VideosUiState.Content -> Unit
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
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                            }
                            OutlinedButton(
                                onClick = { onEvent(DetailsState.Event.EpisodeDubbingsSelected(video.episode)) },
                                modifier = Modifier.testTag("episodeDubbings_$index"),
                                enabled = video.episode.isNotBlank(),
                            ) { Text(stringResource(Res.string.desktop_episode_dubbings)) }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        watchLaterResult = try {
                                            onAddWatchLater(video)
                                            true
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            false
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("watchLater_$index"),
                                enabled = details != null && video.episode.isNotBlank(),
                            ) { Text(stringResource(Res.string.desktop_watch_later_add)) }
                            if (direct) {
                                OutlinedButton(
                                    onClick = { onDownloadVideo(video) },
                                    modifier = Modifier.testTag("download_$index"),
                                ) {
                                    Icon(DesktopIcons.Downloads, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(Res.string.desktop_download))
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (direct) {
                                        onPlayVideo(video)
                                    } else {
                                        val url = if (video.iframeUrl.startsWith("//")) "https:${video.iframeUrl}" else video.iframeUrl
                                        runCatching { handler.openUri(url) }
                                    }
                                },
                                modifier = Modifier.testTag("episode_$index"),
                            ) {
                                Icon(
                                    imageVector = if (direct) DesktopIcons.Player else DesktopIcons.OpenExternal,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(if (direct) Res.string.desktop_play else Res.string.desktop_browser))
                            }
                        }
                    }
                }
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
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
