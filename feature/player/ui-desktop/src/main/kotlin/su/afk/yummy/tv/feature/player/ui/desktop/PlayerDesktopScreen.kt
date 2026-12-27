package su.afk.yummy.tv.feature.player.ui.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.prefs.Preferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_libvlc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_local_file
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_shortcuts
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subtitle
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.mapper.toPlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.ui.desktop.view.DesktopVlcPlayerBinder
import su.afk.yummy.tv.feature.player.ui.desktop.view.PlayerVideoOverlay
import su.afk.yummy.tv.feature.player.ui.desktop.view.VlcVideoSurface

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlayerDesktopScreen(
    state: PlayerState.State,
    effect: Flow<PlayerState.Effect>,
    onEvent: (PlayerState.Event) -> Unit,
    engine: PlaybackEngine,
) {
    val scrollState = rememberScrollState()
    val localFileTitle = stringResource(Res.string.desktop_local_file)
    val subtitleTitle = stringResource(Res.string.desktop_subtitle)
    val connectionError = stringResource(Res.string.desktop_error)
    val episodeWord = stringResource(Res.string.desktop_episode)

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

    val videoBoxModifier = Modifier
        .onPointerEvent(PointerEventType.Move) {
            overlayVisible = true
            lastInteractionTick++
        }
        .onPointerEvent(PointerEventType.Enter) {
            overlayVisible = true
            lastInteractionTick++
        }

    if (playback.fullscreen) {
        Box(modifier = Modifier.fillMaxSize().then(videoBoxModifier)) {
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
                onEvent = onEvent,
                onMenuOpenChanged = { overlayMenuOpen = it },
            )
        }
        return
    }

    BaseDesktopScreen(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = { onEvent(PlayerState.Event.Back) },
                    modifier = Modifier.testTag("playerBack"),
                ) {
                    Icon(DesktopIcons.Back, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(
                    text = state.animeTitle.ifBlank { stringResource(Res.string.desktop_playback) },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (state.animeId > 0) {
                    OutlinedButton(onClick = { onEvent(PlayerState.Event.OpenDetails) }) {
                        Text(stringResource(Res.string.desktop_details))
                    }
                }
                OutlinedButton(
                    onClick = {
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
                    },
                    modifier = Modifier.testTag("localFile"),
                ) {
                    Text(stringResource(Res.string.desktop_local_file))
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .verticalScroll(scrollState)
                    .padding(end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .then(videoBoxModifier)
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
                        onEvent = onEvent,
                        onMenuOpenChanged = { overlayMenuOpen = it },
                    )
                }

                toastMessage?.let { msg ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                val errorText = when {
                    playback.error == "libvlc" -> stringResource(Res.string.desktop_libvlc)
                    !state.playerError.isNullOrBlank() -> state.playerError
                    else -> null
                }
                if (errorText != null) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = errorText,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            Button(onClick = { onEvent(PlayerState.Event.RetryStream) }) {
                                Text(stringResource(Res.string.desktop_retry))
                            }
                        }
                    }
                }

                val posMs = (playback.positionSeconds * 1000.0).toLong().coerceAtLeast(0L)

                if (ui.episodes.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ui.episodes) { ep ->
                            val selected = ep.number == ui.activeEpisode
                            if (selected) {
                                Button(onClick = { onEvent(PlayerState.Event.EpisodeSelected(ep.number)) }) {
                                    Text("$episodeWord ${ep.number}")
                                }
                            } else {
                                FilledTonalButton(onClick = { onEvent(PlayerState.Event.EpisodeSelected(ep.number)) }) {
                                    Text("$episodeWord ${ep.number}")
                                }
                            }
                        }
                    }
                }

                if (ui.balancerNames.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(ui.balancerNames) { idx, name ->
                            if (idx == ui.currentBalancerIndex) {
                                Button(onClick = { onEvent(PlayerState.Event.BalancerSelected(idx, posMs)) }) {
                                    Text(name)
                                }
                            } else {
                                FilledTonalButton(onClick = { onEvent(PlayerState.Event.BalancerSelected(idx, posMs)) }) {
                                    Text(name)
                                }
                            }
                        }
                    }
                }

                if (ui.dubbingNames.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(ui.dubbingNames) { idx, dub ->
                            if (idx == ui.currentDubbingIndex) {
                                Button(onClick = { onEvent(PlayerState.Event.DubbingSelected(idx, posMs)) }) {
                                    Text(dub)
                                }
                            } else {
                                FilledTonalButton(onClick = { onEvent(PlayerState.Event.DubbingSelected(idx, posMs)) }) {
                                    Text(dub)
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = stringResource(Res.string.desktop_shortcuts),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
