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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_auto_next
import su.afk.yummy.tv.core.designsystem.desktop.desktop_dubbing
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_exit_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_next_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_opensubtitles_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_opensubtitles_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_opensubtitles_search
import su.afk.yummy.tv.core.designsystem.desktop.desktop_pause
import su.afk.yummy.tv.core.designsystem.desktop.desktop_prev_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_quality
import su.afk.yummy.tv.core.designsystem.desktop.desktop_resume
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_forward
import su.afk.yummy.tv.core.designsystem.desktop.desktop_skip_segment
import su.afk.yummy.tv.core.designsystem.desktop.desktop_speed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subtitle
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEvent
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackUiState
import su.afk.yummy.tv.feature.player.ui.desktop.utils.formatPlaybackTime

private enum class OverlayMenu {
    NONE,
    EPISODES,
    DUBBING,
    QUALITY,
    SPEED,
    SUBTITLES,
}

private val SPEED_PRESETS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/**
 * Оверлей-контролы поверх встроенной видеоповерхности VLC.
 */
@Composable
internal fun PlayerVideoOverlay(
    state: PlaybackUiState,
    visible: Boolean,
    onEvent: (PlaybackEvent) -> Unit,
    onMenuOpenChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var openMenu by remember { mutableStateOf(OverlayMenu.NONE) }
    LaunchedEffect(openMenu) {
        onMenuOpenChanged(openMenu != OverlayMenu.NONE)
    }

    val episodeLabel = stringResource(Res.string.desktop_episode)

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
            visible = (visible || openMenu != OverlayMenu.NONE) && state.playback.ready,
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
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (state.title.isNotBlank()) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val meta = buildList {
                            if (state.currentEpisode.isNotBlank()) add("$episodeLabel ${state.currentEpisode}")
                            if (state.currentDubbing.isNotBlank()) add(state.currentDubbing)
                            if (state.currentQuality.isNotBlank()) add(state.currentQuality)
                        }.joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (state.episodes.size > 1) {
                        Box {
                            IconButton(onClick = { openMenu = OverlayMenu.EPISODES }) {
                                Icon(
                                    imageVector = Icons.Filled.PlaylistPlay,
                                    contentDescription = episodeLabel,
                                    tint = Color.White,
                                )
                            }
                            DropdownMenu(
                                expanded = openMenu == OverlayMenu.EPISODES,
                                onDismissRequest = { openMenu = OverlayMenu.NONE },
                            ) {
                                state.episodes.forEachIndexed { idx, ep ->
                                    val prefix = if (ep == state.currentEpisode) "✓ " else ""
                                    DropdownMenuItem(
                                        text = { Text("$prefix$episodeLabel $ep") },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlaybackEvent.EpisodeSelected(idx))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (state.dubbings.size > 1) {
                        Box {
                            IconButton(onClick = { openMenu = OverlayMenu.DUBBING }) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = stringResource(Res.string.desktop_dubbing),
                                    tint = Color.White,
                                )
                            }
                            DropdownMenu(
                                expanded = openMenu == OverlayMenu.DUBBING,
                                onDismissRequest = { openMenu = OverlayMenu.NONE },
                            ) {
                                state.dubbings.forEachIndexed { idx, dub ->
                                    DropdownMenuItem(
                                        text = { Text(dub) },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlaybackEvent.DubbingSelected(idx))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (state.qualities.isNotEmpty()) {
                        Box {
                            IconButton(onClick = { openMenu = OverlayMenu.QUALITY }) {
                                Icon(
                                    imageVector = Icons.Filled.HighQuality,
                                    contentDescription = stringResource(Res.string.desktop_quality),
                                    tint = Color.White,
                                )
                            }
                            DropdownMenu(
                                expanded = openMenu == OverlayMenu.QUALITY,
                                onDismissRequest = { openMenu = OverlayMenu.NONE },
                            ) {
                                state.qualities.forEachIndexed { idx, q ->
                                    val prefix = if (q == state.currentQuality) "✓ " else ""
                                    DropdownMenuItem(
                                        text = { Text("$prefix$q") },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlaybackEvent.QualitySelected(idx))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Box {
                        IconButton(onClick = { openMenu = OverlayMenu.SPEED }) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = stringResource(Res.string.desktop_speed),
                                tint = Color.White,
                            )
                        }
                        DropdownMenu(
                            expanded = openMenu == OverlayMenu.SPEED,
                            onDismissRequest = { openMenu = OverlayMenu.NONE },
                        ) {
                            SPEED_PRESETS.forEach { preset ->
                                val selected = kotlin.math.abs(state.speed - preset) < 0.05f
                                val prefix = if (selected) "✓ " else ""
                                DropdownMenuItem(
                                    text = { Text("$prefix${"%.2f".format(preset)}×") },
                                    onClick = {
                                        openMenu = OverlayMenu.NONE
                                        onEvent(PlaybackEvent.SpeedChanged(preset))
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { openMenu = OverlayMenu.SUBTITLES },
                            modifier = Modifier.testTag("overlay.subtitle"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Subtitles,
                                contentDescription = stringResource(Res.string.desktop_subtitle),
                                tint = Color.White,
                            )
                        }
                        DropdownMenu(
                            expanded = openMenu == OverlayMenu.SUBTITLES,
                            onDismissRequest = { openMenu = OverlayMenu.NONE },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.desktop_subtitle)) },
                                onClick = {
                                    openMenu = OverlayMenu.NONE
                                    onEvent(PlaybackEvent.PickSubtitleClicked)
                                },
                            )
                            if (state.subtitles.isNotEmpty()) {
                                HorizontalDivider()
                                state.subtitles.forEachIndexed { idx, label ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlaybackEvent.SubtitleSelected(idx))
                                        },
                                    )
                                }
                            }
                            if (state.openSubtitlesAvailable && state.title.isNotBlank()) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(stringResource(Res.string.desktop_opensubtitles_search))
                                            if (state.openSubtitlesLoading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                )
                                            }
                                        }
                                    },
                                    onClick = { onEvent(PlaybackEvent.SearchOpenSubtitlesClicked) },
                                )
                                if (state.openSubtitlesError) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(Res.string.desktop_opensubtitles_error),
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {},
                                        enabled = false,
                                    )
                                } else if (state.openSubtitles.isNotEmpty()) {
                                    state.openSubtitles.forEachIndexed { idx, label ->
                                        DropdownMenuItem(
                                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            onClick = {
                                                openMenu = OverlayMenu.NONE
                                                onEvent(PlaybackEvent.OpenSubtitleSelected(idx))
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    TextButton(onClick = { onEvent(PlaybackEvent.ToggleAutoNextClicked) }) {
                        Text(
                            text = (if (state.autoNextEpisode) "✓ " else "") + stringResource(Res.string.desktop_auto_next),
                            color = if (state.autoNextEpisode) Color.White else Color.White.copy(alpha = 0.6f),
                            style = MaterialTheme.typography.labelMedium,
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
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f)),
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (state.hasPreviousEpisode) {
                            IconButton(
                                onClick = { onEvent(PlaybackEvent.PreviousEpisodeClicked) },
                                modifier = Modifier.testTag("overlay.prevEpisode"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = stringResource(Res.string.desktop_prev_episode),
                                    tint = Color.White,
                                )
                            }
                        }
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
                        if (state.hasNextEpisode) {
                            IconButton(
                                onClick = { onEvent(PlaybackEvent.NextEpisodeClicked) },
                                modifier = Modifier.testTag("overlay.nextEpisode"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = stringResource(Res.string.desktop_next_episode),
                                    tint = Color.White,
                                )
                            }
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
