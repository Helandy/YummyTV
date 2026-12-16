package su.afk.yummy.tv.feature.videodownload

import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.domain.player.usecase.ObserveWatchProgressUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CancelOrDeleteVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CancelVideoExportUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CheckExportedFileExistsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoDownloadErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoExportErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.EnqueueVideoExportUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PauseAllVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PauseVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.RestartVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ResumeAllVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.handler.VideoDownloadEpisodeFlagsHandler
import su.afk.yummy.tv.feature.watchlater.IWatchLaterNavigator

internal fun createAndroidVideoDownloadViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    appLifecycleSettingsStore: AppLifecycleSettingsStore,
    observeVideoDownloads: ObserveVideoDownloadsUseCase,
    observeWatchProgress: ObserveWatchProgressUseCase,
    cancelOrDeleteVideoDownload: CancelOrDeleteVideoDownloadUseCase,
    pauseVideoDownload: PauseVideoDownloadUseCase,
    pauseAllVideoDownloads: PauseAllVideoDownloadsUseCase,
    resumeAllVideoDownloads: ResumeAllVideoDownloadsUseCase,
    videoDownloadSettingsStore: VideoDownloadSettingsStore,
    networkConnectivityMonitor: NetworkConnectivityMonitor,
    restartVideoDownload: RestartVideoDownloadUseCase,
    observeExportDestination: ObserveVideoExportDestinationUseCase,
    selectExportDestination: SelectVideoExportDestinationUseCase,
    enqueueVideoExport: EnqueueVideoExportUseCase,
    cancelVideoExport: CancelVideoExportUseCase,
    clearVideoExportError: ClearVideoExportErrorUseCase,
    clearVideoDownloadError: ClearVideoDownloadErrorUseCase,
    checkExportedFileExists: CheckExportedFileExistsUseCase,
    playerNavigator: IPlayerNavigator,
    detailsNavigator: IDetailsNavigator,
    watchLaterNavigator: IWatchLaterNavigator,
    episodeFlagsHandler: VideoDownloadEpisodeFlagsHandler,
): VideoDownloadViewModel = VideoDownloadViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    navigateBack = { nav.back() },
    appLifecycleSettingsStore = appLifecycleSettingsStore,
    observeVideoDownloads = observeVideoDownloads,
    observeWatchProgress = observeWatchProgress::invoke,
    cancelOrDeleteVideoDownload = cancelOrDeleteVideoDownload,
    pauseVideoDownload = pauseVideoDownload,
    pauseAllVideoDownloads = pauseAllVideoDownloads,
    resumeAllVideoDownloads = resumeAllVideoDownloads,
    videoDownloadSettingsStore = videoDownloadSettingsStore,
    unmetered = networkConnectivityMonitor.isUnmetered,
    restartVideoDownload = restartVideoDownload,
    observeExportDestination = observeExportDestination,
    selectExportDestination = selectExportDestination,
    enqueueVideoExport = enqueueVideoExport,
    cancelVideoExport = cancelVideoExport,
    clearVideoExportError = clearVideoExportError,
    clearVideoDownloadError = clearVideoDownloadError,
    checkExportedFileExists = checkExportedFileExists,
    navigateDownload = { nav.navigate(playerNavigator.getDownloadedPlayerDest(it)) },
    navigateDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    navigateWatchLater = { nav.navigate(watchLaterNavigator.getWatchLaterDest()) },
    episodeFlagsHandler = episodeFlagsHandler,
)
