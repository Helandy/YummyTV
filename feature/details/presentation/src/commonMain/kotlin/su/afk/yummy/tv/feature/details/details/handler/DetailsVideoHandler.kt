package su.afk.yummy.tv.feature.details.details.handler

import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetCachedAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.RefreshAnimeVideosUseCase
import su.afk.yummy.tv.feature.details.mapper.toDetailsVideosResult
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.utils.selectInitialDetailsVideo

/** Loads details-screen videos and resolves the watch target without mutating UI state. */
internal class DetailsVideoHandler(
    private val getAnimeVideos: GetAnimeVideosUseCase,
    private val getCachedAnimeVideos: GetCachedAnimeVideosUseCase,
    private val refreshAnimeVideos: RefreshAnimeVideosUseCase,
    private val resumeVideo: (Int, List<AnimeVideo>, DetailsWatchProgressIndex) -> AnimeVideo?,
) {
    suspend fun loadCached(
        animeId: Int,
        pendingSubscriptionStates: Map<String, Boolean> = emptyMap(),
    ): DetailsVideosResult? =
        runSuspendCatching { getCachedAnimeVideos(animeId) }
            .getOrNull()
            ?.toDetailsVideosResult(pendingSubscriptionStates)

    suspend fun load(
        animeId: Int,
        pendingSubscriptionStates: Map<String, Boolean> = emptyMap(),
    ): Result<DetailsVideosResult> =
        runSuspendCatching {
            getAnimeVideos(animeId).toDetailsVideosResult(pendingSubscriptionStates)
        }

    suspend fun refresh(
        animeId: Int,
        pendingSubscriptionStates: Map<String, Boolean> = emptyMap(),
    ): Result<DetailsVideosResult> =
        runSuspendCatching {
            refreshAnimeVideos(animeId).toDetailsVideosResult(pendingSubscriptionStates)
        }

    fun resolveWatchTarget(
        animeId: Int,
        videos: List<AnimeVideo>,
        watchProgress: DetailsWatchProgressIndex,
    ): DetailsWatchTarget? {
        resumeVideo(animeId, videos, watchProgress)?.let { return DetailsWatchTarget.Continue(it) }
        return videos.selectInitialDetailsVideo()?.let { DetailsWatchTarget.Initial(it) }
    }
}
