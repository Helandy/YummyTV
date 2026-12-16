package su.afk.yummy.tv.feature.videodownload.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFolderUpload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.FallbackAsyncImage
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobileExpandableErrorBanner
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailModels
import su.afk.yummy.tv.core.utils.episode.episodeThumbnailOf
import su.afk.yummy.tv.core.utils.formatting.millisToClockTime
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.feature.videodownload.mobile.utils.balancerLabel
import su.afk.yummy.tv.feature.videodownload.mobile.utils.canPause
import su.afk.yummy.tv.feature.videodownload.mobile.utils.diskSizeText
import su.afk.yummy.tv.feature.videodownload.mobile.utils.dubbingLabel
import su.afk.yummy.tv.feature.videodownload.mobile.utils.errorText
import su.afk.yummy.tv.feature.videodownload.mobile.utils.hasProgressIndicator
import su.afk.yummy.tv.feature.videodownload.mobile.utils.isActive
import su.afk.yummy.tv.feature.videodownload.mobile.utils.statusText
import su.afk.yummy.tv.feature.videodownload.mobile.utils.visibleProgress
import su.afk.yummy.tv.feature.videodownload.model.VideoDownloadWatchProgress
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_delete
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_dubbing
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_quality_balancer
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_watch_progress
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_watched
import su.afk.yummy.tv.feature.videodownload.resources.video_download_pause
import su.afk.yummy.tv.feature.videodownload.resources.video_download_restart
import su.afk.yummy.tv.feature.videodownload.resources.video_download_resume
import su.afk.yummy.tv.feature.videodownload.resources.video_export_cancel
import su.afk.yummy.tv.feature.videodownload.resources.video_export_item
private val DownloadActiveColor = YummySemanticColors.InProgress

@Composable
internal fun VideoDownloadMobileCard(
    item: VideoDownloadItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExport: () -> Unit,
    onCancelExport: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    waitingForWifi: Boolean = false,
    watchProgress: VideoDownloadWatchProgress? = null,
    flags: EpisodeFlags? = null,
) {
    val imageModels = episodeThumbnailModels(
        thumbnail = episodeThumbnailOf(item.animeId, item.episode, item.screenshotUrl),
        posterUrls = listOfNotNull(item.posterUrl.takeIf { it.isNotBlank() }),
    )
    val statusText = item.statusText(waitingForWifi)
    val errorText = item.errorText()
    val diskSizeText = item.diskSizeText()
    val statusColor = when {
        item.status == VideoDownloadStatus.Failed ||
            item.exportStatus == VideoExportStatus.Failed -> MaterialTheme.colorScheme.error

        else -> DownloadActiveColor
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = item.status == VideoDownloadStatus.Downloaded, onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(0.42f)
                    .aspectRatio(1.45f)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.episode,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White.copy(alpha = 0.15f),
                )
                FallbackAsyncImage(
                    models = imageModels,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Text(
                    text = item.episode,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
                if (flags != null) {
                    VideoDownloadEpisodeFlagBadge(
                        flags = flags,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                    )
                }
                // Зелёная точка: серия уже выгружена в папку экспорта
                if (item.exportStatus == VideoExportStatus.Exported) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(10.dp)
                            .background(DownloadActiveColor, CircleShape),
                    )
                }
                if (watchProgress != null && !item.hasProgressIndicator) {
                    LinearProgressIndicator(
                        progress = { watchProgress.fraction },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                    )
                }
                if (item.hasProgressIndicator) {
                    LinearProgressIndicator(
                        progress = { item.visibleProgress.coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(0.58f)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = stringResource(
                            Res.string.video_download_item_dubbing,
                            item.dubbingLabel(),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            Res.string.video_download_item_quality_balancer,
                            item.playerName.balancerLabel(),
                            item.qualityLabel,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!diskSizeText.isNullOrBlank()) {
                        Text(
                            text = diskSizeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!statusText.isNullOrBlank()) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (watchProgress != null) {
                        Text(
                            text = if (watchProgress.isWatched) {
                                stringResource(Res.string.video_download_item_watched)
                            } else {
                                stringResource(
                                    Res.string.video_download_item_watch_progress,
                                    watchProgress.positionMs.millisToClockTime(),
                                    watchProgress.durationMs.millisToClockTime(),
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DownloadActiveColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (item.status == VideoDownloadStatus.Failed) {
                        IconButton(onClick = onRestart, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = stringResource(Res.string.video_download_restart),
                            )
                        }
                    }
                    if (item.status.canPause) {
                        IconButton(onClick = onPause, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(Res.string.video_download_pause),
                            )
                        }
                    }
                    if (item.status == VideoDownloadStatus.Paused) {
                        IconButton(onClick = onResume, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = stringResource(Res.string.video_download_resume),
                            )
                        }
                    }
                    if (item.status == VideoDownloadStatus.Downloaded) {
                        if (item.exportStatus.isActive) {
                            IconButton(onClick = onCancelExport, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(
                                        Res.string.video_export_cancel,
                                    ),
                                )
                            }
                        } else {
                            IconButton(onClick = onExport, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Filled.DriveFolderUpload,
                                    contentDescription = stringResource(
                                        Res.string.video_export_item,
                                    ),
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(Res.string.video_download_delete),
                        )
                    }
                }
            }
        }
        MobileExpandableErrorBanner(
            message = errorText,
            onDismiss = onDismissError,
        )
    }
}
