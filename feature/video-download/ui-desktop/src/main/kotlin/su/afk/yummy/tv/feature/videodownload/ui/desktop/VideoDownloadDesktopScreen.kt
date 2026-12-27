package su.afk.yummy.tv.feature.videodownload.ui.desktop

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.batch_pause
import su.afk.yummy.tv.core.designsystem.desktop.batch_resume
import su.afk.yummy.tv.core.designsystem.desktop.batch_save
import su.afk.yummy.tv.core.designsystem.desktop.downloads_cancel
import su.afk.yummy.tv.core.designsystem.desktop.downloads_confirm
import su.afk.yummy.tv.core.designsystem.desktop.downloads_delete
import su.afk.yummy.tv.core.designsystem.desktop.downloads_empty
import su.afk.yummy.tv.core.designsystem.desktop.downloads_open
import su.afk.yummy.tv.core.designsystem.desktop.downloads_pause
import su.afk.yummy.tv.core.designsystem.desktop.downloads_restart
import su.afk.yummy.tv.core.designsystem.desktop.downloads_retry
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_done
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_failed
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_paused
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_queued
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_running
import su.afk.yummy.tv.core.designsystem.desktop.downloads_title
import su.afk.yummy.tv.core.designsystem.desktop.go_title
import su.afk.yummy.tv.core.designsystem.desktop.later_link
import su.afk.yummy.tv.core.designsystem.desktop.re_export
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.feature.videodownload.VideoDownloadState
import su.afk.yummy.tv.feature.videodownload.ui.desktop.utils.formatDownloadedBytes

@Composable
fun VideoDownloadDesktopScreen(
    state: VideoDownloadState.State,
    effect: Flow<VideoDownloadState.Effect>,
    onEvent: (VideoDownloadState.Event) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(effect) {
        effect.collect { action ->
            if (action is VideoDownloadState.Effect.OpenExportDirectoryPicker) {
                DesktopFileDialog.pickDirectory(System.getProperty("user.home"))?.let { path ->
                    onEvent(VideoDownloadState.Event.ExportDirectoryGranted(path))
                }
            }
        }
    }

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
                TextButton(
                    onClick = { onEvent(VideoDownloadState.Event.DeleteDismissed) },
                ) { Text(stringResource(Res.string.downloads_cancel)) }
            },
        )
    }

    if (state.pendingDeleteGroup != null) {
        AlertDialog(
            onDismissRequest = { onEvent(VideoDownloadState.Event.DeleteGroupDismissed) },
            title = { Text(stringResource(Res.string.downloads_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(VideoDownloadState.Event.DeleteGroupConfirmed) },
                ) { Text(stringResource(Res.string.downloads_delete)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(VideoDownloadState.Event.DeleteGroupDismissed) },
                ) { Text(stringResource(Res.string.downloads_cancel)) }
            },
        )
    }

    BaseDesktopScreen(
        isEmpty = state.items.isEmpty(),
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.downloads_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.downloads_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("downloadsTitle"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.canPauseAll) {
                        DesktopTonalPill(
                            text = stringResource(Res.string.batch_pause),
                            onClick = { onEvent(VideoDownloadState.Event.PauseAllSelected) },
                            height = 38.dp,
                            modifier = Modifier.testTag("downloadsPauseAll"),
                        )
                    }
                    if (state.canResumeAll) {
                        DesktopTonalPill(
                            text = stringResource(Res.string.batch_resume),
                            onClick = { onEvent(VideoDownloadState.Event.ResumeAllSelected) },
                            height = 38.dp,
                            modifier = Modifier.testTag("downloadsResumeAll"),
                        )
                    }
                    if (state.items.any { it.status == VideoDownloadStatus.Downloaded }) {
                        DesktopPrimaryPill(
                            text = stringResource(Res.string.batch_save),
                            icon = DesktopIcons.Downloads,
                            onClick = { onEvent(VideoDownloadState.Event.ExportAllSelected) },
                            height = 38.dp,
                            modifier = Modifier.testTag("downloadsExportAll"),
                        )
                    }
                    DesktopTonalPill(
                        text = stringResource(Res.string.later_link),
                        icon = DesktopIcons.WatchLater,
                        onClick = { onEvent(VideoDownloadState.Event.WatchLaterSelected) },
                        height = 38.dp,
                        modifier = Modifier.testTag("queueLater"),
                    )
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.groups, key = { it.key }) { group ->
                    val expanded = group.key in state.expandedGroupKeys
                    val animeId = group.animeId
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
                                    if (animeId > 0) {
                                        TextButton(
                                            onClick = { onEvent(VideoDownloadState.Event.DetailsSelected(animeId)) },
                                            modifier = Modifier.testTag("queueTitle_$animeId"),
                                        ) { Text(stringResource(Res.string.go_title)) }
                                    }
                                    TextButton(
                                        onClick = { onEvent(VideoDownloadState.Event.DeleteGroupSelected(group.key)) },
                                    ) { Text(stringResource(Res.string.downloads_delete)) }
                                }
                            }

                            if (expanded || state.groups.size == 1) {
                                group.episodes.forEach { item ->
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
                                                    Text(
                                                        text = subtitle.ifBlank { item.animeTitle },
                                                        style = MaterialTheme.typography.titleSmall,
                                                    )
                                                    val statusRes = when (item.status) {
                                                        VideoDownloadStatus.Queued,
                                                        VideoDownloadStatus.Resolving,
                                                        -> Res.string.downloads_status_queued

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
                                                            FilledTonalButton(
                                                                onClick = { onEvent(VideoDownloadState.Event.ItemSelected(item.id)) },
                                                            ) { Text(stringResource(Res.string.downloads_open)) }
                                                            OutlinedButton(
                                                                onClick = { onEvent(VideoDownloadState.Event.ExportSelected(item.id)) },
                                                            ) { Text(stringResource(Res.string.batch_save)) }
                                                        }

                                                        VideoDownloadStatus.Queued,
                                                        VideoDownloadStatus.Downloading,
                                                        -> {
                                                            OutlinedButton(
                                                                onClick = { onEvent(VideoDownloadState.Event.PauseSelected(item.id)) },
                                                            ) { Text(stringResource(Res.string.downloads_pause)) }
                                                        }

                                                        VideoDownloadStatus.Paused -> {
                                                            OutlinedButton(
                                                                onClick = { onEvent(VideoDownloadState.Event.ResumeSelected(item.id)) },
                                                            ) { Text(stringResource(Res.string.downloads_retry)) }
                                                        }

                                                        VideoDownloadStatus.Failed -> {
                                                            OutlinedButton(
                                                                onClick = { onEvent(VideoDownloadState.Event.RestartSelected(item.id)) },
                                                            ) { Text(stringResource(Res.string.downloads_restart)) }
                                                        }

                                                        else -> Unit
                                                    }
                                                    TextButton(
                                                        onClick = { onEvent(VideoDownloadState.Event.DeleteSelected(item.id)) },
                                                    ) { Text(stringResource(Res.string.downloads_delete)) }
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
