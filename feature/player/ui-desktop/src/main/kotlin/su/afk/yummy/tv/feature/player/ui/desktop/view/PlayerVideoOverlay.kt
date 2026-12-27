package su.afk.yummy.tv.feature.player.ui.desktop.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_dubbing
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_exit_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_full
import su.afk.yummy.tv.core.designsystem.desktop.desktop_local_file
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

private enum class OverlayMenu {
    NONE,
    BALANCER,
    DUBBING,
    QUALITY,
    SPEED,
    SUBTITLES,
}

private val SPEED_PRESETS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
private val CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

/**
 * TV-стиль оверлея плеера (`player.webp`):
 * полупрозрачные плашки названия/озвучки слева сверху, часы и источник справа сверху,
 * акцентная кнопка Play/Pause + контрастный seekbar + pill-кнопки выбора озвучки/источника/качества/скорости/субтитров
 * и выдвижная полоса серий внизу.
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
    onPickLocalFile: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
    onMenuOpenChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var openMenu by remember { mutableStateOf(OverlayMenu.NONE) }
    var episodesDrawerOpen by remember { mutableStateOf(false) }
    var clockText by remember { mutableStateOf(LocalTime.now().format(CLOCK_FORMAT)) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = LocalTime.now().format(CLOCK_FORMAT)
            delay(15_000L)
        }
    }

    LaunchedEffect(openMenu, episodesDrawerOpen) {
        onMenuOpenChanged(openMenu != OverlayMenu.NONE || episodesDrawerOpen)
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
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        activeSkip?.let { (skipType, interval) ->
            DesktopPrimaryPill(
                text = stringResource(Res.string.desktop_skip_segment),
                onClick = {
                    onSeekSeconds(interval.endMs / 1000.0)
                    onEvent(PlayerState.Event.SkipSegmentSelected(skipType, posMs, interval.endMs))
                },
                height = 40.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (visible) 132.dp else 28.dp)
                    .testTag("player.overlay.skip"),
            )
        }

        AnimatedVisibility(
            visible = visible || openMenu != OverlayMenu.NONE || episodesDrawerOpen || !playback.ready,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Верхняя панель: слева «Назад» + плашки тайтла и озвучки; справа часы + источник + файл + полный экран
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                            ),
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PlayerGlassIconButton(
                            onClick = { onEvent(PlayerState.Event.Back) },
                            modifier = Modifier.testTag("playerBack"),
                        ) {
                            Icon(
                                imageVector = DesktopIcons.Back,
                                contentDescription = stringResource(Res.string.desktop_back),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val titleLine = buildList {
                                add(state.animeTitle.ifBlank { stringResource(Res.string.desktop_playback) })
                                if (ui.activeEpisode.isNotBlank()) add("$episodeLabel ${ui.activeEpisode}")
                            }.joinToString(" · ")
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                            ) {
                                Text(
                                    text = titleLine,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (ui.activeDubbingLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.54f),
                                ) {
                                    Text(
                                        text = "${stringResource(Res.string.desktop_dubbing)}: ${ui.activeDubbingLabel}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.animeId > 0) {
                            PlayerGlassIconButton(onClick = { onEvent(PlayerState.Event.OpenDetails) }) {
                                Icon(
                                    imageVector = DesktopIcons.Info,
                                    contentDescription = stringResource(Res.string.desktop_details),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        PlayerGlassIconButton(
                            onClick = onPickLocalFile,
                            modifier = Modifier.testTag("localFile"),
                        ) {
                            Icon(
                                imageVector = DesktopIcons.Folder,
                                contentDescription = stringResource(Res.string.desktop_local_file),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                            ) {
                                Text(
                                    text = clockText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                            if (ui.activeBalancerLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.92f),
                                ) {
                                    Text(
                                        text = ui.activeBalancerLabel,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                    )
                                }
                            }
                        }
                        PlayerGlassIconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.testTag("overlay.fullscreen"),
                        ) {
                            Icon(
                                imageVector = if (playback.fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = stringResource(
                                    if (playback.fullscreen) Res.string.desktop_exit_full else Res.string.desktop_full,
                                ),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Нижняя кино-панель управления (как в TV `player.webp`)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)),
                            ),
                        )
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Линия 1: Акцентная кнопка Play/Pause + время + seekbar + длительность
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(width = 56.dp, height = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("togglePause")
                                .clickable(onClick = onTogglePause),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(
                                        if (playback.playing) Res.string.desktop_pause else Res.string.desktop_resume,
                                    ),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        Text(
                            text = formatPlaybackTime(playback.positionSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )

                        if (playback.durationSeconds > 0) {
                            Slider(
                                value = (playback.positionSeconds / playback.durationSeconds)
                                    .toFloat()
                                    .coerceIn(0f, 1f),
                                onValueChange = { onSeekSeconds(it * playback.durationSeconds) },
                                modifier = Modifier.weight(1f).testTag("seek"),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                ),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        Text(
                            text = formatPlaybackTime(playback.durationSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }

                    // Линия 2: Перемотка/громкость слева, pill-контролы озвучки/источника/качества/скорости/субтитров справа
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (ui.hasPrevEpisode) {
                            PlayerGlassIconButton(
                                onClick = { onEvent(PlayerState.Event.PrevEpisode) },
                                modifier = Modifier.testTag("overlay.prevEpisode"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = stringResource(Res.string.desktop_prev_episode),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (playback.durationSeconds > 0) {
                            PlayerGlassIconButton(
                                onClick = { onSeekSeconds((playback.positionSeconds - 10.0).coerceAtLeast(0.0)) },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = stringResource(Res.string.desktop_seek_back),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            PlayerGlassIconButton(
                                onClick = {
                                    onSeekSeconds((playback.positionSeconds + 10.0).coerceAtMost(playback.durationSeconds))
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forward10,
                                    contentDescription = stringResource(Res.string.desktop_seek_forward),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                        Slider(
                            value = volume,
                            onValueChange = onVolumeChange,
                            modifier = Modifier.width(104.dp).testTag("volume"),
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                            ),
                        )

                        Spacer(Modifier.weight(1f))

                        if (ui.dubbingNames.size > 1) {
                            Box {
                                PlayerControlPill(
                                    text = ui.activeDubbingLabel.ifBlank { stringResource(Res.string.desktop_dubbing) },
                                    onClick = { openMenu = OverlayMenu.DUBBING },
                                )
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

                        if (ui.balancerNames.size > 1) {
                            Box {
                                PlayerControlPill(
                                    text = ui.activeBalancerLabel.ifBlank { stringResource(Res.string.desktop_playback) },
                                    onClick = { openMenu = OverlayMenu.BALANCER },
                                )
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

                        if (ui.qualityLabels.isNotEmpty()) {
                            Box {
                                PlayerControlPill(
                                    text = ui.activeQuality?.takeIf { it.isNotBlank() }
                                        ?: stringResource(Res.string.desktop_quality),
                                    onClick = { openMenu = OverlayMenu.QUALITY },
                                )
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
                            PlayerControlPill(
                                text = "${"%.2f".format(state.selectedSpeed).trimEnd('0').trimEnd('.')}×",
                                onClick = { openMenu = OverlayMenu.SPEED },
                            )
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
                            PlayerGlassIconButton(
                                onClick = { openMenu = OverlayMenu.SUBTITLES },
                                modifier = Modifier.testTag("overlay.subtitle"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Subtitles,
                                    contentDescription = stringResource(Res.string.desktop_subtitle),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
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

                        if (ui.hasNextEpisode) {
                            PlayerGlassIconButton(
                                onClick = { onEvent(PlayerState.Event.NextEpisode()) },
                                modifier = Modifier.testTag("overlay.nextEpisode"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = stringResource(Res.string.desktop_next_episode),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    // Выдвижная полоса серий (как «∨ Серии» в TV `player.webp`)
                    if (ui.episodes.size > 1) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { episodesDrawerOpen = !episodesDrawerOpen }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = DesktopIcons.ChevronDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.desktop_episodes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            AnimatedVisibility(visible = episodesDrawerOpen) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(ui.episodes) { ep ->
                                        DesktopFilterPill(
                                            text = "$episodeLabel ${ep.number}",
                                            selected = ep.number == ui.activeEpisode,
                                            onClick = {
                                                episodesDrawerOpen = false
                                                onEvent(PlayerState.Event.EpisodeSelected(ep.number))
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
    }
}

@Composable
private fun PlayerGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun PlayerControlPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
