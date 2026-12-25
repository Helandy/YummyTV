package su.afk.yummy.tv.di.feature.player.presentation

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.player.behavior.AllohaSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.DefaultSourceBehavior
import su.afk.yummy.tv.feature.player.delegate.PlayerNavigationDelegate
import su.afk.yummy.tv.feature.player.delegate.PlayerOfflineSourceLoader
import su.afk.yummy.tv.feature.player.delegate.PlayerPreferencesBinder
import su.afk.yummy.tv.feature.player.handler.PlayerAllohaRecoveryHandler
import su.afk.yummy.tv.feature.player.handler.PlayerAllohaTrackPreferenceHandler
import su.afk.yummy.tv.feature.player.handler.PlayerArtworkHandler
import su.afk.yummy.tv.feature.player.handler.PlayerDisplaySettingsHandler
import su.afk.yummy.tv.feature.player.handler.PlayerEpisodeFlagsHandler
import su.afk.yummy.tv.feature.player.handler.PlayerEpisodeProgressHandler
import su.afk.yummy.tv.feature.player.handler.PlayerFinalEpisodeActionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerLibraryAutoListHandler
import su.afk.yummy.tv.feature.player.handler.PlayerOpenSubtitlesHandler
import su.afk.yummy.tv.feature.player.handler.PlayerPlaybackProgressHandler
import su.afk.yummy.tv.feature.player.handler.PlayerPlaybackRetryHandler
import su.afk.yummy.tv.feature.player.handler.PlayerProgressHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSettingsHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSourceSelectionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSourceStreamHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamHandler
import su.afk.yummy.tv.feature.player.host.PlayerHostNavigation
import su.afk.yummy.tv.feature.player.mapper.PlayerDestinationStateMapper
import su.afk.yummy.tv.feature.player.navigator.PlayerNavigator

val featurePlayerPresentationModule = module {
    factory { PlayerAnalytics(tracker = get()) }
    factory {
        PlayerViewModel.Factory { dest ->
            PlayerViewModel(
                dest = dest,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                sourceStreamHandler = get(),
                playbackProgressHandler = get(),
                preferences = get(),
                displaySettings = get(),
                finalEpisodeActionHandler = get(),
                libraryAutoListHandler = get(),
                artworkHandler = get(),
                destinationStateMapper = get(),
                sourceSelectionHandler = get(),
                episodeProgressHandler = get(),
                episodeFlagsHandler = get(),
                offlineSources = get(),
                navigation = get(),
                strings = get(),
                analytics = get(),
                allohaSource = get(),
                defaultSource = get(),
                openSubtitlesHandler = get(),
                connectivity = get(),
            )
        }
    }
    factory {
        AllohaSourceBehavior(
            recovery = get(),
            trackPreference = get(),
            analytics = get(),
            connectivity = get(),
        )
    }
    factory {
        DefaultSourceBehavior(
            retry = get(),
            analytics = get(),
            purgePlaybackCache = get(),
            connectivity = get(),
        )
    }
    factory {
        PlayerNavigationDelegate(
            nav = get(),
            detailsNavigator = get(),
            progress = get(),
            ioScope = get(named("IoApplicationScope")),
        )
    }
    factory {
        PlayerOfflineSourceLoader(
            getVideoDownload = get(),
            getDownloadedEpisodes = get(),
            getWatchProgress = get(),
            strings = get(),
        )
    }
    factory { PlayerPreferencesBinder(settings = get(), sourceStars = get(), logRecording = get()) }
    factory { PlayerAllohaRecoveryHandler() }
    factory { PlayerAllohaTrackPreferenceHandler(getPreference = get(), saveAudio = get(), saveSubtitle = get()) }
    factory { PlayerArtworkHandler(thumbnailResolver = get()) }
    factory { PlayerDisplaySettingsHandler(settings = get(), sourceSelection = get()) }
    factory { PlayerEpisodeFlagsHandler(observeEpisodeFlags = get(), appearanceSettings = get()) }
    factory { PlayerEpisodeProgressHandler(observeWatchProgress = get()) }
    factory { PlayerFinalEpisodeActionHandler(getAnimeDetails = get(), getAccountSession = get()) }
    factory {
        PlayerLibraryAutoListHandler(
            settingsStore = get(),
            getAccountSession = get(),
            getAnimeWatchProgress = get(),
            getAnimeDetails = get(),
            getAnimeListState = get(),
            setAnimeList = get(),
            upsertLibraryItem = get(),
            removeLibraryItem = get(),
            pendingMutationQueue = get(),
        )
    }
    factory {
        PlayerOpenSubtitlesHandler(
            searchOpenSubtitles = get(),
            downloadOpenSubtitles = get(),
            episodeMetadataRepository = get(),
            detailsRepository = get(),
            settingsStore = get(),
            strings = get(),
        )
    }
    factory { PlayerPlaybackProgressHandler(progressHandler = get(), analytics = get()) }
    factory { PlayerPlaybackRetryHandler() }
    factory {
        PlayerProgressHandler(
            saveWatchProgress = get(),
            saveContinueTargetUseCase = get(),
            suppressContinueWatchingDisplayUseCase = get(),
            settingsStore = get(),
            saveVideoWatchProgress = get(),
            pendingMutationQueue = get(),
        )
    }
    factory { PlayerSettingsHandler(settingsStore = get()) }
    factory { PlayerSourceSelectionHandler() }
    factory { PlayerSourceStreamHandler(streamHandler = get(), getPlayerSourceGraph = get(), analytics = get()) }
    factory {
        PlayerStreamHandler(
            getWatchProgress = get(),
            settingsStore = get(),
            resolvePlayerStream = get(),
            invalidatePlayerStreamCache = get(),
            releasePlayerStreamSessions = get(),
            forgetExtraSourceSelection = get(),
            strings = get(),
            connectivity = get(),
        )
    }
    single { PlayerHostNavigation(nav = get()) }
    factory { PlayerDestinationStateMapper() }
    factory { PlayerNavigator() }
    single<IPlayerNavigator> { get<PlayerNavigator>() }
}
