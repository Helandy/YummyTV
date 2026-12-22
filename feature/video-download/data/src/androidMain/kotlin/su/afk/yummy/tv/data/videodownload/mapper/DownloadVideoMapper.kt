package su.afk.yummy.tv.data.videodownload.mapper

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.player.model.PlayerSourceVideo

internal fun PlayerSourceVideo.toDownloadVideo() = AnimeVideo(
    id = id,
    episode = episode,
    dubbing = dubbing,
    player = player,
    playerId = playerId,
    iframeUrl = iframeUrl,
    durationSeconds = durationSeconds,
)
