package su.afk.yummy.tv.feature.details.ui.desktop.episodes.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.core.utils.kodik.kodikThumbnailIframeUrl
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadStatusKey
import su.afk.yummy.tv.feature.details.ui.desktop.episodes.view.card.EpisodeCardActionsRow
import su.afk.yummy.tv.feature.details.ui.desktop.episodes.view.card.EpisodeCardThumbnail
import su.afk.yummy.tv.feature.details.ui.desktop.utils.isDirectStream
import java.util.Locale

/**
 * TV-карточка серии 16:9 (`episodes.webp`) с зелёной точкой просмотренного статуса,
 * полоской прогресса, таймкодом, названием, озвучкой и компактной строкой действий.
 */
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
    val isWatched = progress?.isWatchedProgress() == true
    val progressFraction = if (progress != null && progress.durationMs > 0L) {
        (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    val inLater = video.episode.episodeGroupKey() in state.watchLaterEpisodes
    val status = state.downloadStatuses[video.toDownloadStatusKey()]
    val direct = video.isDirectStream() && video.iframeUrl.startsWith("http")
    val sources = group.filter { it.isDirectStream() && it.iframeUrl.startsWith("http") }

    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            hovered -> MaterialTheme.colorScheme.primary
            isLast -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else -> Color.Transparent
        },
        animationSpec = tween(150),
    )

    val info = state.episodeInfo[video.episode]
    val thumbnail = remember(state.animeId, video.episode, group, state.bestDubbing) {
        EpisodeThumbnail(
            iframeUrl = group.kodikThumbnailIframeUrl(state.bestDubbing).orEmpty(),
            animeId = state.animeId,
            episode = video.episode,
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .hoverable(interactionSource),
        shape = MaterialTheme.shapes.medium,
        color = if (hovered) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(if (hovered || isLast) 2.dp else 0.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Верхняя 16:9 зона воспроизведения серии
            EpisodeCardThumbnail(
                index = index,
                episode = video.episode,
                thumbnail = thumbnail,
                hovered = hovered,
                isLast = isLast,
                isWatched = isWatched,
                progressFraction = progressFraction,
                flags = state.episodeFlags[video.episode.episodeGroupKey()],
                interactionSource = interactionSource,
                onPlayClick = { onEvent(EpisodesState.Event.PlaySelected(video)) },
            )

            // Нижний информационный блок
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${stringResource(Res.string.desktop_episode)} ${video.episode}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (progress != null && progress.durationMs > 0L) {
                        Text(
                            text = "${formatMs(progress.positionMs)} / ${formatMs(progress.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isWatched) {
                                YummySemanticColors.StatusCompleted
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                val epTitle = info?.title?.takeIf { it.isNotBlank() }
                val sourceMeta = listOf(video.dubbing, video.player).filter { it.isNotBlank() }.joinToString(" · ")
                Text(
                    text = epTitle ?: sourceMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (epTitle != null && sourceMeta.isNotBlank()) {
                    Text(
                        text = sourceMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                info?.description?.takeIf { it.isNotBlank() }?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("episodeDescription_$index"),
                    )
                }

                state.downloadErrors[video.episode.episodeGroupKey()]?.let { error ->
                    TextButton(
                        onClick = { onEvent(EpisodesState.Event.DownloadErrorDismissed(video.episode)) },
                        modifier = Modifier.testTag("downloadError_$index"),
                    ) {
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }

                // Компактная строка действий: Озвучки · Скачать/Сохранено · Ещё (⋯)
                EpisodeCardActionsRow(
                    index = index,
                    video = video,
                    group = group,
                    sources = sources,
                    direct = direct,
                    status = status,
                    isWatched = isWatched,
                    inLater = inLater,
                    onDubbings = onDubbings,
                    onEvent = onEvent,
                )
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
