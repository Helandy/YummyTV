package su.afk.yummy.tv.feature.details.desktop.view

import su.afk.yummy.tv.core.model.settings.VideoDownloadPreset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.model.anime.AnimeVideo

@Composable
internal fun EpisodeDownloadDialog(
    selected: AnimeVideo,
    preset: VideoDownloadPreset?,
    onClear: () -> Unit,
    choices: List<AnimeVideo>,
    onDismiss: () -> Unit,
    onDownload: (AnimeVideo, Int?) -> Unit,
) {
    var video by remember(selected, preset) {
        mutableStateOf(choices.firstOrNull { it.dubbing == preset?.dubbing && it.player == preset.player } ?: selected)
    }
    var height by remember(video) { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.desktop_episode) + " " + video.episode) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (preset != null) TextButton(onClick = onClear, modifier = Modifier.testTag("clearDownloadPreset")) {
                    Text(stringResource(Res.string.preset_clear))
                }
                choices.forEach { option ->
                    FilterChip(
                        selected = video == option,
                        onClick = { video = option },
                        label = { Text("${option.dubbing} · ${option.player}") },
                        modifier = Modifier.testTag("downloadVariant_${option.id}"),
                    )
                }
                if (video.iframeUrl.substringBefore('?').endsWith(".m3u8", true)) {
                    Text(stringResource(Res.string.batch_quality))
                    listOf(null, 480, 720, 1080, 2160).forEach { cap ->
                        FilterChip(
                            selected = height == cap,
                            onClick = { height = cap },
                            label = { Text(cap?.let { "${it}p" } ?: stringResource(Res.string.batch_best)) },
                            modifier = Modifier.testTag("downloadHeight_$cap"),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onDownload(video, height) }, modifier = Modifier.testTag("downloadConfirm")) {
                Text(stringResource(Res.string.desktop_download))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("downloadDismiss")) {
                Text(stringResource(Res.string.downloads_cancel))
            }
        },
    )
}
