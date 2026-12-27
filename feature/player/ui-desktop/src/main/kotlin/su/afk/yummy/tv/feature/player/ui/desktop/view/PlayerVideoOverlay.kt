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
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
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
import su.afk.yummy.tv.core.designsystem.desktop.desktop_dubbing
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_exit_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_next_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_opensubtitles_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_opensubtitles_search
import su.afk.yummy.tv.core.designsystem.desktop.desktop_pause
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.core.designsystem.desktop.desktop_prev_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_quality
import su.afk.yummy.tv.core.designsystem.desktop.desktop_resume
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_seek_forward
import su.afk.yummy.tv.core.designsystem.desktop.desktop_skip_segment
import su.afk.yummy.tv.core.designsystem.desktop.desktop_speed
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subtitle
import su.afk.yummy.tv.feature.player.PlayerSkipSegment
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.model.PlayerSkipType
import su.afk.yummy.tv.feature.player.ui.desktop.utils.formatPlaybackTime
import kotlin.math.abs

private enum class OverlayMenu {
    NONE,
    EPISODES,
    BALANCER,
    DUBBING,
    QUALITY,
    SPEED,
    SUBTITLES,
}

private val SPEED_PRESETS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/**
 * Оверлей-контролы поверх встроенной видеоповерхности VLC, управляемые общей [PlayerState].
 */
