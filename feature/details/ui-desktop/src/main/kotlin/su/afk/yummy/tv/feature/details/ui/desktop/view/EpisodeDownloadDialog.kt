package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.batch_best
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.downloads_cancel
import su.afk.yummy.tv.core.designsystem.desktop.preset_clear
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.EpisodesState.Event
import su.afk.yummy.tv.feature.details.episodes.utils.isActive
import su.afk.yummy.tv.feature.details.resources.details_download_resolving_quality
import su.afk.yummy.tv.feature.details.resources.details_mobile_download_preset_remember
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes

@Composable
internal fun EpisodeDownloadDialog(
    state: EpisodesState.State,
    onEvent: (Event) -> Unit,
) {
    val dubbing = state.pendingDownloadDubbingSelection
    val source = state.pendingDownloadBalancerSelection
    val quality = state.pendingDownloadQualitySelection
    if (state.resolvingDownloadKeys.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(DetailsRes.string.details_download_resolving_quality)) },
            text = { LinearProgressIndicator() },
            confirmButton = {},
        )
        return
    }
    val close = when {
        quality != null -> Event.DownloadQualityPickerDismissed
        source != null -> Event.DownloadBalancerPickerDismissed
        dubbing != null -> Event.DownloadDubbingPickerDismissed
        else -> return
    }
    val episode = quality?.episode ?: source?.episode ?: dubbing?.episode
    AlertDialog(
        onDismissRequest = { onEvent(close) },
        title = { Text("${stringResource(Res.string.desktop_episode)} $episode") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                dubbing?.options?.forEachIndexed { index, option ->
                    TextButton(
                        enabled = !option.resolving && option.status?.status?.isActive != true,
                        onClick = { onEvent(Event.DownloadDubbingSelected(option.videos)) },
                        modifier = Modifier.testTag("downloadDubbing_$index"),
                    ) { Text(option.title) }
                }
                source?.let {
                    var save by remember(source) { mutableStateOf(true) }
                    Row {
                        Checkbox(save, { save = it }, Modifier.testTag("downloadRemember"))
                        Text(stringResource(DetailsRes.string.details_mobile_download_preset_remember))
                    }
                    source.options.forEach { option ->
                        TextButton(
                            enabled = !option.resolving && option.status?.status?.isActive != true,
                            onClick = { onEvent(Event.DownloadBalancerSelected(option.video, save)) },
                            modifier = Modifier.testTag("downloadVariant_${option.video.id}"),
                        ) { Text(option.title) }
                    }
                }
                quality?.presetLabel?.let { label ->
                    Text(label)
                    TextButton(
                        onClick = { onEvent(Event.DownloadPresetResetSelected) },
                        modifier = Modifier.testTag("clearDownloadPreset"),
                    ) { Text(stringResource(Res.string.preset_clear)) }
                }
                quality?.options?.forEachIndexed { index, option ->
                    Button(
                        onClick = { onEvent(Event.DownloadQualitySelected(option)) },
                        modifier = Modifier.testTag("downloadQuality_$index"),
                    ) { Text(if (option.label == "Auto") stringResource(Res.string.batch_best) else option.label) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { onEvent(close) }, modifier = Modifier.testTag("downloadDismiss")) {
                Text(stringResource(Res.string.downloads_cancel))
            }
        },
    )
}
