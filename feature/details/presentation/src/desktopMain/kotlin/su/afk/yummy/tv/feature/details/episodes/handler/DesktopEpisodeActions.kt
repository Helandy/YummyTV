package su.afk.yummy.tv.feature.details.episodes.handler

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.isWatchedProgress

/** Apply the same local and remote mark as the Android episode menu. */
class DesktopEpisodeActions internal constructor(private val handler: EpisodeWatchedHandler) {
    suspend fun toggle(
        animeId: Int,
        video: AnimeVideo,
        group: List<AnimeVideo>,
        progress: AnimeWatchProgress?,
        meta: EpisodeMeta,
        signedIn: Boolean,
    ): Boolean = if (progress?.isWatchedProgress() == true) {
        handler.unmarkWatched(animeId, video.episode, group, signedIn)
    } else {
        handler.markWatched(animeId, video.episode, group, video.dubbing, progress, meta, signedIn)
    }
}
