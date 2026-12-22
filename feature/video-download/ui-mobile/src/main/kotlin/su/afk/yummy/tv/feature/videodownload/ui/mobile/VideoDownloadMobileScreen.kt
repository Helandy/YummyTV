package su.afk.yummy.tv.feature.videodownload.ui.mobile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.NotificationPermissionGateHost
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.rememberNotificationPermissionGate
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.feature.videodownload.VideoDownloadState
import su.afk.yummy.tv.feature.videodownload.ui.mobile.utils.formatDiskSize
import su.afk.yummy.tv.feature.videodownload.ui.mobile.utils.isEligibleForExport
import su.afk.yummy.tv.feature.videodownload.ui.mobile.view.VideoDownloadDeleteConfirmationDialog
import su.afk.yummy.tv.feature.videodownload.ui.mobile.view.VideoDownloadGroupCard
import su.afk.yummy.tv.feature.videodownload.ui.mobile.view.VideoDownloadGroupDeleteConfirmationDialog
import su.afk.yummy.tv.feature.videodownload.ui.mobile.view.VideoDownloadMobileCard
import su.afk.yummy.tv.feature.videodownload.ui.mobile.view.VideoExportAllConfirmationDialog
import su.afk.yummy.tv.feature.videodownload.ui.mobile.view.VideoExportReExportConfirmationDialog
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_empty
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_dubbing
import su.afk.yummy.tv.feature.videodownload.resources.video_download_mobile_title
import su.afk.yummy.tv.feature.videodownload.resources.video_download_pause_all
import su.afk.yummy.tv.feature.videodownload.resources.video_download_resume_all
import su.afk.yummy.tv.feature.videodownload.resources.video_download_watch_later
import su.afk.yummy.tv.feature.videodownload.resources.video_export_all
import su.afk.yummy.tv.feature.videodownload.resources.video_export_directory_error
@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun VideoDownloadMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        VideoDownloadMobileScreen(VideoDownloadState.State(), emptyFlow()) {}
    }

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun VideoDownloadMobileScreen(
    state: VideoDownloadState.State,
    effect: Flow<VideoDownloadState.Effect>,
    onEvent: (VideoDownloadState.Event) -> Unit,
) {
    val notificationPermissionGate = rememberNotificationPermissionGate()
    val context = LocalContext.current
    val exportDirectoryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri?.let {
            onEvent(VideoDownloadState.Event.ExportDirectoryGranted(it.toString()))
        }
    }
    effect.collectAsEffect { exportEffect ->
        when (exportEffect) {
            VideoDownloadState.Effect.OpenExportDirectoryPicker ->
                exportDirectoryPicker.launch(null)

            VideoDownloadState.Effect.ExportDirectorySelectionFailed ->
                Toast.makeText(
                    context,
                    getString(Res.string.video_export_directory_error),
                    Toast.LENGTH_LONG,
                ).show()
        }
    }
    val occupiedSize = state.occupiedBytes.formatDiskSize()
    BaseScreen(
        contentModifier = Modifier.navigationBarsPadding(),
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.video_download_mobile_title),
                onBack = { onEvent(VideoDownloadState.Event.BackSelected) },
                actions = {
                    if (state.canPauseAll) {
                        IconButton(onClick = { onEvent(VideoDownloadState.Event.PauseAllSelected) }) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(Res.string.video_download_pause_all),
                            )
                        }
                    }
                    if (state.canResumeAll) {
                        IconButton(
                            onClick = {
                                notificationPermissionGate {
                                    onEvent(VideoDownloadState.Event.ResumeAllSelected)
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = stringResource(Res.string.video_download_resume_all),
                            )
                        }
                    }
                    IconButton(
                        onClick = { onEvent(VideoDownloadState.Event.ExportAllSelected) },
                        enabled = state.items.any { item ->
                            item.isEligibleForExport(state.exportDestination?.uri)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SaveAlt,
                            contentDescription = stringResource(Res.string.video_export_all),
                        )
                    }
                    Text(
                        text = stringResource(
                            Res.string.video_download_item_dubbing,
                            occupiedSize,
                        ),
                        modifier = Modifier.padding(end = 16.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                },
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedButton(
                onClick = { onEvent(VideoDownloadState.Event.WatchLaterSelected) },
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.WatchLater,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(stringResource(Res.string.video_download_watch_later))
            }
            if (state.items.isEmpty()) {
                MobileMessage(
                    title = stringResource(Res.string.video_download_empty),
                    icon = Icons.Outlined.Download,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .mobileContentMaxWidth()
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.groups, key = { lazyKey("group", it.key) }) { group ->
                        VideoDownloadGroupCard(
                            group = group,
                            expanded = group.key in state.expandedGroupKeys,
                            onToggle = { onEvent(VideoDownloadState.Event.GroupToggled(group.key)) },
                            onDetailsClick = { onEvent(VideoDownloadState.Event.DetailsSelected(group.animeId)) },
                            onDeleteDownloadedClick = {
                                onEvent(VideoDownloadState.Event.DeleteGroupSelected(group.key))
                            },
                        ) {
                            group.episodes.forEach { item ->
                                key(item.id) {
                                    VideoDownloadMobileCard(
                                        item = item,
                                        waitingForWifi = state.waitingForWifi,
                                        watchProgress = state.watchProgress[item.id],
                                        flags = state.episodeFlags[item.animeId]?.get(item.episode.episodeGroupKey()),
                                        onClick = { onEvent(VideoDownloadState.Event.ItemSelected(item.id)) },
                                        onDelete = { onEvent(VideoDownloadState.Event.DeleteSelected(item.id)) },
                                        onPause = { onEvent(VideoDownloadState.Event.PauseSelected(item.id)) },
                                        onResume = {
                                            notificationPermissionGate {
                                                onEvent(VideoDownloadState.Event.ResumeSelected(item.id))
                                            }
                                        },
                                        onRestart = {
                                            notificationPermissionGate {
                                                onEvent(VideoDownloadState.Event.RestartSelected(item.id))
                                            }
                                        },
                                        onExport = {
                                            notificationPermissionGate {
                                                onEvent(VideoDownloadState.Event.ExportSelected(item.id))
                                            }
                                        },
                                        onCancelExport = {
                                            onEvent(VideoDownloadState.Event.CancelExportSelected(item.id))
                                        },
                                        onDismissError = {
                                            onEvent(VideoDownloadState.Event.DismissErrorSelected(item.id))
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

        }
    }

    state.pendingDeleteItem?.let { item ->
        VideoDownloadDeleteConfirmationDialog(
            animeTitle = item.animeTitle,
            episode = item.episode,
            onConfirm = { onEvent(VideoDownloadState.Event.DeleteConfirmed) },
            onDismiss = { onEvent(VideoDownloadState.Event.DeleteDismissed) },
        )
    }

    state.pendingDeleteGroup?.let { group ->
        val downloaded = group.episodes.filter { it.status == VideoDownloadStatus.Downloaded }
        if (downloaded.isNotEmpty()) {
            VideoDownloadGroupDeleteConfirmationDialog(
                title = group.title,
                episodeCount = downloaded.size,
                occupiedBytes = downloaded.sumOf { it.bytesDownloaded.coerceAtLeast(0L) },
                onConfirm = { onEvent(VideoDownloadState.Event.DeleteGroupConfirmed) },
                onDismiss = { onEvent(VideoDownloadState.Event.DeleteGroupDismissed) },
            )
        }
    }

    state.pendingReExportItem?.let { item ->
        VideoExportReExportConfirmationDialog(
            animeTitle = item.animeTitle,
            episode = item.episode,
            onConfirm = {
                notificationPermissionGate {
                    onEvent(VideoDownloadState.Event.ReExportConfirmed)
                }
            },
            onDismiss = { onEvent(VideoDownloadState.Event.ReExportDismissed) },
        )
    }

    if (state.pendingBulkExportCount > 0) {
        VideoExportAllConfirmationDialog(
            count = state.pendingBulkExportCount,
            onConfirm = {
                notificationPermissionGate {
                    onEvent(VideoDownloadState.Event.ExportAllConfirmed)
                }
            },
            onDismiss = { onEvent(VideoDownloadState.Event.ExportAllDismissed) },
        )
    }

    NotificationPermissionGateHost(
        state = notificationPermissionGate,
        permissionWasRequested = state.notificationPermissionRequested,
        onPermissionRequested = { onEvent(VideoDownloadState.Event.NotificationPermissionRequested) },
    )
}
