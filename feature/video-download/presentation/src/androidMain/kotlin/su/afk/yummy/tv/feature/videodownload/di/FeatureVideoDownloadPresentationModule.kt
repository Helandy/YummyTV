package su.afk.yummy.tv.feature.videodownload.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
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
        VideoDownloadViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            playerNavigator = get(),
            detailsNavigator = get(),
            watchLaterNavigator = get(),
            appLifecycleSettingsStore = get(),
            observeVideoDownloads = get(),
            observeWatchProgress = get(),
            cancelOrDeleteVideoDownload = get(),
            pauseVideoDownload = get(),
            pauseAllVideoDownloads = get(),
            resumeAllVideoDownloads = get(),
            videoDownloadSettingsStore = get(),
            connectivityMonitor = get(),
            restartVideoDownload = get(),
            observeExportDestination = get(),
            selectExportDestination = get(),
            enqueueVideoExport = get(),
            cancelVideoExport = get(),
            clearVideoExportError = get(),
            clearVideoDownloadError = get(),
            checkExportedFileExists = get(),
            episodeFlagsHandler = get(),
        )
    }
    factory { VideoDownloadDeepLinkResolver(videoDownloadNavigator = get()) }
    factory { VideoDownloadEpisodeFlagsHandler(observeEpisodeFlags = get(), appearanceSettings = get()) }
    factory { VideoDownloadNavigator() }
    single<IVideoDownloadNavigator> { get<VideoDownloadNavigator>() }
    factory<DeepLinkResolver>(named("FeatureVideoDownloadPresentation.bindVideoDownloadDeepLinkResolver")) {
        get<VideoDownloadDeepLinkResolver>()
    }
}
