package su.afk.yummy.tv.feature.main.di

import androidx.navigation3.runtime.NavKey
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.MainAnalytics
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.createAndroidMainViewModel
import su.afk.yummy.tv.feature.main.di.RootTabsModule
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler

val featureMainPresentationModule = module {
    factory { MainAnalytics(tracker = get()) }
    factory { createAndroidMainViewModel(
            errorHandler = get(),
            retryStorage = get(),
            analytics = get(),
            settingsStore = get(),
            nav = get(),
            featureToggleUpdateObserver = get(),
            observeAccountSession = get(),
            mainSideEffectsHandler = get(),
            accountMutationErrorRepository = get(),
            stringProvider = get(),
            networkConnectivityMonitor = get(),
            yaniMirrorFallback = get(),
            interfaceModePreferences = get(),
            observeLibraryListStatuses = get(),
            observeLibraryUserRatings = get(),
            appClock = get(),
        ) }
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
