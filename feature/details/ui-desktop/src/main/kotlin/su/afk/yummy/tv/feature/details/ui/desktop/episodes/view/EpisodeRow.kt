package su.afk.yummy.tv.feature.details.ui.desktop.episodes.view

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import su.afk.yummy.tv.core.designsystem.desktop.episode_more
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.action_later_remove
import su.afk.yummy.tv.core.designsystem.desktop.community_collapse
import su.afk.yummy.tv.core.designsystem.desktop.desktop_download
import su.afk.yummy.tv.core.designsystem.desktop.desktop_downloads
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode_dubbings
import su.afk.yummy.tv.core.designsystem.desktop.desktop_play
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_add
import su.afk.yummy.tv.core.designsystem.desktop.download_saved
import su.afk.yummy.tv.core.designsystem.desktop.ep_clear
import su.afk.yummy.tv.core.designsystem.desktop.ep_filler
import su.afk.yummy.tv.core.designsystem.desktop.ep_mark
import su.afk.yummy.tv.core.designsystem.desktop.ep_recap
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.feature.details.ui.desktop.episodes.view.EpisodeRow
import su.afk.yummy.tv.feature.details.ui.desktop.utils.isDirectStream
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadStatusKey
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_full_description
import su.afk.yummy.tv.feature.details.resources.details_mark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_mobile_unmark_episode_watched

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EpisodeRow(
    index: Int,
    video: AnimeVideo,
    group: List<AnimeVideo>,
    isLast: Boolean,
    state: EpisodesState.State,
    onEvent: (EpisodesState.Event) -> Unit,
    onDubbings: () -> Unit,
) {

    val progress = state.watchProgress.bestFor(group)
    val inLater = video.episode.episodeGroupKey() in state.watchLaterEpisodes
    val status = state.downloadStatuses[video.toDownloadStatusKey()]
    val direct = video.isDirectStream() && video.iframeUrl.startsWith("http")
    val sources = group.filter { it.isDirectStream() && it.iframeUrl.startsWith("http") }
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp),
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
                val key = video.episode.episodeGroupKey()
                state.episodeFlags[key]?.let { flags ->
                    if (flags.filler) Text(stringResource(Res.string.ep_filler))
                    if (flags.recap) Text(stringResource(Res.string.ep_recap))
                }


                var expanded by remember(video.id) { mutableStateOf(false) }
                state.episodeInfo[video.episode]?.let { info ->
                    info.title?.let { Text(it) }
                    info.description?.takeIf { it.isNotBlank() }?.let { description ->
                        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("episodeDescription_$index")) {
                            Text(stringResource(if (expanded) Res.string.community_collapse else DetailsRes.string.details_full_description))
                        }
                        if (expanded) Text(description)
                    }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(0.73f),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            ) {
                Box {
                    var menuOpen by remember(video.id) { mutableStateOf(false) }
                    TextButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.testTag("episodeMenu_$index"),
                    ) { Text(stringResource(Res.string.episode_more)) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        TextButton(
                            enabled = video.episode.isNotBlank(),
                            modifier = Modifier.testTag("episodeWatched_$index"),
                            onClick = {
                                menuOpen = false
                                onEvent(EpisodesState.Event.ToggleWatched(group))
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
                            enabled = video.episode.isNotBlank(),
                            modifier = Modifier.testTag("watchLater_$index"),
                            onClick = {
                                menuOpen = false
                                onEvent(EpisodesState.Event.ToggleLater(group))
                            },
                        ) { Text(stringResource(if (inLater) Res.string.action_later_remove else Res.string.desktop_watch_later_add)) }
                        val seen = progress?.isWatchedProgress() == true
                        TextButton(modifier = Modifier.testTag("watchedThrough_$index"), onClick = {
                                menuOpen = false
                                onEvent(EpisodesState.Event.ToggleWatchedThrough(group))
                        }) { Text(stringResource(if (seen) Res.string.ep_clear else Res.string.ep_mark)) }
                    }
                }
                OutlinedButton(
                    onClick = { onDubbings() },
                    modifier = Modifier.testTag("episodeDubbings_$index"),
                    enabled = video.episode.isNotBlank(),
                ) { Text(stringResource(Res.string.desktop_episode_dubbings)) }
                state.downloadErrors[video.episode.episodeGroupKey()]?.let { error ->
                    TextButton(
                        onClick = { onEvent(EpisodesState.Event.DownloadErrorDismissed(video.episode)) },
                        modifier = Modifier.testTag("downloadError_$index"),
                    ) { Text(error, color = MaterialTheme.colorScheme.error) }
                }
                if (status?.status == EpisodesState.EpisodeDownloadUiStatus.Downloaded) {
                    TextButton(
                        onClick = { onEvent(EpisodesState.Event.DownloadedEpisodeSelected(sources, status)) },
                        modifier = Modifier.testTag("downloaded_$index"),
                    ) {
                        Text(stringResource(Res.string.download_saved))
                    }
                } else if (status != null && status.status != EpisodesState.EpisodeDownloadUiStatus.Failed) {
                    TextButton(
                        onClick = { onEvent(EpisodesState.Event.OpenDownloadsScreenSelected) },
                        modifier = Modifier.testTag("downloadQueue_$index"),
                    ) { Text(stringResource(Res.string.desktop_downloads)) }
                } else if (direct) {
                    OutlinedButton(
                        onClick = { onEvent(EpisodesState.Event.EpisodeDownloadSelected(sources)) },
                        modifier = Modifier.testTag("download_$index"),
                    ) {
                        Icon(DesktopIcons.Downloads, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.desktop_download))
                    }
                }
                FilledTonalButton(
                    onClick = {
                        onEvent(EpisodesState.Event.PlaySelected(video))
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
