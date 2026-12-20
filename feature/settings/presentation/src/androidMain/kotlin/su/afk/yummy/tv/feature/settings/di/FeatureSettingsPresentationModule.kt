package su.afk.yummy.tv.feature.settings.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.interface_language.AppInterfaceLanguagePreferences
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.storage.maintenance.StorageCleanup
import su.afk.yummy.tv.core.tv.api.ITvIntegration
import su.afk.yummy.tv.core.utils.logging.AppLogExporter
import su.afk.yummy.tv.core.utils.system.CacheStorageInspector
import su.afk.yummy.tv.core.utils.system.ImageCacheCleaner
import su.afk.yummy.tv.core.utils.system.PlatformInfo
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.settings.ISettingsNavigator
import su.afk.yummy.tv.feature.settings.SettingsAnalytics
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategoryDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsDetailsSectionsDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsHomeBlocksDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsLibraryTabOrderDestination
import su.afk.yummy.tv.feature.settings.navigator.SettingsNavigator
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

val featureSettingsPresentationModule = module {
    factory { SettingsAnalytics(tracker = get()) }
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val libraryNavigator = get<ILibraryNavigator>()
        val interfaceModePreferences = get<AppInterfaceModePreferences>()
        val interfaceLanguagePreferences = get<AppInterfaceLanguagePreferences>()
        val tvIntegration = get<ITvIntegration>()
        val cacheStorageInspector = get<CacheStorageInspector>()
        val storageCleanup = get<StorageCleanup>()
        val imageCacheCleaner = get<ImageCacheCleaner>()
        val appLogExporter = get<AppLogExporter>()
        SettingsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            settingsStore = get(),
            clientPreferences = get(),
            appClock = get(),
            episodePushSettingsStore = get(),
            appLifecycleSettingsStore = get(),
            yaniAuthPreferences = get(),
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
            navigateHistory = { nav.navigate(UpdateDestination(version = "", apkUrl = "", changelog = "")) },
            navigateHomeBlocks = { nav.navigate(SettingsHomeBlocksDestination) },
            navigateSections = { nav.navigate(SettingsDetailsSectionsDestination) },
            navigateTabOrder = { nav.navigate(SettingsLibraryTabOrderDestination) },
            navigateCategory = { nav.navigate(SettingsCategoryDestination(it)) },
            navigateAuth = { nav.navigate(accountNavigator.getLocalAuthDest()) },
            navigateTransfer = { nav.navigate(libraryNavigator.getListTransferDest()) },
            analytics = get(),
            observeVideoExportDestination = get(),
            selectVideoExportDestination = get(),
            setVideoDownloadWifiOnly = get(),
            inspectStorage = cacheStorageInspector::inspect,
            purgeCaches = storageCleanup::purgeAllCaches,
            clearImages = imageCacheCleaner::clear,
            shareDump = { appLogExporter.shareUri(appLogExporter.buildDump()).toString() },
            saveDump = { appLogExporter.saveToStorage(appLogExporter.buildDump()) },
            checkAppUpdate = get(),
            versionSupportChecker = get(),
            getAppReleaseHistory = get(),
            analyticsDeviceIdProvider = get(),
            torrServerChecker = getOrNull<TorrServerChecker>(),
            versionName = get(named("appVersionName")),
        )
    }
    factory { SettingsNavigator() }
    single<ISettingsNavigator> { get<SettingsNavigator>() }
}
