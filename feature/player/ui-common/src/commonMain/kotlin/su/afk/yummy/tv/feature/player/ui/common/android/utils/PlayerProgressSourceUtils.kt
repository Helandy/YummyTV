package su.afk.yummy.tv.feature.player.ui.common.android.utils

import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerProgressSource

/** Источник прогресса для активной серии: по нему репортёр знает, к какой серии относится позиция. */
fun PlayerPlaybackUiState.toProgressSource(): PlayerProgressSource = PlayerProgressSource(
    episodeUrl = activeIframeUrl,
    episode = activeEpisode,
    videoId = activeVideoId,
    playerName = activeBalancerName,
    dubbing = activeDubbing,
    screenshotUrl = activeScreenshotUrl,
)
