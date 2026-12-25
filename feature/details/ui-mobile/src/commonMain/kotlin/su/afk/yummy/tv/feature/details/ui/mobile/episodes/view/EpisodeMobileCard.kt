package su.afk.yummy.tv.feature.details.ui.mobile.episodes.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileExpandableErrorBanner
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchStatus
import su.afk.yummy.tv.feature.details.episodes.utils.durationLabel
import su.afk.yummy.tv.feature.details.ui.mobile.episodes.utils.isDownloadBusy
import su.afk.yummy.tv.feature.details.ui.mobile.episodes.utils.isPaused
import su.afk.yummy.tv.feature.details.ui.mobile.view.DetailsMediaCard
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_download_resolving_quality
import su.afk.yummy.tv.feature.details.resources.details_episode_number
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_badge
import su.afk.yummy.tv.feature.details.resources.details_mobile_download_quality_prompt
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_actions_action
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_description_collapse
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_description_expand
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_download_action
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_download_error_unknown
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_download_paused
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_download_progress
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_download_queued
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_download_queued_progress
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_download_restart_action
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_downloaded_action
import su.afk.yummy.tv.feature.details.resources.details_mobile_episode_open_downloads_action
import kotlin.math.roundToInt

private val InProgressColor = YummySemanticColors.InProgress
private val DownloadErrorColor = YummySemanticColors.RatingBadgeLow
private val DownloadResolvingColor = Color(0xFFFFC107)

@Composable
internal fun EpisodeMobileCard(
    video: AnimeVideo,
    episodeNumber: String = video.episode,
    watchStatus: EpisodeWatchStatus,
    isInWatchLater: Boolean,
    flags: EpisodeFlags?,
    thumbnail: EpisodeThumbnail?,
    episodeTitle: String?,
    episodeDescription: String?,
    descriptionExpanded: Boolean,
    downloadStatus: EpisodesState.EpisodeDownloadUiState?,
    downloadErrorMessage: String?,
    downloadResolving: Boolean,
    downloadAwaitingQualitySelection: Boolean,
    onToggleDescription: () -> Unit,
    onDownloadClick: () -> Unit,
    onOpenDownloadsClick: () -> Unit,
    onDismissDownloadError: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val effectiveDownloadError = downloadErrorMessage?.takeIf { it.isNotBlank() }
        ?: downloadStatus
            ?.takeIf { it.status == EpisodesState.EpisodeDownloadUiStatus.Failed }
            ?.errorMessage
            ?.takeIf { it.isNotBlank() }
    val hasDownloadError = downloadStatus?.status == EpisodesState.EpisodeDownloadUiStatus.Failed ||
        !downloadErrorMessage.isNullOrBlank()
    val downloadStatusText = downloadStatusText(
        status = downloadStatus,
        hasTransientError = !downloadErrorMessage.isNullOrBlank(),
        resolving = downloadResolving,
        awaitingQualitySelection = downloadAwaitingQualitySelection,
    )
    val downloadStatusColor = when {
        downloadResolving || downloadAwaitingQualitySelection -> DownloadResolvingColor
        hasDownloadError -> DownloadErrorColor
        else -> MaterialTheme.colorScheme.primary
    }
    DetailsMediaCard(
        title = stringResource(Res.string.details_episode_number, episodeNumber),
        subtitle = watchStatus.durationLabel(video.durationSeconds),
        subtitleColor = if (watchStatus == EpisodeWatchStatus.None) {
            Color.Unspecified
        } else {
            InProgressColor
        },
        secondaryFooterText = downloadStatusText,
        secondaryFooterTextColor = downloadStatusColor,
        imageModel = thumbnail,
        badge = episodeNumber,
        placeholderText = episodeNumber,
        mediaProgress = (watchStatus as? EpisodeWatchStatus.InProgress)?.progress,
        subtitleAtBottom = true,
        mediaTopEndContent = if (watchStatus == EpisodeWatchStatus.None && !isInWatchLater && flags == null) {
            null
        } else {
            {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (flags != null) EpisodeMobileFlagBadge(flags)
                    if (isInWatchLater) EpisodeMobileWatchLaterIndicator()
                    EpisodeMobileWatchIndicator(watchStatus = watchStatus)
                }
            }
        },
        trailingAction = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EpisodeActionsButton(onClick = onLongClick)
                EpisodeDownloadButton(
                    status = downloadStatus,
                    resolving = downloadResolving,
                    awaitingQualitySelection = downloadAwaitingQualitySelection,
                    onClick = onDownloadClick,
                    onOpenDownloadsClick = onOpenDownloadsClick,
                )
            }
        },
        bottomContent = {
            Column(modifier = Modifier.fillMaxWidth()) {
                MobileExpandableErrorBanner(
                    message = effectiveDownloadError,
                    onDismiss = onDismissDownloadError,
                )
                if (!episodeTitle.isNullOrBlank() || !episodeDescription.isNullOrBlank()) {
                    EpisodeInfoBlock(
                        title = episodeTitle?.takeIf { it.isNotBlank() },
                        description = episodeDescription?.takeIf { it.isNotBlank() },
                        expanded = descriptionExpanded,
                        onToggle = onToggleDescription,
                    )
                }
            }
        },
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

