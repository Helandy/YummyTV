package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.service.PlayerMediaItemUpdater
import su.afk.yummy.tv.feature.player.ui.common.android.service.rememberPlayerPlaybackConfig
import su.afk.yummy.tv.feature.player.ui.common.android.utils.buildPlayerMediaItemConfig
import su.afk.yummy.tv.feature.player.ui.common.android.utils.buildPlayerMediaItemKey
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerMediaItemMeta
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerPlaybackKey

/** Ключ воспроизведения текущего потока: пересчитывается только от того, что в него входит. */
@Composable
fun rememberPlayerPlaybackKey(
    state: PlayerState.State,
    url: String,
): String = remember(
    url,
    state.streamHeaders,
    state.offlineCacheKey,
    state.retryKey,
    // Side-loaded subtitles are part of the MediaItem, so a new pick has to rebuild the key.
    state.selectedAllohaSubtitleIndex,
    state.activeExternalSubtitle?.localFileUri,
) {
    playerPlaybackKey(state = state, url = url)
}

/**
 * Отдаёт плееру media item текущего потока, общий для ТВ и мобилки: переподготовка при смене
 * [playbackKey], обновление метаданных медиа-сессии без переподготовки, затем playWhenReady.
 *
 * Позиция старта нового потока берётся из ViewModel ([PlayerState.State.playbackPositionMs]):
 * события, пересобирающие поток (качество, дорожка, субтитры), заранее кладут туда точную позицию.
 */
@Composable
fun PlayerMediaItemEffect(
    player: Player?,
    playbackKey: String,
    state: PlayerState.State,
    playback: PlayerPlaybackUiState,
    shouldPlay: () -> Boolean,
) {
    val playbackConfig = rememberPlayerPlaybackConfig()
    val mediaItemUpdater = remember { PlayerMediaItemUpdater() }
    val meta = playerMediaItemMeta(playback)
    val mediaItemKey = remember(playbackKey, state.animeTitle, meta, state.artworkUrl) {
        buildPlayerMediaItemKey(
            playbackKey = playbackKey,
            animeTitle = state.animeTitle,
            meta = meta,
            artworkUrl = state.artworkUrl,
        )
    }
    val currentState by rememberUpdatedState(state)
    val currentPlayback by rememberUpdatedState(playback)
    val currentShouldPlay by rememberUpdatedState(shouldPlay)
    var appliedSyncOffsetMs by remember { mutableLongStateOf(state.subtitleSyncOffsetMs) }

    LaunchedEffect(player, state.subtitleSyncOffsetMs) {
        val targetOffsetMs = state.subtitleSyncOffsetMs
        playbackConfig.setSubtitleSyncOffsetMs(targetOffsetMs)
        val activePlayer = player ?: return@LaunchedEffect
        if (targetOffsetMs == appliedSyncOffsetMs) return@LaunchedEffect
        // Короткий дебаунс для серии быстрых нажатий ±0.5 с: внутри уже загруженного буфера
        // seekTo(currentPosition) мгновенно пересчитает текущую реплику без сетевого ребуфера.
        delay(SUBTITLE_SYNC_SEEK_DEBOUNCE_MS)
        appliedSyncOffsetMs = targetOffsetMs
        if (activePlayer.playbackState == Player.STATE_READY) {
            activePlayer.seekTo(activePlayer.currentPosition)
        }
    }

    LaunchedEffect(
        player,
        playbackKey,
        mediaItemKey,
        playback.activeIframeUrl,
        playback.videoHeightCap,
        playback.videoHeightPinned,
    ) {
        val activePlayer = player ?: return@LaunchedEffect
        mediaItemUpdater.update(
            player = activePlayer,
            playbackConfig = playbackConfig,
            config = buildPlayerMediaItemConfig(
                playbackKey = playbackKey,
                mediaItemKey = mediaItemKey,
                url = currentPlayback.playbackUrl,
                state = currentState,
                playback = currentPlayback,
                meta = meta,
                durationMs = currentState.playbackDurationMs,
                playbackPositionMs = currentState.playbackPositionMs,
            ),
        )
        activePlayer.playWhenReady = currentShouldPlay()
    }
}

private const val SUBTITLE_SYNC_SEEK_DEBOUNCE_MS = 300L
