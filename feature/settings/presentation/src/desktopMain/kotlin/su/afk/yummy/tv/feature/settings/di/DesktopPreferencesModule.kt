package su.afk.yummy.tv.feature.settings.di

import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.utils.system.CacheStorageReport
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetLatestAppReleaseUseCase
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRestartStream
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.model.VideoExportSource
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SetVideoDownloadWifiOnlyUseCase
import su.afk.yummy.tv.feature.settings.SettingsAnalytics
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

fun desktopPreferencesPresentationModule() = module {
    factory { SettingsAnalytics(tracker = get()) }
    factory {
        val nav = get<INavigationManager>()
        val settingsStore = get<SettingsStore>()
        val versionName = get<String>(named("appVersionName"))
        val exportRepository = desktopVideoExportRepository(settingsStore)
        val downloadRepository = desktopVideoDownloadRepository(settingsStore)
        val noOpPrefetch = object : UpdatePrefetchRepository {
            override suspend fun cachedRelease(): AppRelease? = null
            override suspend fun prepare(release: AppRelease, automatic: Boolean): Boolean = false
            override suspend fun clear() = Unit
        }
        val versionSupportChecker = object : VersionSupportChecker {
            override fun isCurrentVersionSupported(): Boolean = true
        }
        val analyticsDeviceIdProvider = object : AnalyticsDeviceIdProvider {
            override suspend fun deviceId(): String? = null
        }
        SettingsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            settingsStore = settingsStore,
            clientPreferences = get(),
            appClock = get(),
            episodePushSettingsStore = get(),
            appLifecycleSettingsStore = get(),
            yaniAuthPreferences = get(),
            initialMode = AppInterfaceMode.MOBILE,
            selectMode = {},
            volumeSupported = false,
            themeAt = ::seasonalThemeAt,
            initialLanguage = AppInterfaceLanguage.DEFAULT,
            selectLanguage = {},
            channelBrowsable = MutableStateFlow(false),
            requestChannel = {},
            showUpdate = { release, required ->
                val destination = UpdateDestination(
                    version = release.version,
                    apkUrl = release.apkUrl,
                    changelog = release.changelog,
                    required = required,
                    updatesCount = release.updatesCount,
                    isPrerelease = release.isPrerelease,
                )
                if (required) nav.replace(destination) else nav.navigate(destination)
            },
            navigateBack = { nav.back() },
            navigateHomeBlocks = { nav.navigate(SettingsHomeBlocksDestination) },
            navigateSections = { nav.navigate(SettingsDetailsSectionsDestination) },
            navigateTabOrder = { nav.navigate(SettingsLibraryTabOrderDestination) },
            navigateCategory = { nav.navigate(SettingsCategoryDestination(it)) },
            navigateAuth = {},
            navigateTransfer = {},
            analytics = get(),
            observeVideoExportDestination = ObserveVideoExportDestinationUseCase(exportRepository),
            selectVideoExportDestination = SelectVideoExportDestinationUseCase(exportRepository),
            setVideoDownloadWifiOnly = SetVideoDownloadWifiOnlyUseCase(downloadRepository),
            inspectStorage = { CacheStorageReport(emptyList(), 0L) },
            purgeCaches = {},
            clearImages = {},
            shareDump = { "" },
            saveDump = { "" },
            checkAppUpdate = CheckAppUpdateUseCase(
                latest = GetLatestAppReleaseUseCase(get()),
                prefetch = noOpPrefetch,
                current = versionName,
            ),
            versionSupportChecker = versionSupportChecker,
            getAppReleaseHistory = get(),
            analyticsDeviceIdProvider = analyticsDeviceIdProvider,
            torrServerChecker = getOrNull<TorrServerChecker>(),
            versionName = versionName,
        )
    }
}

private fun desktopVideoExportRepository(settingsStore: SettingsStore) = object : VideoDownloadExportRepository {
    override fun observeDestination(): Flow<VideoExportDestination?> =
        settingsStore.videoExportDirectoryName.map { name ->
            name.takeIf { it.isNotBlank() }?.let { display ->
                VideoExportDestination(
                    uri = File(display).toURI().toASCIIString(),
                    displayName = display,
                )
            }
        }

    override suspend fun selectDestination(uri: String): VideoExportDestination {
        val display = uri.trim()
        val resolvedUri = if (display.startsWith("file:")) display else File(display).toURI().toASCIIString()
        settingsStore.setVideoExportDirectory(resolvedUri, display)
        return VideoExportDestination(uri = resolvedUri, displayName = display)
    }

    override suspend fun isDestinationWritable(uri: String): Boolean = false
    override suspend fun exportedFileExists(uri: String): Boolean = false
    override suspend fun enqueue(
        downloadIds: List<Long>,
        destination: VideoExportDestination,
        source: VideoExportSource,
    ) = Unit
    override suspend fun enqueueAutoExportIfEnabled(downloadId: Long) = Unit
    override suspend fun cancel(downloadId: Long) = Unit
    override suspend fun updateState(
        downloadId: Long,
        status: VideoExportStatus,
        progress: Float?,
        destinationUri: String?,
        exportedFileUri: String?,
        errorMessage: String?,
    ) = Unit
}

private fun desktopVideoDownloadRepository(settingsStore: SettingsStore) = object : VideoDownloadRepository {
    override fun observeDownloads(): Flow<List<VideoDownloadItem>> = MutableStateFlow(emptyList())
    override fun observeStatuses(animeId: Int): Flow<Map<String, VideoDownloadItem>> = MutableStateFlow(emptyMap())
    override suspend fun getDownload(id: Long): VideoDownloadItem? = null
    override suspend fun enqueue(request: VideoDownloadRequest): VideoDownloadItem =
        error("Not supported by settings adapter")
    override suspend fun pause(id: Long) = Unit
    override suspend fun pauseAll() = Unit
    override suspend fun resumeAll() = Unit
    override suspend fun setWifiOnly(enabled: Boolean) = settingsStore.setVideoDownloadWifiOnly(enabled)
    override suspend fun cancelOrDelete(id: Long) = Unit
    override suspend fun restart(id: Long, stream: VideoDownloadRestartStream?) = Unit
    override suspend fun updatePreparedStream(id: Long, stream: VideoDownloadRestartStream) = Unit
    override suspend fun updateStatus(
        id: Long,
        status: VideoDownloadStatus,
        progress: Float?,
        bytesDownloaded: Long?,
        totalBytes: Long?,
        errorMessage: String?,
    ) = Unit
}
