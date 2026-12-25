package su.afk.yummy.tv.feature.player.ui.common.android.utils

import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerProgressSource
import su.afk.yummy.tv.feature.player.model.PlayerProgressSnapshot

fun PlayerProgressSource.buildProgressSnapshot(
    positionMs: Long,
    durationMs: Long,
): PlayerProgressSnapshot? {
    if (episodeUrl.isBlank() || durationMs <= 0) return null
    return PlayerProgressSnapshot(
        episode = episode,
        episodeUrl = episodeUrl,
        videoId = videoId,
        playerName = playerName,
        dubbing = dubbing,
        screenshotUrl = screenshotUrl,
        positionMs = positionMs,
        durationMs = durationMs,
    )
}
