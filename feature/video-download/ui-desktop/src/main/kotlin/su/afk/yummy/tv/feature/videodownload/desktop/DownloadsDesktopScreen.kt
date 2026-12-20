package su.afk.yummy.tv.feature.videodownload.desktop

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
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.batch_pause
import su.afk.yummy.tv.core.designsystem.desktop.batch_resume
import su.afk.yummy.tv.core.designsystem.desktop.batch_save
import su.afk.yummy.tv.core.designsystem.desktop.batch_saved
import su.afk.yummy.tv.core.designsystem.desktop.downloads_add
import su.afk.yummy.tv.core.designsystem.desktop.downloads_cancel
import su.afk.yummy.tv.core.designsystem.desktop.downloads_confirm
import su.afk.yummy.tv.core.designsystem.desktop.downloads_delete
import su.afk.yummy.tv.core.designsystem.desktop.downloads_empty
import su.afk.yummy.tv.core.designsystem.desktop.downloads_file
import su.afk.yummy.tv.core.designsystem.desktop.downloads_open
import su.afk.yummy.tv.core.designsystem.desktop.downloads_pause
import su.afk.yummy.tv.core.designsystem.desktop.downloads_restart
import su.afk.yummy.tv.core.designsystem.desktop.downloads_retry
import su.afk.yummy.tv.core.designsystem.desktop.downloads_title
import su.afk.yummy.tv.core.designsystem.desktop.downloads_url
import su.afk.yummy.tv.core.designsystem.desktop.go_title
import su.afk.yummy.tv.core.designsystem.desktop.later_link
import su.afk.yummy.tv.core.designsystem.desktop.re_export
import su.afk.yummy.tv.core.designsystem.desktop.stop_export
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.queueStatus
import su.afk.yummy.tv.feature.videodownload.DownloadQueueEffect
import su.afk.yummy.tv.feature.videodownload.DownloadQueueEvent
import su.afk.yummy.tv.feature.videodownload.DownloadQueueState
import su.afk.yummy.tv.feature.videodownload.desktop.utils.formatDownloadedBytes
import su.afk.yummy.tv.feature.videodownload.desktop.utils.labelRes
import su.afk.yummy.tv.feature.videodownload.mapper.toTaskGroups
import su.afk.yummy.tv.feature.videodownload.progressFraction
import su.afk.yummy.tv.core.designsystem.desktop.Res as DRes

