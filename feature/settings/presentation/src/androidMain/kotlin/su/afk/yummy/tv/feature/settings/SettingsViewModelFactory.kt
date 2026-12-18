package su.afk.yummy.tv.feature.settings

import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.interface_language.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.core.utils.logging.AppLogExporter
import su.afk.yummy.tv.core.utils.system.CacheStorageInspector
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner
import su.afk.yummy.tv.core.utils.system.PlatformInfo
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SetVideoDownloadWifiOnlyUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import java.util.Optional

internal fun createAndroidSettingsViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    settingsStore: SettingsStore,
    clientPreferences: ClientPreferencesRepository,
    appClock: AppClock,
    episodePushSettingsStore: EpisodePushSettingsStore,
    appLifecycleSettingsStore: AppLifecycleSettingsStore,
    yaniAuthPreferences: YaniAuthPreferences,
    interfaceModePreferences: AppInterfaceModePreferences,
    interfaceLanguagePreferences: AppInterfaceLanguagePreferences,
    tvIntegration: ITvIntegration,
    nav: INavigationManager,
    accountNavigator: IAccountNavigator,
    libraryNavigator: ILibraryNavigator,
    analytics: SettingsAnalytics,
    observeVideoExportDestination: ObserveVideoExportDestinationUseCase,
    selectVideoExportDestination: SelectVideoExportDestinationUseCase,
    setVideoDownloadWifiOnly: SetVideoDownloadWifiOnlyUseCase,
    cacheStorageInspector: CacheStorageInspector,
    storageCleanup: StorageCleanup,
    imageCacheCleaner: ImageCacheCleaner,
    appLogExporter: AppLogExporter,
    checkAppUpdate: CheckAppUpdateUseCase,
    versionSupportChecker: VersionSupportChecker,
    getAppReleaseHistory: GetAppReleaseHistoryUseCase,
    analyticsDeviceIdProvider: AnalyticsDeviceIdProvider,
    torrServerChecker: Optional<TorrServerChecker>,
    versionName: String,
): SettingsViewModel = SettingsViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    settingsStore = settingsStore,
    clientPreferences = clientPreferences,
    appClock = appClock,
    episodePushSettingsStore = episodePushSettingsStore,
    appLifecycleSettingsStore = appLifecycleSettingsStore,
    yaniAuthPreferences = yaniAuthPreferences,
    initialMode = interfaceModePreferences.selectedMode ?: AppInterfaceMode.MOBILE,
    selectMode = interfaceModePreferences::select,
    volumeSupported = PlatformInfo.isAtLeastPie,
    themeAt = ::seasonalThemeAt,
    initialLanguage = interfaceLanguagePreferences.selectedLanguage,
    selectLanguage = interfaceLanguagePreferences::select,
    channelBrowsable = tvIntegration.previewChannelBrowsable,
    requestChannel = tvIntegration::requestPreviewChannelBrowsable,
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
    navigateAuth = { nav.navigate(accountNavigator.getLocalAuthDest()) },
    navigateTransfer = { nav.navigate(libraryNavigator.getListTransferDest()) },
    analytics = analytics,
    observeVideoExportDestination = observeVideoExportDestination,
    selectVideoExportDestination = selectVideoExportDestination,
    setVideoDownloadWifiOnly = setVideoDownloadWifiOnly,
    inspectStorage = cacheStorageInspector::inspect,
    purgeCaches = storageCleanup::purgeAllCaches,
    clearImages = imageCacheCleaner::clear,
    shareDump = { appLogExporter.shareUri(appLogExporter.buildDump()).toString() },
    saveDump = { appLogExporter.saveToStorage(appLogExporter.buildDump()) },
    checkAppUpdate = checkAppUpdate,
    versionSupportChecker = versionSupportChecker,
    getAppReleaseHistory = getAppReleaseHistory,
    analyticsDeviceIdProvider = analyticsDeviceIdProvider,
    torrServerChecker = torrServerChecker.orElse(null),
    versionName = versionName,
)
