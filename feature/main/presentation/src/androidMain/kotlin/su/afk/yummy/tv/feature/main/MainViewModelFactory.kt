package su.afk.yummy.tv.feature.main

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.seasonal.seasonalAnnouncementKey
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryListStatusesUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryUserRatingsUseCase
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_mutation_error_toast
import su.afk.yummy.tv.feature.playersetup.navigator.PlayerSetupDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

internal fun createAndroidMainViewModel(
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    analytics: MainAnalytics,
    settingsStore: SettingsStore,
    nav: INavigationManager,
    featureToggleUpdateObserver: FeatureToggleUpdateObserver,
    observeAccountSession: ObserveAccountSessionUseCase,
    mainSideEffectsHandler: MainSideEffectsHandler,
    accountMutationErrorRepository: AccountMutationErrorRepository,
    stringProvider: StringProvider,
    networkConnectivityMonitor: NetworkConnectivityMonitor,
    yaniMirrorFallback: YaniMirrorFallback,
    interfaceModePreferences: AppInterfaceModePreferences,
    observeLibraryListStatuses: ObserveLibraryListStatusesUseCase,
    observeLibraryUserRatings: ObserveLibraryUserRatingsUseCase,
    appClock: AppClock,
): MainViewModel = MainViewModel(
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    analytics = analytics,
    settingsStore = settingsStore,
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
    featureToggleUpdateObserver = featureToggleUpdateObserver,
    observeAccountSession = observeAccountSession,
    mainSideEffectsHandler = mainSideEffectsHandler,
    accountMutationErrorRepository = accountMutationErrorRepository,
    mutationMessage = { runBlocking { getString(Res.string.main_mutation_error_toast) } },
    themeAt = ::seasonalThemeAt,
    announcementKey = ::seasonalAnnouncementKey,
    online = networkConnectivityMonitor.isOnline,
    yaniMirrorFallback = yaniMirrorFallback,
    consumePendingSetup = interfaceModePreferences::consumePlayerSetupPending,
    observeLibraryListStatuses = observeLibraryListStatuses,
    observeLibraryUserRatings = observeLibraryUserRatings,
    appClock = appClock,
)