@Composable
internal fun PlayerVideoOverlay(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    playback: PlaybackState,
    volume: Float,
    visible: Boolean,
    onVolumeChange: (Float) -> Unit,
    onTogglePause: () -> Unit,
    onSeekSeconds: (Double) -> Unit,
    onToggleFullscreen: () -> Unit,
    onPickLocalSubtitle: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
    onMenuOpenChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var openMenu by remember { mutableStateOf(OverlayMenu.NONE) }
    LaunchedEffect(openMenu) {
        onMenuOpenChanged(openMenu != OverlayMenu.NONE)
    }

    val episodeLabel = stringResource(Res.string.desktop_episode)
    val posMs = (playback.positionSeconds * 1000.0).toLong().coerceAtLeast(0L)
    val isLoading = state.resolveStatus != null || (!playback.ready && playback.error == null && state.playerError == null && !state.streamUrl.isNullOrBlank())

    val activeSkip: Pair<PlayerSkipType, PlayerSkipSegment>? = remember(ui.activeSkips, posMs) {
        val opening = ui.activeSkips.opening?.takeIf { posMs in it.startMs until it.endMs }
        if (opening != null) {
            PlayerSkipType.Opening to opening
        } else {
            val ending = ui.activeSkips.ending?.takeIf { posMs in it.startMs until it.endMs }
            ending?.let { PlayerSkipType.Ending to it }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        activeSkip?.let { (skipType, interval) ->
            FilledTonalButton(
                onClick = {
                    onSeekSeconds(interval.endMs / 1000.0)
                    onEvent(PlayerState.Event.SkipSegmentSelected(skipType, posMs, interval.endMs))
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = if (visible) 96.dp else 20.dp)
                    .testTag("player.overlay.skip"),
            ) {
                Text(stringResource(Res.string.desktop_skip_segment))
            }
        }

        AnimatedVisibility(
            visible = (visible || openMenu != OverlayMenu.NONE) && playback.ready,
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
                        if (state.animeTitle.isNotBlank()) {
                            Text(
                                text = state.animeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val meta = buildList {
                            if (ui.activeEpisode.isNotBlank()) add("$episodeLabel ${ui.activeEpisode}")
                            if (ui.activeDubbingLabel.isNotBlank()) add(ui.activeDubbingLabel)
                            if (ui.activeBalancerLabel.isNotBlank()) add(ui.activeBalancerLabel)
                            ui.activeQuality?.takeIf { it.isNotBlank() }?.let { add(it) }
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

                    if (ui.episodes.size > 1) {
                        Box {
                            IconButton(onClick = { openMenu = OverlayMenu.EPISODES }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                    contentDescription = episodeLabel,
                                    tint = Color.White,
                                )
                            }
                            DropdownMenu(
                                expanded = openMenu == OverlayMenu.EPISODES,
                                onDismissRequest = { openMenu = OverlayMenu.NONE },
                            ) {
                                ui.episodes.forEach { ep ->
                                    val prefix = if (ep.number == ui.activeEpisode) "✓ " else ""
                                    DropdownMenuItem(
                                        text = { Text("$prefix$episodeLabel ${ep.number}") },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlayerState.Event.EpisodeSelected(ep.number))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (ui.balancerNames.size > 1) {
                        Box {
                            IconButton(onClick = { openMenu = OverlayMenu.BALANCER }) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = stringResource(Res.string.desktop_playback),
                                    tint = Color.White,
                                )
                            }
                            DropdownMenu(
                                expanded = openMenu == OverlayMenu.BALANCER,
                                onDismissRequest = { openMenu = OverlayMenu.NONE },
                            ) {
                                ui.balancerNames.forEachIndexed { idx, name ->
                                    val prefix = if (idx == ui.currentBalancerIndex) "✓ " else ""
                                    DropdownMenuItem(
                                        text = { Text("$prefix$name") },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlayerState.Event.BalancerSelected(idx, posMs))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (ui.dubbingNames.size > 1) {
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
                                ui.dubbingNames.forEachIndexed { idx, dub ->
                                    val prefix = if (idx == ui.currentDubbingIndex) "✓ " else ""
                                    DropdownMenuItem(
                                        text = { Text("$prefix$dub") },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlayerState.Event.DubbingSelected(idx, posMs))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (ui.qualityLabels.isNotEmpty()) {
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
                                ui.qualityLabels.forEach { q ->
                                    val prefix = if (q == ui.activeQuality) "✓ " else ""
                                    DropdownMenuItem(
                                        text = { Text("$prefix$q") },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlayerState.Event.QualitySelected(q, posMs))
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
                                val selected = abs(state.selectedSpeed - preset) < 0.05f
                                val prefix = if (selected) "✓ " else ""
                                DropdownMenuItem(
                                    text = { Text("$prefix${"%.2f".format(preset)}×") },
                                    onClick = {
                                        openMenu = OverlayMenu.NONE
                                        onEvent(PlayerState.Event.SpeedSelected(preset))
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
                                    onPickLocalSubtitle()
                                },
                            )
                            if (state.allohaSubtitles.isNotEmpty()) {
                                HorizontalDivider()
                                state.allohaSubtitles.forEachIndexed { idx, track ->
                                    val prefix = if (idx == state.selectedAllohaSubtitleIndex) "✓ " else ""
                                    DropdownMenuItem(
                                        text = { Text("$prefix${track.label}") },
                                        onClick = {
                                            openMenu = OverlayMenu.NONE
                                            onEvent(PlayerState.Event.AllohaSubtitleSelected(idx, posMs))
                                        },
                                    )
                                }
                            }
                            if (state.openSubtitlesAvailable && state.animeTitle.isNotBlank()) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(stringResource(Res.string.desktop_opensubtitles_search))
                                            if (state.openSubtitles.isLoading || state.openSubtitles.downloadingItemId != null) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                )
                                            }
                                        }
                                    },
                                    onClick = { onEvent(PlayerState.Event.OpenSubtitlesSheetOpened) },
                                )
                                if (state.openSubtitles.errorMessage != null) {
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
                                } else if (state.openSubtitles.items.isNotEmpty()) {
                                    state.openSubtitles.items.take(8).forEach { item ->
                                        val label = buildString {
                                            append(item.label)
                                            item.releaseGroup?.takeIf { it.isNotBlank() }?.let { append(" · ").append(it) }
                                        }
                                        DropdownMenuItem(
                                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            onClick = {
                                                openMenu = OverlayMenu.NONE
                                                onEvent(PlayerState.Event.OpenSubtitlesTrackSelected(item, posMs))
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.testTag("overlay.fullscreen"),
                    ) {
                        Icon(
                            imageVector = if (playback.fullscreen) {
                                Icons.Filled.FullscreenExit
                            } else {
                                Icons.Filled.Fullscreen
                            },
                            contentDescription = stringResource(
                                if (playback.fullscreen) Res.string.desktop_exit_full else Res.string.desktop_full,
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
                    if (playback.durationSeconds > 0) {
                        Slider(
                            value = (playback.positionSeconds / playback.durationSeconds)
                                .toFloat()
                                .coerceIn(0f, 1f),
                            onValueChange = { onSeekSeconds(it * playback.durationSeconds) },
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
                        if (ui.hasPrevEpisode) {
                            IconButton(
                                onClick = { onEvent(PlayerState.Event.PrevEpisode) },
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
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("togglePause"),
                        ) {
                            Icon(
                                imageVector = if (playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (playback.playing) Res.string.desktop_pause else Res.string.desktop_resume,
                                ),
                                tint = Color.White,
                            )
                        }
                        if (ui.hasNextEpisode) {
                            IconButton(
                                onClick = { onEvent(PlayerState.Event.NextEpisode()) },
                                modifier = Modifier.testTag("overlay.nextEpisode"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = stringResource(Res.string.desktop_next_episode),
                                    tint = Color.White,
                                )
                            }
                        }
                        if (playback.durationSeconds > 0) {
                            IconButton(
                                onClick = { onSeekSeconds((playback.positionSeconds - 10.0).coerceAtLeast(0.0)) },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = stringResource(Res.string.desktop_seek_back),
                                    tint = Color.White,
                                )
                            }
                            IconButton(
                                onClick = {
                                    onSeekSeconds(
                                        (playback.positionSeconds + 10.0).coerceAtMost(playback.durationSeconds),
                                    )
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
                            text = "${formatPlaybackTime(playback.positionSeconds)} / ${formatPlaybackTime(playback.durationSeconds)}",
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
                            value = volume,
                            onValueChange = onVolumeChange,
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
