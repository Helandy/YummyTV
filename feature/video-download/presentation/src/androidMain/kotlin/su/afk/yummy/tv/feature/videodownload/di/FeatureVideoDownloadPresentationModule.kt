package su.afk.yummy.tv.feature.videodownload.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator
import su.afk.yummy.tv.feature.videodownload.VideoDownloadViewModel
import su.afk.yummy.tv.feature.videodownload.createAndroidVideoDownloadViewModel
import su.afk.yummy.tv.feature.videodownload.deeplink.VideoDownloadDeepLinkResolver
import su.afk.yummy.tv.feature.videodownload.handler.VideoDownloadEpisodeFlagsHandler
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadNavigator

val featureVideoDownloadPresentationModule = module {
    factory {
        createAndroidVideoDownloadViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            appLifecycleSettingsStore = get(),
            observeVideoDownloads = get(),
            observeWatchProgress = get(),
            cancelOrDeleteVideoDownload = get(),
            pauseVideoDownload = get(),
            pauseAllVideoDownloads = get(),
            resumeAllVideoDownloads = get(),
            videoDownloadSettingsStore = get(),
            networkConnectivityMonitor = get(),
            restartVideoDownload = get(),
            observeExportDestination = get(),
            selectExportDestination = get(),
            enqueueVideoExport = get(),
            cancelVideoExport = get(),
            clearVideoExportError = get(),
            clearVideoDownloadError = get(),
            checkExportedFileExists = get(),
            playerNavigator = get(),
            detailsNavigator = get(),
            watchLaterNavigator = get(),
            episodeFlagsHandler = get(),
        )
    }
    factory { VideoDownloadDeepLinkResolver(videoDownloadNavigator = get()) }
    factory { VideoDownloadEpisodeFlagsHandler(observeEpisodeFlags = get(), appearanceSettings = get()) }
    factory { VideoDownloadNavigator() }
    single<IVideoDownloadNavigator> { get<VideoDownloadNavigator>() }
    factory<DeepLinkResolver>(named("FeatureVideoDownloadPresentation.bindVideoDownloadDeepLinkResolver")) { get<VideoDownloadDeepLinkResolver>() }
}
