package su.afk.yummy.tv.feature.settings.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.feature.settings.ISettingsNavigator
import su.afk.yummy.tv.feature.settings.SettingsAnalytics
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.settings.createAndroidSettingsViewModel
import su.afk.yummy.tv.feature.settings.navigator.SettingsNavigator

val featureSettingsPresentationModule = module {
    factory { SettingsAnalytics(tracker = get()) }
    factory { createAndroidSettingsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            settingsStore = get(),
            appClock = get(),
            episodePushSettingsStore = get(),
            appLifecycleSettingsStore = get(),
            yaniAuthPreferences = get(),
            interfaceModePreferences = get(),
            interfaceLanguagePreferences = get(),
            tvIntegration = get(),
            nav = get(),
            accountNavigator = get(),
            libraryNavigator = get(),
            analytics = get(),
            observeVideoExportDestination = get(),
            selectVideoExportDestination = get(),
            setVideoDownloadWifiOnly = get(),
            cacheStorageInspector = get(),
            storageCleanup = get(),
            imageCacheCleaner = get(),
            appLogExporter = get(),
            checkAppUpdate = get(),
            versionSupportChecker = get(),
            getAppReleaseHistory = get(),
            analyticsDeviceIdProvider = get(),
            torrServerChecker = java.util.Optional.ofNullable(getOrNull<TorrServerChecker>()),
            versionName = get(named("appVersionName")),
        ) }
    factory { SettingsNavigator() }
    single<ISettingsNavigator> { get<SettingsNavigator>() }
}
