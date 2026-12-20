package su.afk.yummy.tv.feature.settings.di

import kotlinx.coroutines.flow.MutableStateFlow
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
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.library.ILibraryNavigator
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
        val accounts = get<IAccountNavigator>()
        val library = get<ILibraryNavigator>()
        val settingsStore = get<SettingsStore>()
        val versionName = get<String>(named("appVersionName"))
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
            navigateHistory = { nav.navigate(UpdateDestination(version = "", apkUrl = "", changelog = "")) },
            navigateHomeBlocks = { nav.navigate(SettingsHomeBlocksDestination) },
            navigateSections = { nav.navigate(SettingsDetailsSectionsDestination) },
            navigateTabOrder = { nav.navigate(SettingsLibraryTabOrderDestination) },
            navigateCategory = { nav.navigate(SettingsCategoryDestination(it)) },
            navigateAuth = { nav.navigate(accounts.getLocalAuthDest()) },
            navigateTransfer = { nav.navigate(library.getListTransferDest()) },
            analytics = get(),
            observeVideoExportDestination = get(),
            selectVideoExportDestination = get(),
            setVideoDownloadWifiOnly = get(),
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
