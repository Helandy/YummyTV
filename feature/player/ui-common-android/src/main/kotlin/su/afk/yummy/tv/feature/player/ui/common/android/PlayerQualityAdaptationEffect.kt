package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.utils.awaitPlaybackActive
import su.afk.yummy.tv.feature.player.utils.QualityAdaptationDecision
import su.afk.yummy.tv.feature.player.utils.QualityAdaptationPolicy

/**
 * Режим «Адаптивное» качество для ТВ и мобилки: понижает качество, когда устройство или сеть не
 * тянут текущее, и возвращает обратно при улучшении. Решения принимает [QualityAdaptationPolicy],
 * здесь только сбор сигналов плеера и отправка [PlayerState.Event.QualitySelected] с `auto = true`.
 *
 * Политика пересоздаётся при смене набора качеств (новая серия или источник), поэтому память о
 * проблемных уровнях живёт в пределах одного потока. Остановки после перемотки, пропуска опенинга и
 * замены item (смена сабов) не считаются повторными, но затянувшаяся такая остановка понижает
 * качество: иначе зависание на перемотке при слабой сети не лечится никогда.
 */
@Composable
fun PlayerQualityAdaptationEffect(
    player: Player,
    streamUrl: String,
    enabled: Boolean,
    qualities: List<String>,
    activeQuality: String?,
    ceilingHeight: Int,
    masterUrl: String? = null,
    onEvent: (PlayerState.Event) -> Unit,
) {
    val adaptive = enabled && qualities.size >= 2
    // После понижения даём новой ступени свою попытку. На нижней остаётся штатное восстановление.
    val signals = rememberPlayerQualitySignals()
    val routes by signals.dashRoutes.collectAsState()
    val hasMirrors = routes != null
    PlayerStallWatchdogEffect(
        player = player,
        recoveryKey = if (hasMirrors) streamUrl else activeQuality.takeIf { adaptive },
        refreshBeforeDowngrade = hasMirrors,
        onEvent = onEvent,
    )
    if (!adaptive) return
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentQuality by rememberUpdatedState(activeQuality)
    val currentQualities by rememberUpdatedState(qualities)
    val policy = remember(qualities, ceilingHeight, masterUrl) {
        QualityAdaptationPolicy(ceilingHeight, master = masterUrl != null)
    }

    // Любая смена качества (наша или ручная) обнуляет накопленные факты и открывает cooldown.
    LaunchedEffect(policy, activeQuality) { policy.onQualityChanged(nowMs()) }

    DisposableEffect(player, policy) {
        var wasReady = false
        var hasPlayed = false
        var seekPending = false
        fun startSeekStallIfBuffering() {
            if (seekPending && player.playbackState == Player.STATE_BUFFERING && player.playWhenReady) {
                policy.onStallStarted(nowMs(), afterSeek = true)
            }
        }

        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                // Любой управляемый разрыв (перемотка, пропуск опенинга, замена item при смене
                // сабов/озвучки) даёт буферизацию, не связанную с сетью. Идущая остановка не в счёт.
                if (reason != Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    seekPending = true
                    policy.onStallEnded()
                    // Перемотка посреди буферизации нового состояния не шлёт - таймер заводим сами.
                    if (hasPlayed) startSeekStallIfBuffering()
                }
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int,
            ) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                    seekPending = true
                    policy.onStallEnded()
                    if (hasPlayed) startSeekStallIfBuffering()
                }
            }

            override fun onPlayWhenReadyChanged(
                playWhenReady: Boolean,
                reason: Int,
            ) {
                policy.syncBuffering(playWhenReady && player.playbackState == Player.STATE_BUFFERING, nowMs())
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        policy.onStallEnded()
                        wasReady = true
                        hasPlayed = true
                        seekPending = false
                    }

                    Player.STATE_BUFFERING -> {
                        // Перемотка на возобновлении тоже шлёт SEEK, но до первого кадра это старт.
                        val countable = !hasPlayed || (wasReady && !seekPending)
                        if (countable && player.playWhenReady) {
                            policy.onStallStarted(nowMs(), startup = !hasPlayed)
                        } else {
                            startSeekStallIfBuffering()
                        }
                        wasReady = false
                    }

                    else -> {
                        wasReady = false
                        policy.onStallEnded()
                    }
                }
            }
        }
        listener.onPlaybackStateChanged(player.playbackState)
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player, policy) {
        signals.events.collect { signal ->
            when (signal) {
                is PlayerQualitySignals.Signal.DroppedFrames ->
                    policy.onDroppedFrames(signal.count, nowMs())

                is PlayerQualitySignals.Signal.Bandwidth ->
                    policy.onBandwidth(signal.bitsPerSecond)
            }
        }
    }

    LaunchedEffect(player, policy, hasMirrors) {
        while (true) {
            // На паузе и ошибке качество не оцениваем: спим до возобновления, а не тикаем каждые 5 с.
            player.awaitPlaybackActive()
            delay(if (player.playbackState == Player.STATE_BUFFERING) BUFFERING_INTERVAL_MS else EVALUATE_INTERVAL_MS)
            // Пока нет кадров, сначала восстанавливаем CDN и манифест на текущем качестве.
            if (!player.playWhenReady || (hasMirrors && player.playbackState == Player.STATE_BUFFERING)) continue
            policy.syncBuffering(player.playbackState == Player.STATE_BUFFERING, nowMs())
            val bufferedAheadMs = (player.bufferedPosition - player.currentPosition).coerceAtLeast(0L)
            val decision = policy.evaluate(currentQuality, currentQualities, bufferedAheadMs, nowMs())
            if (decision is QualityAdaptationDecision.Switch) {
                currentOnEvent(
                    PlayerState.Event.QualitySelected(
                        quality = decision.label,
                        currentPosMs = player.currentPosition.coerceAtLeast(0L),
                        auto = true,
                    ),
                )
            }
        }
    }
}

private fun nowMs(): Long = android.os.SystemClock.elapsedRealtime()

private const val BUFFERING_INTERVAL_MS = 1_000L
private const val EVALUATE_INTERVAL_MS = 5_000L
