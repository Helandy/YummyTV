package su.afk.yummy.tv.feature.details.episodes.dubbings

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeVideosUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayerNavigationHandler
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.handler.playback

internal fun createAndroidEpisodeDubbingsViewModel(
    animeId: Int,
    episode: String,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    getAnimeDetails: GetAnimeDetailsUseCase,
    getAnimeVideos: GetAnimeVideosUseCase,
    settingsStore: PlayerSettingsStore,
    playerNavigationHandler: DetailsPlayerNavigationHandler,
    sourceStars: SourceStarsHandler,
    analytics: DetailsAnalytics,
): EpisodeDubbingsViewModel = EpisodeDubbingsViewModel(
    animeId = animeId,
    episode = episode,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    navigateBack = { nav.back() },
    getAnimeDetails = getAnimeDetails,
    getAnimeVideos = getAnimeVideos,
    settingsStore = settingsStore,
    playerNavigationHandler = playerNavigationHandler.playback(nav),
    sourceStars = sourceStars,
    analytics = analytics,
)
