package su.afk.yummy.tv.feature.videodownload.ui.mobile.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.FallbackAsyncImage
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.feature.videodownload.model.VideoDownloadGroup
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_actions
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_collapse
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_delete_downloaded
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_episodes
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_expand
import su.afk.yummy.tv.feature.videodownload.resources.video_download_group_summary
import su.afk.yummy.tv.feature.videodownload.resources.video_download_open_details
import su.afk.yummy.tv.feature.videodownload.ui.mobile.utils.formatDiskSize
import su.afk.yummy.tv.feature.videodownload.ui.mobile.utils.visibleProgress
import su.afk.yummy.tv.feature.videodownload.utils.isInProgress

/** Сериал в списке скачанного: заголовок со сводкой и раскрывающийся список его серий. */
@Composable
internal fun VideoDownloadGroupCard(
    group: VideoDownloadGroup<VideoDownloadItem>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDetailsClick: () -> Unit,
    onDeleteDownloadedClick: () -> Unit,
    modifier: Modifier = Modifier,
    episodes: @Composable ColumnScope.() -> Unit,
) {
    val downloadedCount = group.episodes.count { it.status == VideoDownloadStatus.Downloaded }
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FallbackAsyncImage(
                models = listOfNotNull(group.posterUrl.takeIf { it.isNotBlank() }),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 56.dp, height = 80.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        Res.string.video_download_group_summary,
                        pluralStringResource(
                            Res.plurals.video_download_group_episodes,
                            group.episodeCount,
                            group.episodeCount,
                        ),
                        group.occupiedBytes.formatDiskSize(),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (group.activeCount > 0) {
                    val active = group.episodes.filter { it.isInProgress }
                    LinearProgressIndicator(
                        progress = { active.map { it.visibleProgress }.average().toFloat().coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    enabled = group.animeId > 0 || downloadedCount > 0,
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(Res.string.video_download_group_actions),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    if (group.animeId > 0) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.video_download_open_details)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDetailsClick()
                            },
                        )
                    }
                    if (downloadedCount > 0) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(
                                        Res.string.video_download_group_delete_downloaded,
                                        downloadedCount,
                                    ),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteDownloadedClick()
                            },
                        )
                    }
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) Res.string.video_download_group_collapse else Res.string.video_download_group_expand,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = episodes,
            )
        }
    }
}
