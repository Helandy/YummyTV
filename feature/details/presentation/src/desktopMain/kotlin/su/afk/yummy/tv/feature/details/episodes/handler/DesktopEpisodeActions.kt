package su.afk.yummy.tv.feature.details.episodes.handler

import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeEpisodeFlagsUseCase
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore

import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeInfoUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.AddWatchLaterEpisodeUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterEpisodesUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.RemoveWatchLaterEpisodeUseCase

/** Apply the same local and remote mark as the Android episode menu. */
class DesktopEpisodeActions internal constructor(
    private val handler: EpisodeWatchedHandler,
    val flags: ObserveAnimeEpisodeFlagsUseCase,
    val appearance: AppearanceSettingsStore,
    private val info: GetAnimeEpisodeInfoUseCase,
    val observeLater: ObserveWatchLaterEpisodesUseCase,
    val addLater: AddWatchLaterEpisodeUseCase,
    val removeLater: RemoveWatchLaterEpisodeUseCase,
) {
    suspend fun episodeInfo(id: Int) = runSuspendCatching { info(id) }.getOrDefault(emptyMap())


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
