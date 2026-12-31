package su.afk.yummy.tv.feature.player.ui.desktop.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_skip_segment
import su.afk.yummy.tv.feature.player.PlayerSkipSegment
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.model.PlayerSkipType
import su.afk.yummy.tv.feature.player.ui.desktop.view.overlay.OverlayMenu
import su.afk.yummy.tv.feature.player.ui.desktop.view.overlay.PlayerOverlayControlsRow
import su.afk.yummy.tv.feature.player.ui.desktop.view.overlay.PlayerOverlayEpisodesDrawer
import su.afk.yummy.tv.feature.player.ui.desktop.view.overlay.PlayerOverlayTimelineRow
import su.afk.yummy.tv.feature.player.ui.desktop.view.overlay.PlayerOverlayTopBar
import java.time.LocalTime
import java.time.format.DateTimeFormatter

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
    val isLoading =
        state.resolveStatus != null ||
            (!playback.ready && playback.error == null && state.playerError == null && !state.streamUrl.isNullOrBlank())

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
                PlayerOverlayTopBar(
                    state = state,
                    ui = ui,
                    playback = playback,
                    episodeLabel = episodeLabel,
                    clockText = clockText,
                    onPickLocalFile = onPickLocalFile,
                    onToggleFullscreen = onToggleFullscreen,
                    onEvent = onEvent,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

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
                    PlayerOverlayTimelineRow(
                        playback = playback,
                        onTogglePause = onTogglePause,
                        onSeekSeconds = onSeekSeconds,
                    )

                    // Линия 2: Перемотка/громкость слева, pill-контролы озвучки/источника/качества/скорости/субтитров
                    PlayerOverlayControlsRow(
                        state = state,
                        ui = ui,
                        playback = playback,
                        posMs = posMs,
                        volume = volume,
                        openMenu = openMenu,
                        onOpenMenuChange = { openMenu = it },
                        onVolumeChange = onVolumeChange,
                        onSeekSeconds = onSeekSeconds,
                        onPickLocalSubtitle = onPickLocalSubtitle,
                        onEvent = onEvent,
                    )

                    // Выдвижная полоса серий (как «∨ Серии» в TV `player.webp`)
                    if (ui.episodes.size > 1) {
                        PlayerOverlayEpisodesDrawer(
                            episodes = ui.episodes,
                            activeEpisode = ui.activeEpisode,
                            episodeLabel = episodeLabel,
                            expanded = episodesDrawerOpen,
                            onToggleExpanded = { episodesDrawerOpen = !episodesDrawerOpen },
                            onSelectEpisode = { number ->
                                episodesDrawerOpen = false
                                onEvent(PlayerState.Event.EpisodeSelected(number))
                            },
                        )
                    }
                }
            }
        }
    }
}
