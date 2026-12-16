package su.afk.yummy.tv.feature.details.details.handler

import su.afk.yummy.tv.domain.anime.usecase.GetAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetCachedAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.RefreshAnimeVideosUseCase
import su.afk.yummy.tv.feature.details.mapper.toPlayerVideoSource
import su.afk.yummy.tv.feature.details.utils.resolveDetailsContinueTarget

internal fun createAndroidDetailsVideoHandler(
    getAnimeVideos: GetAnimeVideosUseCase,
    getCachedAnimeVideos: GetCachedAnimeVideosUseCase,
    refreshAnimeVideos: RefreshAnimeVideosUseCase,
): DetailsVideoHandler = DetailsVideoHandler(
    getAnimeVideos = getAnimeVideos,
    getCachedAnimeVideos = getCachedAnimeVideos,
    refreshAnimeVideos = refreshAnimeVideos,
    resumeVideo = { id, videos, progress ->
        val target = resolveDetailsContinueTarget(animeId = id, videos = videos, watchProgress = progress)
        target?.let { videos.firstOrNull { video -> video.toPlayerVideoSource() == it.video } }
    },
)
