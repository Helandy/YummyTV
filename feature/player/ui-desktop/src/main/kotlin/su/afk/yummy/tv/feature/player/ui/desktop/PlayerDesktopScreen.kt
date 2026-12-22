package su.afk.yummy.tv.feature.player.ui.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_invalid
import su.afk.yummy.tv.core.designsystem.desktop.desktop_invalid_media
import su.afk.yummy.tv.core.designsystem.desktop.desktop_libmpv
import su.afk.yummy.tv.core.designsystem.desktop.desktop_local_file
import su.afk.yummy.tv.core.designsystem.desktop.desktop_open
import su.afk.yummy.tv.core.designsystem.desktop.desktop_pause
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.core.designsystem.desktop.desktop_resume
import su.afk.yummy.tv.core.designsystem.desktop.desktop_shortcuts
import su.afk.yummy.tv.core.designsystem.desktop.desktop_speed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_stream
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subtitle
import su.afk.yummy.tv.core.designsystem.desktop.desktop_url
import su.afk.yummy.tv.core.designsystem.desktop.desktop_volume
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEffect
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEvent
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackUiState
import su.afk.yummy.tv.feature.player.ui.desktop.view.PlaybackChoices

@Composable
fun PlayerDesktopScreen(
    state: PlaybackUiState,
    effect: Flow<PlaybackEffect>,
    onEvent: (PlaybackEvent) -> Unit,
) {
    val scrollState = rememberScrollState()
    val localFileTitle = stringResource(Res.string.desktop_local_file)
    val subtitleTitle = stringResource(Res.string.desktop_subtitle)

    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                PlaybackEffect.PickLocalFile -> {
                    DesktopFileDialog.pickFileUri(localFileTitle)?.let { uri ->
                        onEvent(PlaybackEvent.LocalFilePicked(uri))
                    }
                }

                PlaybackEffect.PickSubtitle -> {
                    DesktopFileDialog.pickFileUri(subtitleTitle)?.let { uri ->
                        onEvent(PlaybackEvent.SubtitlePicked(uri))
                    }
                }
            }
        }
    }

    BaseDesktopScreen(
        topBar = {
            Text(
                text = stringResource(Res.string.desktop_playback),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .verticalScroll(scrollState)
                    .padding(end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PlaybackChoices(state, onEvent)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onEvent(PlaybackEvent.PickLocalFileClicked) },
                                modifier = Modifier.testTag("localFile"),
                                enabled = !state.loading,
                            ) { Text(stringResource(Res.string.desktop_local_file)) }
                            if (state.playback.ready) {
                                OutlinedButton(
                                    onClick = { onEvent(PlaybackEvent.PickSubtitleClicked) },
                                    modifier = Modifier.testTag("subtitle"),
                                ) { Text(stringResource(Res.string.desktop_subtitle)) }
                            }
                        }

                        OutlinedTextField(
                            value = state.url,
                            onValueChange = { onEvent(PlaybackEvent.UrlChanged(it)) },
                            modifier = Modifier.fillMaxWidth().testTag("streamUrl"),
                            enabled = !state.loading,
                            singleLine = true,
                            label = { Text(stringResource(Res.string.desktop_url)) },
                        )

                        if (state.isDreamerscastRelease) {
                            OutlinedTextField(
                                value = state.episode,
                                onValueChange = { onEvent(PlaybackEvent.EpisodeChanged(it)) },
                                modifier = Modifier.testTag("manualEpisode"),
                                singleLine = true,
                                label = { Text(stringResource(Res.string.desktop_episode)) },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onEvent(PlaybackEvent.OpenClicked) },
                                modifier = Modifier.testTag("open"),
                                enabled = !state.loading,
                            ) { Text(stringResource(Res.string.desktop_open)) }

                            if (state.playback.ready) {
                                FilledTonalButton(
                                    onClick = { onEvent(PlaybackEvent.TogglePauseClicked) },
                                    modifier = Modifier.testTag("togglePause"),
                                ) {
                                    Text(stringResource(if (state.playback.playing) Res.string.desktop_pause else Res.string.desktop_resume))
                                }
                                TextButton(
                                    onClick = { onEvent(PlaybackEvent.ToggleFullscreenClicked) },
                                    modifier = Modifier.testTag("fullscreen"),
                                ) { Text(stringResource(Res.string.desktop_full)) }
                            }
                        }

                        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (state.streamFailed) Text(stringResource(Res.string.desktop_stream), color = MaterialTheme.colorScheme.error)
                        if (state.invalidUrl) Text(stringResource(Res.string.desktop_invalid), color = MaterialTheme.colorScheme.error)
                        state.playback.error?.let { code ->
                            val res = when (code) {
                                "libmpv" -> Res.string.desktop_libmpv
                                "invalid_media" -> Res.string.desktop_invalid_media
                                else -> Res.string.desktop_stream
                            }
                            Text(stringResource(res), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                if (state.playback.ready) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (state.playback.durationSeconds > 0) {
                                Slider(
                                    value = (state.playback.positionSeconds / state.playback.durationSeconds).toFloat().coerceIn(0f, 1f),
                                    onValueChange = { onEvent(PlaybackEvent.SeekChanged(it)) },
                                    modifier = Modifier.fillMaxWidth().testTag("seek"),
                                )
                            }
                            Text(
                                text = stringResource(Res.string.desktop_shortcuts),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "${stringResource(Res.string.desktop_speed)} · ${"%.2f".format(state.speed)}×",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Slider(
                                        value = state.speed,
                                        onValueChange = { onEvent(PlaybackEvent.SpeedChanged(it)) },
                                        modifier = Modifier.width(220.dp).testTag("speed"),
                                        valueRange = 0.25f..3f,
                                        steps = 10,
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${stringResource(Res.string.desktop_volume)} · ${state.volume.toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Slider(
                                        value = state.volume,
                                        onValueChange = { onEvent(PlaybackEvent.VolumeChanged(it)) },
                                        modifier = Modifier.width(220.dp).testTag("volume"),
                                        valueRange = 0f..100f,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
