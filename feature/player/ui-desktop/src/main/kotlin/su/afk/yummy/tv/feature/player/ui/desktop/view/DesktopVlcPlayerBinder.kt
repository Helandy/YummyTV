package su.afk.yummy.tv.feature.player.ui.desktop.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState

/**
 * Связывает общую [su.afk.yummy.tv.feature.player.PlayerViewModel] ([PlayerState]) с Desktop-движком VLC ([PlaybackEngine]).
 */
@Composable
internal fun DesktopVlcPlayerBinder(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    playback: PlaybackState,
    volume: Float,
    engine: PlaybackEngine,
    onEvent: (PlayerState.Event) -> Unit,
) {
    var sessionCounter by remember { mutableLongStateOf(0L) }
    var lastOpenedKey by remember { mutableStateOf<Triple<String, Map<String, String>, Int>?>(null) }
    var lastCompletedSession by remember { mutableLongStateOf(-1L) }
    var lastErrorSession by remember { mutableLongStateOf(-1L) }
    var lastAppliedSettingsSession by remember { mutableLongStateOf(-1L) }

    val playbackUrl = ui.playbackUrl.takeIf { it.isNotBlank() } ?: state.streamUrl.orEmpty()

    LaunchedEffect(playbackUrl, state.streamHeaders, state.retryKey) {
        if (playbackUrl.isBlank()) return@LaunchedEffect
        val key = Triple(playbackUrl, state.streamHeaders, state.retryKey)
        if (key == lastOpenedKey) return@LaunchedEffect
        lastOpenedKey = key
        val nextSession = ++sessionCounter
        val startSeconds = (state.resumeFromMs.coerceAtLeast(0L)) / 1000.0
        engine.open(
            url = playbackUrl,
            headers = state.streamHeaders,
            startSeconds = startSeconds,
            sessionId = nextSession,
        )
    }

    LaunchedEffect(playback.ready, playback.sessionId, state.selectedSpeed, volume) {
        if (!playback.ready) return@LaunchedEffect
        if (playback.sessionId != lastAppliedSettingsSession) {
            lastAppliedSettingsSession = playback.sessionId
            engine.setVolume(volume.toInt())
            engine.setSpeed(state.selectedSpeed.toDouble())
        }
    }

    LaunchedEffect(state.selectedSpeed, playback.ready) {
        if (playback.ready) {
            engine.setSpeed(state.selectedSpeed.toDouble())
        }
    }

    LaunchedEffect(state.activeExternalSubtitle?.localFileUri, playback.ready) {
        val uri = state.activeExternalSubtitle?.localFileUri
        if (playback.ready && !uri.isNullOrBlank()) {
            engine.addSubtitle(uri)
        }
    }

    LaunchedEffect(state.selectedAllohaSubtitleIndex, state.allohaSubtitles, playback.ready) {
        val idx = state.selectedAllohaSubtitleIndex ?: return@LaunchedEffect
        val url = state.allohaSubtitles.getOrNull(idx)?.url
        if (playback.ready && !url.isNullOrBlank()) {
            engine.addSubtitle(url)
        }
    }

    LaunchedEffect(playback.positionSeconds, playback.durationSeconds, playback.playing, playback.ready) {
        if (!playback.ready) return@LaunchedEffect
        onEvent(
            PlayerState.Event.PlaybackPositionChanged(
                positionMs = (playback.positionSeconds * 1000.0).toLong().coerceAtLeast(0L),
                durationMs = (playback.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
                episodeUrl = ui.activeIframeUrl,
                isPlayed = playback.playing,
            ),
        )
    }

    LaunchedEffect(playback.completed, playback.sessionId) {
        if (playback.completed && playback.sessionId != lastCompletedSession) {
            lastCompletedSession = playback.sessionId
            onEvent(
                PlayerState.Event.EpisodeCompleted(
                    positionMs = (playback.positionSeconds * 1000.0).toLong().coerceAtLeast(0L),
                    durationMs = (playback.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
                    episodeUrl = ui.activeIframeUrl,
                ),
            )
        }
    }

    LaunchedEffect(playback.error, playback.sessionId) {
        val err = playback.error ?: return@LaunchedEffect
        if (err == "libvlc" || playback.sessionId == lastErrorSession) return@LaunchedEffect
        lastErrorSession = playback.sessionId
        onEvent(
            PlayerState.Event.PlaybackError(
                message = err,
                errorCode = err,
                positionMs = (playback.positionSeconds * 1000.0).toLong().coerceAtLeast(0L),
            ),
        )
    }
}
