package su.afk.yummy.tv.feature.videodownload.ui.desktop.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.batch_save
import su.afk.yummy.tv.core.designsystem.desktop.downloads_cancel
import su.afk.yummy.tv.core.designsystem.desktop.downloads_confirm
import su.afk.yummy.tv.core.designsystem.desktop.downloads_delete
import su.afk.yummy.tv.core.designsystem.desktop.downloads_open
import su.afk.yummy.tv.core.designsystem.desktop.downloads_pause
import su.afk.yummy.tv.core.designsystem.desktop.downloads_restart
import su.afk.yummy.tv.core.designsystem.desktop.downloads_retry
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_done
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_failed
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_paused
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_queued
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_running
import su.afk.yummy.tv.core.designsystem.desktop.go_title
import su.afk.yummy.tv.core.designsystem.desktop.re_export
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.feature.videodownload.VideoDownloadState
import su.afk.yummy.tv.feature.videodownload.model.VideoDownloadGroup
import su.afk.yummy.tv.feature.videodownload.ui.desktop.utils.formatDownloadedBytes

@Composable
internal fun VideoDownloadDesktopDialogs(
    state: VideoDownloadState.State,
    onEvent: (VideoDownloadState.Event) -> Unit,
) {
    if (state.pendingReExportItem != null) {
        AlertDialog(
            onDismissRequest = { onEvent(VideoDownloadState.Event.ReExportDismissed) },
            title = { Text(stringResource(Res.string.re_export)) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(VideoDownloadState.Event.ReExportConfirmed) },
                    modifier = Modifier.testTag("repeatExport"),
                ) { Text(stringResource(Res.string.batch_save)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(VideoDownloadState.Event.ReExportDismissed) },
                    modifier = Modifier.testTag("dismissExport"),
                ) { Text(stringResource(Res.string.downloads_cancel)) }
            },
        )
    }
    if (state.pendingDeleteItem != null) {
        AlertDialog(
            onDismissRequest = { onEvent(VideoDownloadState.Event.DeleteDismissed) },
            title = { Text(stringResource(Res.string.downloads_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(VideoDownloadState.Event.DeleteConfirmed) },
                    modifier = Modifier.testTag("confirmDeleteDownload"),
                ) { Text(stringResource(Res.string.downloads_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(VideoDownloadState.Event.DeleteDismissed) }) {
                    Text(stringResource(Res.string.downloads_cancel))
                }
            },
        )
    }
    if (state.pendingDeleteGroup != null) {
        AlertDialog(
            onDismissRequest = { onEvent(VideoDownloadState.Event.DeleteGroupDismissed) },
            title = { Text(stringResource(Res.string.downloads_confirm)) },
            confirmButton = {
                TextButton(onClick = { onEvent(VideoDownloadState.Event.DeleteGroupConfirmed) }) {
                    Text(stringResource(Res.string.downloads_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(VideoDownloadState.Event.DeleteGroupDismissed) }) {
                    Text(stringResource(Res.string.downloads_cancel))
                }
            },
        )
    }
}

@Composable
internal fun VideoDownloadGroupCard(
    group: VideoDownloadGroup<VideoDownloadItem>,
    expanded: Boolean,
    showEpisodes: Boolean,
    onEvent: (VideoDownloadState.Event) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = { onEvent(VideoDownloadState.Event.GroupToggled(group.key)) },
                    modifier = Modifier.testTag("groupToggle_${group.key}"),
                ) {
                    Text(
                        text = "${if (expanded) "▾" else "▸"} ${group.title} (${group.episodes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (group.animeId > 0) {
                        TextButton(
                            onClick = { onEvent(VideoDownloadState.Event.DetailsSelected(group.animeId)) },
                            modifier = Modifier.testTag("queueTitle_${group.animeId}"),
                        ) { Text(stringResource(Res.string.go_title)) }
                    }
                    TextButton(onClick = { onEvent(VideoDownloadState.Event.DeleteGroupSelected(group.key)) }) {
                        Text(stringResource(Res.string.downloads_delete))
                    }
                }
            }
            if (showEpisodes) {
                group.episodes.forEach { item ->
                    VideoDownloadEpisodeRow(item = item, onEvent = onEvent)
                }
            }
        }
    }
}

@Composable
private fun VideoDownloadEpisodeRow(
    item: VideoDownloadItem,
    onEvent: (VideoDownloadState.Event) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val subtitle = listOfNotNull(
                        item.episode.takeIf { it.isNotBlank() },
                        item.dubbing.takeIf { it.isNotBlank() },
                        item.qualityLabel.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    Text(text = subtitle.ifBlank { item.animeTitle }, style = MaterialTheme.typography.titleSmall)
                    val statusRes = when (item.status) {
                        VideoDownloadStatus.Downloading -> Res.string.downloads_status_running
                        VideoDownloadStatus.Paused -> Res.string.downloads_status_paused
                        VideoDownloadStatus.Downloaded -> Res.string.downloads_status_done
                        VideoDownloadStatus.Failed -> Res.string.downloads_status_failed
                        else -> Res.string.downloads_status_queued
                    }
                    val bytesLabel = formatDownloadedBytes(item.bytesDownloaded)
                    Text(
                        text = listOfNotNull(
                            stringResource(statusRes),
                            bytesLabel.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (item.status) {
                        VideoDownloadStatus.Downloaded -> {
                            FilledTonalButton(onClick = { onEvent(VideoDownloadState.Event.ItemSelected(item.id)) }) {
                                Text(stringResource(Res.string.downloads_open))
                            }
                            OutlinedButton(onClick = { onEvent(VideoDownloadState.Event.ExportSelected(item.id)) }) {
                                Text(stringResource(Res.string.batch_save))
                            }
                        }

                        VideoDownloadStatus.Queued, VideoDownloadStatus.Downloading -> {
                            OutlinedButton(onClick = { onEvent(VideoDownloadState.Event.PauseSelected(item.id)) }) {
                                Text(stringResource(Res.string.downloads_pause))
                            }
                        }

                        VideoDownloadStatus.Paused -> {
                            OutlinedButton(onClick = { onEvent(VideoDownloadState.Event.ResumeSelected(item.id)) }) {
                                Text(stringResource(Res.string.downloads_retry))
                            }
                        }

                        VideoDownloadStatus.Failed -> {
                            OutlinedButton(onClick = { onEvent(VideoDownloadState.Event.RestartSelected(item.id)) }) {
                                Text(stringResource(Res.string.downloads_restart))
                            }
                        }

                        else -> Unit
                    }
                    TextButton(onClick = { onEvent(VideoDownloadState.Event.DeleteSelected(item.id)) }) {
                        Text(stringResource(Res.string.downloads_delete))
                    }
                }
            }
            if (item.status == VideoDownloadStatus.Downloading || item.status == VideoDownloadStatus.Queued) {
                LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
