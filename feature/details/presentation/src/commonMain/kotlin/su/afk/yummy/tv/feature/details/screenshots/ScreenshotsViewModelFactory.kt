package su.afk.yummy.tv.feature.details.screenshots

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeFramesUseCase
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.DetailsAnalytics

internal fun createAndroidScreenshotsViewModel(
    animeId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    getAnimeDetails: GetAnimeDetailsUseCase,
    getAnimeEpisodeFrames: GetAnimeEpisodeFramesUseCase,
    analytics: DetailsAnalytics,
    imageViewNavigator: IImageViewNavigator,
): ScreenshotsViewModel = ScreenshotsViewModel(
    animeId = animeId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    getAnimeDetails = getAnimeDetails,
    getAnimeEpisodeFrames = getAnimeEpisodeFrames,
    analytics = analytics,
    showImage = { url, urls, index ->
        nav.navigate(imageViewNavigator(imageUrl = url, imageUrls = urls, selectedIndex = index))
    },
)
