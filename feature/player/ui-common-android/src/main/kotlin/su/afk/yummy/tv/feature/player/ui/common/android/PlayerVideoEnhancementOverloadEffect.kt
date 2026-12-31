package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.utils.isAbove1080p
import su.afk.yummy.tv.feature.player.utils.VideoEnhancementOverloadDetector

/**
 * Следит за пропущенными кадрами при включённом улучшении видео и один раз шлёт
 * [PlayerState.Event.VideoEnhancementOverloaded], когда устройство не успевает: картинка отстаёт от звука.
 * Перемотка и смена потока заново запускают прогрев детектора.
 */
@Composable
fun PlayerVideoEnhancementOverloadEffect(
    player: Player,
    enabled: Boolean,
    disableOn1080p: Boolean = false,
    onEvent: (PlayerState.Event) -> Unit,
) {
    if (!enabled) return
    val signals = rememberPlayerQualitySignals()
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentDisableOn1080p by rememberUpdatedState(disableOn1080p)
    val detector = remember(player) { VideoEnhancementOverloadDetector().apply { reset(nowMs()) } }

    DisposableEffect(player, detector) {
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                detector.reset(nowMs())
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int,
            ) {
                detector.reset(nowMs())
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (currentDisableOn1080p) detector.reset(nowMs())
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player, detector) {
        signals.events.collect { signal ->
            if (signal is PlayerQualitySignals.Signal.DroppedFrames) {
                if (currentDisableOn1080p) {
                    val size = player.videoSize
                    if (isAbove1080p(size.width, size.height)) {
                        return@collect
                    }
                }
                if (detector.onDroppedFrames(signal.count, nowMs())) {
                    currentOnEvent(PlayerState.Event.VideoEnhancementOverloaded)
                }
            }
        }
    }
}

private fun nowMs(): Long = android.os.SystemClock.elapsedRealtime()
