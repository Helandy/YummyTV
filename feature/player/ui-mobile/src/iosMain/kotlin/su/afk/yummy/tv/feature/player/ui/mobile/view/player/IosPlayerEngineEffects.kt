package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.mobile.engine.IosAvPlayerEngine

private const val PROGRESS_SAVE_INTERVAL_MS = 5_000L
private const val SPEED_BOOST_RATE = 2f

@Composable
internal fun IosPlayerEngineEffects(
    engine: IosAvPlayerEngine,
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    playbackConfigKey: String,
    currentUrl: String,
    playbackShouldPlay: Boolean,
    isSpeedBoostActive: Boolean,
    sleepTimerMinutes: Int,
    sleepTimerEndAtMs: Long,
    progress: PlayerPlaybackProgressState,
    reporter: PlayerProgressReporter,
    onSleepTimerElapsed: () -> Unit,
) {
    LaunchedEffect(playbackConfigKey, currentUrl) {
        val resumePos = state.playbackPositionMs.takeIf { it > 0L } ?: state.resumeFromMs
        engine.loadStream(
            playbackKey = playbackConfigKey,
            url = currentUrl,
            headers = state.streamHeaders,
            startPositionMs = resumePos,
            playWhenReady = playbackShouldPlay,
            speed = state.selectedSpeed,
        )
    }

    LaunchedEffect(playbackShouldPlay) {
        engine.setPlayWhenReady(playbackShouldPlay)
        if (!playbackShouldPlay && engine.durationMs > 0L) {
            reporter.saveProgress(positionMs = engine.positionMs, durationMs = engine.durationMs)
        }
    }

    LaunchedEffect(state.selectedSpeed, isSpeedBoostActive) {
        val effectiveSpeed = if (isSpeedBoostActive) SPEED_BOOST_RATE else state.selectedSpeed
        engine.setPlaybackSpeed(effectiveSpeed)
    }

    LaunchedEffect(sleepTimerMinutes, sleepTimerEndAtMs) {
        if (sleepTimerMinutes <= 0 || sleepTimerEndAtMs <= 0L) return@LaunchedEffect
        while (true) {
            if (sleepTimerEndAtMs - currentEpochMillis() <= 0L) {
                onSleepTimerElapsed()
                break
            }
            delay(1_000L)
        }
    }

    LaunchedEffect(engine, ui.activeIframeUrl) {
        while (true) {
            engine.syncFromPlayer()
            val pos = engine.positionMs
            val dur = engine.durationMs
            val buf = engine.bufferedPositionMs
            if (!progress.isSeeking) {
                progress.currentPosition = pos
                progress.duration = dur
                progress.bufferedProgress = if (dur > 0L) (buf.toFloat() / dur).coerceIn(0f, 1f) else 0f
            }
            if (dur > 0L) {
                reporter.notifyPositionChanged(
                    positionMs = pos,
                    durationMs = dur,
                    isPlayed = engine.isPlaying,
                )
                if (engine.isPlaying && currentEpochMillis() - reporter.lastSaveTimeMs >= PROGRESS_SAVE_INTERVAL_MS) {
                    reporter.saveProgress(positionMs = pos, durationMs = dur)
                }
            }
            delay(500L)
        }
    }
}