@Composable
fun DownloadsDesktopScreen(
    state: DownloadQueueState<DownloadTask>,
    effect: Flow<DownloadQueueEffect>,
    onEvent: (DownloadQueueEvent) -> Unit,
    onExport: suspend (List<String>, String, Boolean) -> Int,
    onDetails: (Int) -> Unit,
    onLater: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    val collapsed = remember { mutableStateListOf<String>() }
    val groups = remember(state.tasks) { state.tasks.toTaskGroups() }
    var active by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var repeat by remember { mutableStateOf<Pair<List<String>, String>?>(null) }
    fun export(ids: List<String>) {
        val path = DesktopFileDialog.pickDirectory(System.getProperty("user.home")) ?: return
        active = scope.launch {
            exporting = true
            try {
                val pending = ids.filter { onExport(listOf(it), path, false) == 0 }
                result = "${ids.size - pending.size} / ${ids.size}"
                if (pending.isNotEmpty()) repeat = pending to path
            } finally {
                exporting = false
            }
        }
    }
    repeat?.let { (ids, path) ->
        AlertDialog(
            onDismissRequest = { repeat = null }, title = { Text(stringResource(DRes.string.re_export)) },
            confirmButton = {
                TextButton(onClick = {
                    repeat = null
                    active = scope.launch {
                        exporting = true
                        try {
                            result = "${onExport(ids, path, true)} / ${ids.size}"
                        } finally {
                            exporting = false
                        }
                    }
                }, modifier = Modifier.testTag("repeatExport")) { Text(stringResource(DRes.string.batch_save)) }
            },
            dismissButton = { TextButton(onClick = { repeat = null }) { Text(stringResource(DRes.string.downloads_cancel)) } })
    }
    val listState = rememberLazyListState()
    val fileDialogTitle = stringResource(Res.string.downloads_file)

    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                DownloadQueueEffect.PickLocalFile -> {
                    DesktopFileDialog.pickFileUri(fileDialogTitle)?.let { uri ->
                        onEvent(DownloadQueueEvent.LocalFilePicked(uri))
                    }
                }

                is DownloadQueueEffect.OpenMedia -> onOpen(action.uri)
            }
        }
    }

    BaseDesktopScreen(
        isEmpty = state.tasks.isEmpty(),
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
            Text(
                text = stringResource(Res.string.downloads_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = state.link,
                        onValueChange = { onEvent(DownloadQueueEvent.LinkChanged(it)) },
                        modifier = Modifier.fillMaxWidth().testTag("downloadUrl"),
                        singleLine = true,
                        label = { Text(stringResource(Res.string.downloads_url)) },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onEvent(DownloadQueueEvent.EnqueueClicked) },
                            modifier = Modifier.testTag("downloadAdd"),
                            enabled = state.link.isNotBlank(),
                        ) { Text(stringResource(Res.string.downloads_add)) }
                        OutlinedButton(
                            onClick = { onEvent(DownloadQueueEvent.PickLocalFileClicked) },
                            modifier = Modifier.testTag("downloadFile"),
                        ) { Text(stringResource(Res.string.downloads_file)) }
                    }
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    val completed = state.tasks.filter { it.status == DownloadStatus.Done }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            state.tasks.filter { it.queueStatus.canPause }.forEach { onEvent(DownloadQueueEvent.PauseClicked(it.id)) }
                        }, modifier = Modifier.testTag("pauseAll")) { Text(stringResource(Res.string.batch_pause)) }
                        TextButton(onClick = {
                            state.tasks.filter { it.status == DownloadStatus.Paused }.forEach { onEvent(DownloadQueueEvent.ResumeClicked(it.id)) }
                        }, modifier = Modifier.testTag("resumeAll")) { Text(stringResource(Res.string.batch_resume)) }
                        TextButton(enabled = !exporting && completed.isNotEmpty(), onClick = { export(completed.map { it.id }) }, modifier = Modifier.testTag("exportAll")) {
                            Text(stringResource(Res.string.batch_save))
                        }
                    }
                    TextButton(onClick = onLater, modifier = Modifier.testTag("queueLater")) { Text(stringResource(DRes.string.later_link)) }
                    if (exporting) {
                        LinearProgressIndicator()
                        TextButton(onClick = { active?.cancel() }, modifier = Modifier.testTag("stopExport")) { Text(stringResource(DRes.string.stop_export)) }
                    }
                    result?.let { Text(stringResource(Res.string.batch_saved) + " · " + it) }
                }
                groups.forEach { series ->
                    val animeId = series.animeId
                    val group = series.episodes
                    item(key = "group_${series.key}") {
                        if (animeId > 0) TextButton(onClick = { onDetails(animeId) }, modifier = Modifier.testTag("queueTitle_$animeId")) {
                            Text(stringResource(DRes.string.go_title))
                        }
                        TextButton(onClick = {
                            if (!collapsed.remove(series.key)) collapsed.add(series.key)
                        }, modifier = Modifier.testTag("downloadsGroup_${series.key}")) {
                            val title = series.title
                            Text((if (series.key in collapsed) "▸ " else "▾ ") + title + " (${group.size})")
                        }
                    }
                    if (series.key !in collapsed) {
                        items(group, key = { it.id }) { row ->
                            val running = row.queueStatus.canPause
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(row.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                    val size = formatDownloadedBytes(row.bytes)
                                    Text(
                                        text = stringResource(row.status.labelRes()) + " · " + size,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (running) {
                                        val total = row.total ?: 0L
                                        if (total > 0) {
                                            LinearProgressIndicator(
                                                progress = { progressFraction(row.bytes, total) },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else {
                                            LinearProgressIndicator(Modifier.fillMaxWidth())
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (running) {
                                            OutlinedButton(
                                                onClick = { onEvent(DownloadQueueEvent.PauseClicked(row.id)) },
                                                modifier = Modifier.testTag("pause_${row.id}"),
                                            ) { Text(stringResource(Res.string.downloads_pause)) }
                                        } else {
                                            if (row.queueStatus == VideoDownloadStatus.Downloaded) {
                                                TextButton(enabled = !exporting, onClick = { export(listOf(row.id)) }, modifier = Modifier.testTag("export_${row.id}")) {
                                                    Text(stringResource(Res.string.batch_save))
                                                }
                                                FilledTonalButton(
                                                    onClick = { onEvent(DownloadQueueEvent.OpenClicked(row.id)) },
                                                    modifier = Modifier.testTag("play_${row.id}"),
                                                ) { Text(stringResource(Res.string.downloads_open)) }
                                            } else if (row.status != DownloadStatus.NeedsLink && row.status != DownloadStatus.Missing) {
                                                OutlinedButton(
                                                    onClick = { onEvent(DownloadQueueEvent.ResumeClicked(row.id)) },
                                                    modifier = Modifier.testTag("retry_${row.id}"),
                                                ) {
                                                    Text(
                                                        stringResource(
                                                            if (row.hls || row.validator == null) Res.string.downloads_restart
                                                            else Res.string.downloads_retry,
                                                        ),
                                                    )
                                                }
                                            }
                                            TextButton(
                                                onClick = { onEvent(DownloadQueueEvent.RequestDeleteClicked(row.id)) },
                                                modifier = Modifier.testTag("delete_${row.id}"),
                                            ) { Text(stringResource(Res.string.downloads_delete)) }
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

    state.pendingDelete?.let { row ->
        AlertDialog(
            onDismissRequest = { onEvent(DownloadQueueEvent.DismissDeleteClicked) },
            title = { Text(stringResource(Res.string.downloads_confirm)) },
            text = { Text(row.title) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(DownloadQueueEvent.ConfirmDeleteClicked) },
                    modifier = Modifier.testTag("confirmDownloadDelete"),
                ) {
                    Text(stringResource(Res.string.downloads_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(DownloadQueueEvent.DismissDeleteClicked) },
                    modifier = Modifier.testTag("cancelDownloadDelete"),
                ) {
                    Text(stringResource(Res.string.downloads_cancel))
                }
            },
        )
    }
}
