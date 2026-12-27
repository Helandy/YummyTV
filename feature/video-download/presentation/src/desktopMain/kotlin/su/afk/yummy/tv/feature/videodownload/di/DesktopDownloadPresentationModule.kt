package su.afk.yummy.tv.feature.videodownload.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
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
}
