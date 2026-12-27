package su.afk.yummy.tv.feature.videodownload.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.domain.player.usecase.ObserveWatchProgressUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.VideoDownloadViewModel
import su.afk.yummy.tv.feature.videodownload.handler.DesktopDownloadHandler
import su.afk.yummy.tv.feature.videodownload.handler.VideoDownloadEpisodeFlagsHandler
import su.afk.yummy.tv.feature.watchlater.IWatchLaterNavigator

fun desktopDownloadPresentationModule() = module {
    single { DesktopDownloadHandler(get(), get(), get(), get(named("IoApplicationScope"))) }
    factory { VideoDownloadEpisodeFlagsHandler(observeEpisodeFlags = get(), appearanceSettings = get()) }
    factory {
        val nav = get<INavigationManager>()
        val observeWatchProgress = get<ObserveWatchProgressUseCase>()
        val networkConnectivityMonitor = get<NetworkConnectivityMonitor>()
        val playerNavigator = get<IPlayerNavigator>()
        val detailsNavigator = get<IDetailsNavigator>()
        val watchLaterNavigator = get<IWatchLaterNavigator>()
        VideoDownloadViewModel(
            errorHandler = get(),
            retryStorage = get(),
            navigateBack = { nav.back() },
            appLifecycleSettingsStore = get(),
            observeVideoDownloads = get(),
            observeWatchProgress = observeWatchProgress::invoke,
            cancelOrDeleteVideoDownload = get(),
            pauseVideoDownload = get(),
            pauseAllVideoDownloads = get(),
            resumeAllVideoDownloads = get(),
            videoDownloadSettingsStore = get(),
            unmetered = networkConnectivityMonitor.isUnmetered,
            restartVideoDownload = get(),
            observeExportDestination = get(),
            selectExportDestination = get(),
            enqueueVideoExport = get(),
            cancelVideoExport = get(),
            clearVideoExportError = get(),
            clearVideoDownloadError = get(),
            checkExportedFileExists = get(),
            navigateDownload = { nav.navigate(playerNavigator.getDownloadedPlayerDest(it)) },
            navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            navigateWatchLater = { nav.navigate(watchLaterNavigator.getWatchLaterDest()) },
            episodeFlagsHandler = get(),
        )
    }
}
