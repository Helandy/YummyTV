package su.afk.yummy.tv.feature.details.episodes

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeInfoUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeEpisodeFlagsUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeWatchProgressUseCase
import su.afk.yummy.tv.domain.anime.usecase.RefreshAnimeVideosUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoDownloadStatusesUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterEpisodesUseCase
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayerNavigationHandler
import su.afk.yummy.tv.feature.details.details.handler.SourceStarsHandler
import su.afk.yummy.tv.feature.details.details.handler.playback
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeDownloadHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchLaterHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchedHandler
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_download_enqueue_error
import su.afk.yummy.tv.feature.details.resources.details_download_replace_delete_error
import su.afk.yummy.tv.feature.details.resources.details_download_resolving_quality
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_added
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_removed
import su.afk.yummy.tv.feature.details.resources.details_episode_watched_sync_failed
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

internal fun createAndroidEpisodesViewModel(
    animeId: Int,
    pendingEpisode: String?,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    appLifecycleSettingsStore: AppLifecycleSettingsStore,
    videoDownloadNavigator: IVideoDownloadNavigator,
    getAnimeDetails: GetAnimeDetailsUseCase,
    observeAnimeVideos: ObserveAnimeVideosUseCase,
    getAnimeEpisodeInfo: GetAnimeEpisodeInfoUseCase,
    observeAnimeEpisodeFlags: ObserveAnimeEpisodeFlagsUseCase,
    appearanceSettingsStore: AppearanceSettingsStore,
    refreshAnimeVideos: RefreshAnimeVideosUseCase,
    observeAnimeWatchProgress: ObserveAnimeWatchProgressUseCase,
    settingsStore: PlayerSettingsStore,
    observeAccountSession: ObserveAccountSessionUseCase,
    playerNavigationHandler: DetailsPlayerNavigationHandler,
    sourceStars: SourceStarsHandler,
    downloadHandler: EpisodeDownloadHandler,
    watchedHandler: EpisodeWatchedHandler,
    watchLaterHandler: EpisodeWatchLaterHandler,
    observeVideoDownloadStatuses: ObserveVideoDownloadStatusesUseCase,
    observeWatchLaterEpisodes: ObserveWatchLaterEpisodesUseCase,
    stringProvider: StringProvider,
    analytics: DetailsAnalytics,
): EpisodesViewModel = EpisodesViewModel(
    animeId = animeId,
    pendingEpisode = pendingEpisode,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    navigateBack = { nav.back() },
    appLifecycleSettingsStore = appLifecycleSettingsStore,
    navigateDownloads = { nav.navigate(videoDownloadNavigator.getVideoDownloadDest()) },
    getAnimeDetails = getAnimeDetails,
    observeAnimeVideos = observeAnimeVideos,
    getAnimeEpisodeInfo = getAnimeEpisodeInfo,
    observeAnimeEpisodeFlags = observeAnimeEpisodeFlags,
    appearanceSettingsStore = appearanceSettingsStore,
    refreshAnimeVideos = refreshAnimeVideos,
    observeAnimeWatchProgress = observeAnimeWatchProgress,
    settingsStore = settingsStore,
    observeAccountSession = observeAccountSession,
    playerNavigationHandler = playerNavigationHandler.playback(nav),
    sourceStars = sourceStars,
    downloadHandler = downloadHandler,
    watchedHandler = watchedHandler,
    watchLaterHandler = watchLaterHandler,
    observeVideoDownloadStatuses = observeVideoDownloadStatuses,
    observeWatchLaterEpisodes = observeWatchLaterEpisodes,
    watchLaterMessage = { removed ->
        runBlocking { getString(if (removed) Res.string.details_episode_watch_later_removed else Res.string.details_episode_watch_later_added) }
    },
    textEpisodeWatchedSyncFailed = { runBlocking { getString(Res.string.details_episode_watched_sync_failed) } },
    textDownloadResolvingQuality = { runBlocking { getString(Res.string.details_download_resolving_quality) } },
    textDownloadReplaceDeleteError = { runBlocking { getString(Res.string.details_download_replace_delete_error) } },
    textDownloadEnqueueError = { runBlocking { getString(Res.string.details_download_enqueue_error) } },
    analytics = analytics,
)
