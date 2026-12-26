package su.afk.yummy.tv.feature.player.ui.desktop.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_exit_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_pause
import su.afk.yummy.tv.core.designsystem.desktop.desktop_resume
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_forward
import su.afk.yummy.tv.core.designsystem.desktop.desktop_skip_segment
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subtitle
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEvent
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackUiState
import su.afk.yummy.tv.feature.player.ui.desktop.utils.formatPlaybackTime

/**
 * Оверлей-контролы поверх встроенной видеоповерхности VLC.
 */
@Composable
internal fun PlayerVideoOverlay(
    state: PlaybackUiState,
    visible: Boolean,
    onEvent: (PlaybackEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (state.loading) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (state.skipToMs != null) {
            FilledTonalButton(
                onClick = { onEvent(PlaybackEvent.Skip) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = if (visible) 96.dp else 20.dp)
                    .testTag("player.overlay.skip"),
            ) {
                Text(stringResource(Res.string.desktop_skip_segment))
            }
        }

        AnimatedVisibility(
            visible = visible && state.playback.ready,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                            ),
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onEvent(PlaybackEvent.PickSubtitleClicked) },
                        modifier = Modifier.testTag("overlay.subtitle"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Subtitles,
                            contentDescription = stringResource(Res.string.desktop_subtitle),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { onEvent(PlaybackEvent.ToggleFullscreenClicked) },
                        modifier = Modifier.testTag("overlay.fullscreen"),
                    ) {
                        Icon(
                            imageVector = if (state.playback.fullscreen) {
                                Icons.Filled.FullscreenExit
                            } else {
                                Icons.Filled.Fullscreen
                            },
                            contentDescription = stringResource(
                                if (state.playback.fullscreen) Res.string.desktop_exit_full else Res.string.desktop_full,
                            ),
                            tint = Color.White,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.playback.durationSeconds > 0) {
                        Slider(
                            value = (state.playback.positionSeconds / state.playback.durationSeconds)
                                .toFloat()
                                .coerceIn(0f, 1f),
                            onValueChange = { onEvent(PlaybackEvent.SeekChanged(it)) },
                            modifier = Modifier.fillMaxWidth().testTag("seek"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                            ),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = { onEvent(PlaybackEvent.TogglePauseClicked) },
                            modifier = Modifier.testTag("togglePause"),
                        ) {
                            Icon(
                                imageVector = if (state.playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (state.playback.playing) Res.string.desktop_pause else Res.string.desktop_resume,
                                ),
                                tint = Color.White,
                            )
                        }
                        if (state.playback.durationSeconds > 0) {
                            IconButton(
                                onClick = {
                                    val target = ((state.playback.positionSeconds - 10.0) / state.playback.durationSeconds)
                                        .toFloat()
                                        .coerceIn(0f, 1f)
                                    onEvent(PlaybackEvent.SeekChanged(target))
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = stringResource(Res.string.desktop_seek_back),
                                    tint = Color.White,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val target = ((state.playback.positionSeconds + 10.0) / state.playback.durationSeconds)
                                        .toFloat()
                                        .coerceIn(0f, 1f)
                                    onEvent(PlaybackEvent.SeekChanged(target))
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forward10,
                                    contentDescription = stringResource(Res.string.desktop_seek_forward),
                                    tint = Color.White,
                                )
                            }
                        }
                        Text(
                            text = "${formatPlaybackTime(state.playback.positionSeconds)} / ${formatPlaybackTime(state.playback.durationSeconds)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                        )
                        Slider(
                            value = state.volume,
                            onValueChange = { onEvent(PlaybackEvent.VolumeChanged(it)) },
                            modifier = Modifier.width(120.dp).testTag("volume"),
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                            ),
                        )
                    }
                }
            }
        }
    }
}
