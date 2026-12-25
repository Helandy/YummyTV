package su.afk.yummy.tv.feature.videodownload.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.domain.player.usecase.ObserveWatchProgressUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator
import su.afk.yummy.tv.feature.videodownload.VideoDownloadViewModel
import su.afk.yummy.tv.feature.videodownload.deeplink.VideoDownloadDeepLinkResolver
import su.afk.yummy.tv.feature.videodownload.handler.VideoDownloadEpisodeFlagsHandler
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadNavigator
import su.afk.yummy.tv.feature.watchlater.IWatchLaterNavigator

val featureVideoDownloadPresentationModule = module {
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
    factory { VideoDownloadDeepLinkResolver(videoDownloadNavigator = get()) }
    factory { VideoDownloadEpisodeFlagsHandler(observeEpisodeFlags = get(), appearanceSettings = get()) }
    factory { VideoDownloadNavigator() }
    single<IVideoDownloadNavigator> { get<VideoDownloadNavigator>() }
    factory<DeepLinkResolver>(named("FeatureVideoDownloadPresentation.bindVideoDownloadDeepLinkResolver")) { get<VideoDownloadDeepLinkResolver>() }
}
