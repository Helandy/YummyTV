package su.afk.yummy.tv.feature.details.trailers

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeTrailersUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.navigator.DetailsTrailerPlayerDestination

internal fun createAndroidTrailersViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    getAnimeTrailers: GetAnimeTrailersUseCase,
    analytics: DetailsAnalytics,
): TrailersViewModel = TrailersViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openTrailer = { nav.navigate(
                DetailsTrailerPlayerDestination(
                    videoId = it.youtubeVideoId,
                    embedUrl = it.iframeUrl,
                    externalUrl = it.externalWatchUrl,
                ),
            ) },
    getAnimeTrailers = getAnimeTrailers,
    analytics = analytics,
)
