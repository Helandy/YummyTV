package su.afk.yummy.tv.feature.player.handler

import su.afk.yummy.tv.domain.player.usecase.SaveWatchProgressUseCase
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination

/** Сохраняет исходную ссылку серии, а не временный адрес CDN. */
class DesktopProgressHandler internal constructor(private val saveProgress: SaveWatchProgressUseCase) {
    suspend fun save(player: PlayerDestination, position: Long, duration: Long) {
        saveProgress(
            animeId = player.animeId,
            episode = player.episode,
            videoId = player.selectedVideoId,
            episodeUrl = player.iframeUrl.ifBlank { player.localFileUri },
            positionMs = position,
            durationMs = duration,
            animeTitle = player.animeTitle,
            posterUrl = player.posterUrl,
            playerName = player.playerName,
            dubbing = player.dubbing,
            screenshotUrl = player.selectedScreenshotUrl,
        )
    }
}
