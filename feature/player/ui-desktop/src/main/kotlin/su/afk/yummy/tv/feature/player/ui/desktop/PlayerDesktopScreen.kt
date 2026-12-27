package su.afk.yummy.tv.feature.player.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.prefs.Preferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_libvlc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_local_file
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subtitle
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.mapper.toPlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.ui.desktop.view.DesktopVlcPlayerBinder
import su.afk.yummy.tv.feature.player.ui.desktop.view.PlayerVideoOverlay
import su.afk.yummy.tv.feature.player.ui.desktop.view.VlcVideoSurface

/**
 * Полноразмерный кинотеатральный плеер Desktop (паритет с TV `player.webp`):
 * видео занимает всю область окна в оконном и полноэкранном режимах,
 * все элементы управления — полупрозрачные pill-контролы и выдвижная панель серий поверх видео.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlayerDesktopScreen(
    state: PlayerState.State,
    effect: Flow<PlayerState.Effect>,
    onEvent: (PlayerState.Event) -> Unit,
    engine: PlaybackEngine,
) {
    val localFileTitle = stringResource(Res.string.desktop_local_file)
    val subtitleTitle = stringResource(Res.string.desktop_subtitle)
    val connectionError = stringResource(Res.string.desktop_error)

    val prefs = remember { runCatching { Preferences.userRoot().node("su/afk/yummy/desktop/player") }.getOrNull() }
    var volume by remember { mutableFloatStateOf(prefs?.getFloat("volume", 80f)?.coerceIn(0f, 100f) ?: 80f) }

    val playback by engine.state.collectAsState()
    val videoFrame by engine.videoFrame.collectAsState()
    val ui = remember(state, connectionError) {
        state.toPlayerPlaybackUiState(
            playerNamePrefix = "Плеер ",
            connectionErrorMessage = connectionError,
        )
    }

    DesktopVlcPlayerBinder(
        state = state,
        ui = ui,
        playback = playback,
        volume = volume,
        engine = engine,
        onEvent = onEvent,
    )

    var toastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { item ->
            if (item is PlayerState.Effect.ShowToast) {
                toastMessage = item.message
                delay(if (item.long) 4_000L else 2_500L)
                toastMessage = null
            }
        }
    }

    var overlayVisible by remember { mutableStateOf(true) }
    var overlayMenuOpen by remember { mutableStateOf(false) }
    var lastInteractionTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lastInteractionTick, overlayMenuOpen, playback.playing, playback.ready) {
        if (playback.ready && playback.playing && !overlayMenuOpen) {
            overlayVisible = true
            delay(state.controlsAutoHideSeconds.coerceAtLeast(2) * 1000L)
            overlayVisible = false
        } else {
            overlayVisible = true
        }
    }

    val onVolumeChange: (Float) -> Unit = { next ->
        val clamped = next.coerceIn(0f, 100f)
        volume = clamped
        prefs?.putFloat("volume", clamped)
        engine.setVolume(clamped.toInt())
    }

    val onPickLocalSubtitle: () -> Unit = {
        DesktopFileDialog.pickFileUri(subtitleTitle)?.let { uri ->
            engine.addSubtitle(uri)
        }
    }

    val onPickLocalFile: () -> Unit = {
        DesktopFileDialog.pickFileUri(localFileTitle)?.let { uri ->
            onEvent(
                PlayerState.Event.NavigateToDestination(
                    PlayerDestination(
                        iframeUrl = "",
                        animeTitle = "",
                        episode = "",
                        playerName = "",
                        localFileUri = uri,
                    ),
                ),
            )
        }
    }

    val errorText = when {
        playback.error == "libvlc" -> stringResource(Res.string.desktop_libvlc)
        !state.playerError.isNullOrBlank() -> state.playerError
        else -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPointerEvent(PointerEventType.Move) {
                overlayVisible = true
                lastInteractionTick++
            }
            .onPointerEvent(PointerEventType.Enter) {
                overlayVisible = true
                lastInteractionTick++
            }
            .testTag("player.videoSurface"),
    ) {
        VlcVideoSurface(
            frame = videoFrame,
            onTap = {
                overlayVisible = !overlayVisible
                lastInteractionTick++
            },
            onDoubleTap = { engine.toggleFullscreen() },
            modifier = Modifier.fillMaxSize(),
        )

        PlayerVideoOverlay(
            state = state,
            ui = ui,
            playback = playback,
            volume = volume,
            visible = overlayVisible,
            onVolumeChange = onVolumeChange,
            onTogglePause = { engine.togglePause() },
            onSeekSeconds = { engine.seek(it) },
            onToggleFullscreen = { engine.toggleFullscreen() },
            onPickLocalSubtitle = onPickLocalSubtitle,
            onPickLocalFile = onPickLocalFile,
            onEvent = onEvent,
            onMenuOpenChanged = { overlayMenuOpen = it },
        )

        toastMessage?.let { msg ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 74.dp),
                shape = MaterialTheme.shapes.medium,
                color = Color.Black.copy(alpha = 0.78f),
            ) {
                Text(
                    text = msg,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
            }
        }

        if (errorText != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 520.dp)
                    .padding(24.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    DesktopPrimaryPill(
                        text = stringResource(Res.string.desktop_retry),
                        icon = DesktopIcons.Refresh,
                        onClick = { onEvent(PlayerState.Event.RetryStream) },
                        height = 38.dp,
                    )
                }
            }
        }
    }
}
