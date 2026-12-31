package su.afk.yummy.tv.feature.main.di

import androidx.navigation3.runtime.NavKey
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceModePreferences
import su.afk.yummy.tv.feature.library.GuestLibraryTransferPromptTrigger
import su.afk.yummy.tv.feature.main.MainAnalytics
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler

val featureMainPresentationModule = module {
    single { GuestLibraryTransferPromptTrigger() }
    factory { MainAnalytics(tracker = get()) }
    factory {
        val interfaceModePreferences = get<AppInterfaceModePreferences>()
        MainViewModel(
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
            connectivityMonitor = get(),
            yaniMirrorFallback = get(),
            observeLibraryListStatuses = get(),
            observeLibraryUserRatings = get(),
            appClock = get(),
            ensureYaniDevAppToken = get(),
            consumePendingSetup = interfaceModePreferences::consumePlayerSetupPending,
            guestLibraryTransferTrigger = get(),
        )
    }
    factory {
        MainSideEffectsHandler(
            checkAppUpdate = get(),
            versionSupportChecker = get(),
            getAccountSession = get(),
            refreshAccount = get(),
            restoreAccountSession = get(),
            settingsStore = get(),
            syncRemoteLibrary = get(),
            getNotificationCounts = get(),
            getGuestLibrarySummary = get(),
            transferGuestLibrary = get(),
        )
    }
    factory<Map<RootTab, NavKey>> { RootTabsModule.provideRootTabs() }
}
