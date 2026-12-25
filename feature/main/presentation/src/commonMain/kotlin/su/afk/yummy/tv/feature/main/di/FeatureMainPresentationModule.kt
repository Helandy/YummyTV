package su.afk.yummy.tv.feature.main.di

import androidx.navigation3.runtime.NavKey
import org.koin.dsl.module
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.seasonal.seasonalAnnouncementKey
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.feature.main.MainAnalytics
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_mutation_error_toast
import su.afk.yummy.tv.feature.playersetup.navigator.PlayerSetupDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

val featureMainPresentationModule = module {
    factory { MainAnalytics(tracker = get()) }
    factory {
        val nav = get<INavigationManager>()
        val stringProvider = get<StringProvider>()
        val networkConnectivityMonitor = get<NetworkConnectivityMonitor>()
        val interfaceModePreferences = get<AppInterfaceModePreferences>()
        MainViewModel(
            errorHandler = get(),
            retryStorage = get(),
            analytics = get(),
            settingsStore = get(),
            switchRoot = { tab, pop -> nav.switchRoot(root = tab, reselectPopToRoot = pop) },
            openSetup = { nav.navigate(PlayerSetupDestination) },
            showUpdate = { result ->
                val destination = UpdateDestination(
                    version = result.version,
                    apkUrl = result.apkUrl,
                    changelog = result.changelog,
                    required = result.required,
                    updatesCount = result.updatesCount,
                    isPrerelease = result.isPrerelease,
                )
                // Обязательное обновление заменяет текущий экран: уйти назад с него нельзя.
                if (result.required) nav.replace(destination) else nav.navigate(destination)
            },
            featureToggleUpdateObserver = get(),
            observeAccountSession = get(),
            mainSideEffectsHandler = get(),
            accountMutationErrorRepository = get(),
            mutationMessage = { stringProvider.getString(Res.string.main_mutation_error_toast) },
            themeAt = ::seasonalThemeAt,
            announcementKey = ::seasonalAnnouncementKey,
            online = networkConnectivityMonitor.isOnline,
            yaniMirrorFallback = get(),
            consumePendingSetup = interfaceModePreferences::consumePlayerSetupPending,
            observeLibraryListStatuses = get(),
            observeLibraryUserRatings = get(),
            appClock = get(),
        )
    }
    factory { MainSideEffectsHandler(
            checkAppUpdate = get(),
            versionSupportChecker = get(),
            getAccountSession = get(),
            refreshAccount = get(),
            restoreAccountSession = get(),
            settingsStore = get(),
            syncRemoteLibrary = get(),
            getNotificationCounts = get(),
        ) }
    factory<Map<RootTab, NavKey>> { RootTabsModule.provideRootTabs() }
}
