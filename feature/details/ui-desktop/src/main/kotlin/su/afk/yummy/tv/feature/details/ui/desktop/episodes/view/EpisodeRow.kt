package su.afk.yummy.tv.feature.details.ui.desktop.episodes.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.core.utils.kodik.kodikThumbnailIframeUrl
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.action_later_remove
import su.afk.yummy.tv.core.designsystem.desktop.desktop_download
import su.afk.yummy.tv.core.designsystem.desktop.desktop_downloads
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode_dubbings
import su.afk.yummy.tv.core.designsystem.desktop.desktop_watch_later_add
import su.afk.yummy.tv.core.designsystem.desktop.download_saved
import su.afk.yummy.tv.core.designsystem.desktop.ep_clear
import su.afk.yummy.tv.core.designsystem.desktop.ep_filler
import su.afk.yummy.tv.core.designsystem.desktop.ep_mark
import su.afk.yummy.tv.core.designsystem.desktop.ep_recap
import su.afk.yummy.tv.core.designsystem.desktop.episode_more
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadStatusKey
import su.afk.yummy.tv.feature.details.ui.desktop.utils.isDirectStream
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_mark_episode_watched
import su.afk.yummy.tv.feature.details.resources.details_mobile_unmark_episode_watched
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ),
                    )
                    .pointerHoverIcon(PointerIcon.Hand)
                    .testTag("episode_$index")
                    .clickable(interactionSource = interactionSource, indication = null) {
                        onEvent(EpisodesState.Event.PlaySelected(video))
                    },
            ) {
                // Номер серии как плейсхолдер, пока кадр грузится или отсутствует
                Text(
                    text = video.episode,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.align(Alignment.Center),
                )

                // Кадр серии (TMDB → статическое зеркало AVIF → Kodik)
                AsyncImage(
                    model = thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Лёгкое затемнение при наведении + кнопка воспроизведения
                if (hovered) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f)),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (hovered || isLast) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                            } else {
                                Color.Black.copy(alpha = 0.45f)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = DesktopIcons.PlayFilled,
                        contentDescription = null,
                        tint = if (hovered || isLast) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Бейджи филлер / рекап слева сверху
                val flags = state.episodeFlags[video.episode.episodeGroupKey()]
                if (flags != null && (flags.filler || flags.recap)) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (flags.filler) {
                            EpisodeFlagPill(stringResource(Res.string.ep_filler))
                        }
                        if (flags.recap) {
                            EpisodeFlagPill(stringResource(Res.string.ep_recap))
                        }
                    }
                }

                // Зелёная точка просмотренной серии справа сверху (как в TV `episodes.webp`)
                if (isWatched) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(YummySemanticColors.StatusCompleted),
                    )
                }

                // Линия прогресса внизу кадра
                if (progressFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.22f),
                    )
                }
            }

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
                            color = if (isWatched) YummySemanticColors.StatusCompleted else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Компактная строка действий: Озвучки · Скачать/Сохранено · Ещё (⋯)
                val dubbingsLabel = stringResource(Res.string.desktop_episode_dubbings)
                val savedLabel = stringResource(Res.string.download_saved)
                val downloadsLabel = stringResource(Res.string.desktop_downloads)
                val downloadLabel = stringResource(Res.string.desktop_download)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DesktopTonalPill(
                        text = dubbingsLabel,
                        onClick = onDubbings,
                        enabled = video.episode.isNotBlank(),
                        height = 32.dp,
                        modifier = Modifier.testTag("episodeDubbings_$index"),
                    )

                    if (status?.status == EpisodesState.EpisodeDownloadUiStatus.Downloaded) {
                        DesktopTonalPill(
                            text = savedLabel,
                            icon = DesktopIcons.Check,
                            onClick = { onEvent(EpisodesState.Event.DownloadedEpisodeSelected(sources, status)) },
                            height = 32.dp,
                            containerColor = YummySemanticColors.StatusCompleted.copy(alpha = 0.22f),
                            contentColor = YummySemanticColors.StatusCompleted,
                            borderColor = YummySemanticColors.StatusCompleted.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("downloaded_$index"),
                        )
                    } else if (status != null && status.status != EpisodesState.EpisodeDownloadUiStatus.Failed) {
                        DesktopTonalPill(
                            text = downloadsLabel,
                            icon = DesktopIcons.Downloads,
                            onClick = { onEvent(EpisodesState.Event.OpenDownloadsScreenSelected) },
                            height = 32.dp,
                            modifier = Modifier.testTag("downloadQueue_$index"),
                        )
                    } else if (direct) {
                        DesktopTonalPill(
                            text = downloadLabel,
                            icon = DesktopIcons.Downloads,
                            onClick = { onEvent(EpisodesState.Event.EpisodeDownloadSelected(sources)) },
                            height = 32.dp,
                            modifier = Modifier.testTag("download_$index"),
                        )
                    }

                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        var menuOpen by remember(video.id) { mutableStateOf(false) }
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier
                                .size(32.dp)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("episodeMenu_$index"),
                        ) {
                            Icon(
                                imageVector = DesktopIcons.MoreHoriz,
                                contentDescription = stringResource(Res.string.episode_more),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                enabled = video.episode.isNotBlank(),
                                modifier = Modifier.testTag("episodeWatched_$index"),
                                text = {
                                    Text(
                                        stringResource(
                                            if (isWatched) {
                                                DetailsRes.string.details_mobile_unmark_episode_watched
                                            } else {
                                                DetailsRes.string.details_mark_episode_watched
                                            },
                                        ),
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    onEvent(EpisodesState.Event.ToggleWatched(group))
                                },
                            )
                            DropdownMenuItem(
                                enabled = video.episode.isNotBlank(),
                                modifier = Modifier.testTag("watchLater_$index"),
                                text = {
                                    Text(
                                        stringResource(
                                            if (inLater) Res.string.action_later_remove else Res.string.desktop_watch_later_add,
                                        ),
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    onEvent(EpisodesState.Event.ToggleLater(group))
                                },
                            )
                            DropdownMenuItem(
                                modifier = Modifier.testTag("watchedThrough_$index"),
                                text = {
                                    Text(stringResource(if (isWatched) Res.string.ep_clear else Res.string.ep_mark))
                                },
                                onClick = {
                                    menuOpen = false
                                    onEvent(EpisodesState.Event.ToggleWatchedThrough(group))
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeFlagPill(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.72f),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
