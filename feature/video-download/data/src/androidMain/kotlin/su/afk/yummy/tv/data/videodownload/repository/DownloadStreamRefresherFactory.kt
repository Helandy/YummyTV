package su.afk.yummy.tv.data.videodownload.repository

import su.afk.yummy.tv.data.videodownload.mapper.toDownloadVideo
import su.afk.yummy.tv.data.videodownload.strategy.DownloadPlayerStrategyResolver
import su.afk.yummy.tv.data.videodownload.utils.refreshExtraSourceIds
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.PlayerSourceRepository
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PrepareVideoDownloadQualityOptionsUseCase

internal fun createDownloadStreamRefresher(
    resolvePlayerStream: ResolvePlayerStreamUseCase,
    playerSourceRepository: PlayerSourceRepository,
    prepareDownloadQualities: PrepareVideoDownloadQualityOptionsUseCase,
    strategyResolver: DownloadPlayerStrategyResolver,
) = DefaultVideoDownloadStreamRefresher(
    prepareDownloadQualities = prepareDownloadQualities,
    sources = { item ->
        playerSourceRepository.getSources(
            animeId = item.animeId,
            forceRefreshVideos = false,
            extraSourceIds = item.refreshExtraSourceIds(),
        ).videos.map { it.toDownloadVideo() }
    },
    resolve = { item, label, force ->
        val request = PlayerStreamRequest(iframeUrl = item.iframeUrl, autoQualityLabel = label, forceRefresh = force)
        when (val result = resolvePlayerStream(request)) {
            is PlayerStreamResolveResult.Stream -> {
                val strategy = strategyResolver.resolve(item)
                DownloadStreamResolution.Stream(
                    result.url,
                    result.headers,
                    result.qualities,
                    result.qualityHeaders,
                    strategy.numericQualitiesOnly,
                    strategy.allowsQualityFallbackToHighest,
                    strategy.reusesHeadersOnRefresh,
                )
            }
            is PlayerStreamResolveResult.KodikBlocked -> DownloadStreamResolution.Failure(
                message = result.message ?: REFRESH_ERROR_MESSAGE,
                diagnostic = "KodikBlocked status=${result.statusCode}",
            )

            is PlayerStreamResolveResult.Unavailable -> DownloadStreamResolution.Failure(
                message = result.message ?: DUBBING_UNAVAILABLE_MESSAGE,
                diagnostic = "Unavailable cause=${result.cause}",
            )

            is PlayerStreamResolveResult.Failed -> DownloadStreamResolution.Failure(
                message = REFRESH_ERROR_MESSAGE,
                diagnostic = "ResolveFailed reason=${result.reason}",
            )

            PlayerStreamResolveResult.Unsupported -> DownloadStreamResolution.Failure(
                UNSUPPORTED_REFRESH_MESSAGE,
            )
        }
    },
)
