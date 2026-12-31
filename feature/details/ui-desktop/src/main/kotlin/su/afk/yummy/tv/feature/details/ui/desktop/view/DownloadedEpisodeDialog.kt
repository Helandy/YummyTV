package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_downloads
import su.afk.yummy.tv.core.designsystem.desktop.download_saved
import su.afk.yummy.tv.core.designsystem.desktop.downloads_cancel
import su.afk.yummy.tv.core.designsystem.desktop.downloads_delete
import su.afk.yummy.tv.core.designsystem.desktop.downloads_open
import su.afk.yummy.tv.core.designsystem.desktop.ep_again
import su.afk.yummy.tv.feature.details.model.DownloadedEpisodeAction

@Composable
internal fun DownloadedEpisodeDialog(
    action: DownloadedEpisodeAction,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onDownloads: () -> Unit,
    onDownload: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.download_saved)) },
        text = {
            Column {
                Text(
                    listOf(action.episode, action.downloadedDubbing, action.qualityLabel).filter {
                        it.isNotBlank()
                    }.joinToString(" · "),
                )
                TextButton(onClick = onDownload, modifier = Modifier.testTag("downloadAgain")) {
                    Text(stringResource(Res.string.ep_again))
                }
                TextButton(onClick = onDownloads, modifier = Modifier.testTag("openDownloads")) {
                    Text(stringResource(Res.string.desktop_downloads))
                }
                TextButton(onClick = onDelete, modifier = Modifier.testTag("deleteEpisode")) {
                    Text(stringResource(Res.string.downloads_delete))
                }
            }
        },
        confirmButton = {
            Button(onClick = onPlay, modifier = Modifier.testTag("playDownloadedEpisode")) {
                Text(stringResource(Res.string.downloads_open))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("dismissDownloadedEpisode")) {
                Text(stringResource(Res.string.downloads_cancel))
            }
        },
    )
}
