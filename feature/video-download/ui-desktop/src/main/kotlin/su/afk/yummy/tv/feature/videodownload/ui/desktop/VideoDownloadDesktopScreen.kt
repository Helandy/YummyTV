package su.afk.yummy.tv.feature.videodownload.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import su.afk.yummy.tv.core.designsystem.desktop.downloads_empty
import su.afk.yummy.tv.core.designsystem.desktop.downloads_title
import su.afk.yummy.tv.core.designsystem.desktop.later_link
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.feature.videodownload.VideoDownloadState
import su.afk.yummy.tv.feature.videodownload.ui.desktop.view.VideoDownloadDesktopDialogs
import su.afk.yummy.tv.feature.videodownload.ui.desktop.view.VideoDownloadGroupCard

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

    VideoDownloadDesktopDialogs(state = state, onEvent = onEvent)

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
                    VideoDownloadGroupCard(
                        group = group,
                        expanded = expanded,
                        showEpisodes = expanded || state.groups.size == 1,
                        onEvent = onEvent,
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