/** Название и описание серии со сворачиванием; тап по блоку не запускает воспроизведение. */
@Composable
private fun EpisodeInfoBlock(
    title: String?,
    description: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    // Переполнение защёлкиваем: в раскрытом виде maxLines не ограничен и hasVisualOverflow всегда false.
    var canExpand by remember(description) { mutableStateOf(false) }
    val toggleable = description != null && (canExpand || expanded)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (toggleable) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(start = 12.dp, end = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 6.dp),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { layout ->
                        if (!expanded && layout.hasVisualOverflow) canExpand = true
                    },
                )
            }
        }
        if (toggleable) {
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) {
                        Res.string.details_mobile_episode_description_collapse
                    } else {
                        Res.string.details_mobile_episode_description_expand
                    },
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

/** Троеточие — то же меню действий над серией, что и по долгому нажатию на карточку. */
@Composable
private fun EpisodeActionsButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.MoreVert,
            contentDescription = stringResource(Res.string.details_mobile_episode_actions_action),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EpisodeDownloadButton(
    status: EpisodesState.EpisodeDownloadUiState?,
    resolving: Boolean,
    awaitingQualitySelection: Boolean,
    onClick: () -> Unit,
    onOpenDownloadsClick: () -> Unit,
) {
    val waitingForUser = resolving || awaitingQualitySelection
    val inProgress = status.isDownloadBusy() || status.isPaused()
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            enabled = !waitingForUser,
            onClick = if (inProgress) onOpenDownloadsClick else onClick,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                waitingForUser ->
                    Icon(
                        imageVector = Icons.Filled.HourglassEmpty,
                        contentDescription = stringResource(
                            if (resolving) {
                                Res.string.details_download_resolving_quality
                            } else {
                                Res.string.details_mobile_download_quality_prompt
                            },
                        ),
                        tint = DownloadResolvingColor,
                    )

                inProgress ->
                    Icon(
                        imageVector = Icons.Filled.Storage,
                        contentDescription = stringResource(Res.string.details_mobile_episode_open_downloads_action),
                    )

                status?.status == EpisodesState.EpisodeDownloadUiStatus.Downloaded ->
                    Icon(
                        imageVector = Icons.Filled.Storage,
                        contentDescription = stringResource(Res.string.details_mobile_episode_downloaded_action),
                    )

                status?.status == EpisodesState.EpisodeDownloadUiStatus.Failed ->
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = stringResource(Res.string.details_mobile_episode_download_restart_action),
                    )

                else ->
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = stringResource(Res.string.details_mobile_episode_download_action),
                    )
            }
        }

        if (status.isDownloadBusy()) {
            LinearProgressIndicator(
                progress = { status?.progress ?: 0f },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = 30.dp, height = 3.dp)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun downloadStatusText(
    status: EpisodesState.EpisodeDownloadUiState?,
    hasTransientError: Boolean,
    resolving: Boolean,
    awaitingQualitySelection: Boolean,
): String? {
    val uiStatus = status?.status
    return when {
        resolving -> stringResource(Res.string.details_download_resolving_quality)
        awaitingQualitySelection -> stringResource(Res.string.details_mobile_download_quality_prompt)

        // Нет слота загрузки: «0%» означало бы, что серия уже качается.
        uiStatus == EpisodesState.EpisodeDownloadUiStatus.Queued -> {
            val percent = (status.progress.coerceIn(0f, 1f) * 100).roundToInt()
            if (percent == 0) {
                stringResource(Res.string.details_mobile_episode_download_queued)
            } else {
                stringResource(Res.string.details_mobile_episode_download_queued_progress, percent)
            }
        }

        uiStatus == EpisodesState.EpisodeDownloadUiStatus.Downloading -> {
            val percent = (status.progress.coerceIn(0f, 1f) * 100).roundToInt()
            stringResource(Res.string.details_mobile_episode_download_progress, percent)
        }

        uiStatus == EpisodesState.EpisodeDownloadUiStatus.Paused -> {
            val percent = (status.progress.coerceIn(0f, 1f) * 100).roundToInt()
            stringResource(Res.string.details_mobile_episode_download_paused, percent)
        }

        uiStatus == EpisodesState.EpisodeDownloadUiStatus.Downloaded ->
            stringResource(Res.string.details_mobile_episode_downloaded_action)

        uiStatus == EpisodesState.EpisodeDownloadUiStatus.Failed || hasTransientError ->
            stringResource(Res.string.details_mobile_episode_download_error_unknown)

        else -> null
    }
}

/** Серия отложена вручную — закладка в акцентном цвете, чтобы не путаться с белым «просмотрено». */
@Composable
private fun EpisodeMobileWatchLaterIndicator() {
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(Color.Black.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Bookmark,
            contentDescription = stringResource(Res.string.details_episode_watch_later_badge),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun EpisodeMobileWatchIndicator(
    watchStatus: EpisodeWatchStatus,
) {
    when (watchStatus) {
        EpisodeWatchStatus.None -> Unit
        is EpisodeWatchStatus.InProgress -> Box(
            modifier = Modifier
                .size(8.dp)
                .background(InProgressColor, CircleShape),
        )

        is EpisodeWatchStatus.Watched -> Box(
            modifier = Modifier
                .size(24.dp)
                .background(Color.Black.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.VisibilityOff,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
