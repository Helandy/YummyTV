package su.afk.yummy.tv.feature.main

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.seasonalAnnouncementKey
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryListStatusesUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryUserRatingsUseCase
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler
import su.afk.yummy.tv.feature.main.handler.MainUpdateCheckResult
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_mutation_error_toast
import su.afk.yummy.tv.feature.main.utils.MAIN_ONBOARDING_TOUR_ID
import su.afk.yummy.tv.feature.playersetup.navigator.PlayerSetupDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class MainViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val analytics: MainAnalytics,
    private val settingsStore: SettingsStore,
    private val nav: INavigationManager,
    private val featureToggleUpdateObserver: FeatureToggleUpdateObserver,
    private val observeAccountSession: ObserveAccountSessionUseCase,
    private val mainSideEffectsHandler: MainSideEffectsHandler,
    private val accountMutationErrorRepository: AccountMutationErrorRepository,
    private val stringProvider: StringProvider,
    private val connectivityMonitor: NetworkConnectivityMonitor,
    private val yaniMirrorFallback: YaniMirrorFallback,
    private val observeLibraryListStatuses: ObserveLibraryListStatusesUseCase,
    private val observeLibraryUserRatings: ObserveLibraryUserRatingsUseCase,
    private val appClock: AppClock,
    private val consumePendingSetup: () -> Boolean = { false },
) : BaseViewModel<MainState.State, MainState.Event, MainState.Effect>() {

    override fun createInitialState() = MainState.State()

    override fun onEvent(event: MainState.Event) {
        when (event) {
            is MainState.Event.RootSelected -> nav.switchRoot(
                root = event.root,
                reselectPopToRoot = event.popToRootOnReselect,
            )

            is MainState.Event.SeasonalPromptAnswered -> {
                setState { copy(seasonalPrompt = null) }
                viewModelScope.launch {
                    if (event.disable) settingsStore.setSeasonalDecorationsEnabled(false)
                    val key = seasonalAnnouncementKey(appClock.nowMillis())
                    if (key.isNotEmpty()) settingsStore.setSeasonalAnnouncedKey(key)
                }
            }

            MainState.Event.OnboardingMainTourFinished -> viewModelScope.launch {
                settingsStore.markOnboardingTourSeen(MAIN_ONBOARDING_TOUR_ID)
            }

            is MainState.Event.OnboardingTourFinished -> viewModelScope.launch {
                settingsStore.markOnboardingTourSeen(event.id)
            }
        }
    }

    private fun observeOnboarding() {
        settingsStore.onboardingToursSeen
            .onEach { tours ->
                setState {
                    copy(
                        onboardingToursSeen = tours,
                        showMainOnboardingTour = MAIN_ONBOARDING_TOUR_ID !in tours,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    init {
        analytics.eventScreenOpened()
        observeSettings()
        observeOnboarding()
        observeConnectivity()
        observeYaniMirror()
        observeListStatuses()
        observeFeatureToggleUpdates()
        observeAccountMutationErrors()
        refreshAccountIfNeeded()
        openPlayerSetupIfPending()
        checkForUpdates()
    }

    /** Первичная настройка плеера показывается один раз — сразу после первого выбора интерфейса. */
    private fun openPlayerSetupIfPending() {
        if (consumePendingSetup()) {
            nav.navigate(PlayerSetupDestination)
        }
    }

    private fun observeConnectivity() {
        connectivityMonitor.isOnline
            .onEach { isOnline -> setState { copy(isOnline = isOnline) } }
            .launchIn(viewModelScope)
    }

    private fun observeYaniMirror() {
        yaniMirrorFallback.state
            .onEach { mirror -> setState { copy(isYaniMirrorActive = mirror.active) } }
            .launchIn(viewModelScope)
    }

    private fun observeListStatuses() {
        observeLibraryListStatuses.invoke()
            .onEach { statuses -> setState { copy(libraryListStatuses = statuses) } }
            .launchIn(viewModelScope)
        observeLibraryUserRatings.invoke()
            .onEach { ratings -> setState { copy(libraryUserRatings = ratings) } }
            .launchIn(viewModelScope)
    }

    private fun observeAccountMutationErrors() {
        accountMutationErrorRepository.events
            .onEach {
                setEffect(MainState.Effect.ShowToast(stringProvider.getString(Res.string.main_mutation_error_toast)))
            }
            .launchIn(viewModelScope)
    }

    private fun observeSettings() {
        val yaniApplicationTokenState =
            settingsStore.yaniApplicationTokenState.distinctUntilChanged()
        settingsStore.appLogRecordingEnabled
            .onEach { enabled -> setState { copy(appLogRecordingEnabled = enabled) } }
            .launchIn(viewModelScope)
        settingsStore.mainSettingsSnapshot
            .onEach { snapshot ->
                val nowMillis = appClock.nowMillis()
                val seasonalPrompt = seasonalThemeAt(nowMillis).takeIf { theme ->
                    theme != SeasonalTheme.NONE &&
                        snapshot.seasonalDecorationsEnabled && snapshot.seasonalThemeOverride == null &&
                        snapshot.seasonalAnnouncedKey != seasonalAnnouncementKey(nowMillis)
                }
                setState {
                    copy(
                        seasonalPrompt = seasonalPrompt,
                        appTheme = snapshot.appTheme,
                        backgroundStyle = snapshot.backgroundStyle,
                        navTransitionStyle = snapshot.navTransitionStyle,
                        mobileNavigationBarStyle = snapshot.mobileNavigationBarStyle,
                        seasonalThemeOverride = snapshot.seasonalThemeOverride,
                        seasonalDecorationsEnabled = snapshot.seasonalDecorationsEnabled,
                        posterCardSize = snapshot.posterCardSize,
                        yaniNickname = snapshot.yaniNickname,
                        yaniAvatarUrl = snapshot.yaniAvatarUrl,
                        unreadNotificationsCount = snapshot.yaniUnreadNotificationsCount,
                    )
                }
            }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            combine(
                observeAccountSession(),
                yaniApplicationTokenState,
            ) { session, tokenState ->
                session to tokenState
            }.collect { (session, tokenState) ->
                val signedIn = session.isAuthorized
                analytics.eventAppSession(
                    isAuthorized = signedIn,
                    yaniApplicationTokenState = tokenState,
                )
                if (signedIn && session.userId > 0) {
                    launch { mainSideEffectsHandler.syncLibrary(session.userId) }
                    launch { mainSideEffectsHandler.refreshUnreadNotifications() }
                }
                setState {
                    copy(
                        isYaniSignedIn = signedIn,
                        isYaniAuthResolved = true,
                        unreadNotificationsCount = if (signedIn) unreadNotificationsCount else 0,
                    )
                }
            }
        }
    }

    private fun observeFeatureToggleUpdates() {
        val initialActivationId = featureToggleUpdateObserver.currentActivationId
        featureToggleUpdateObserver.updates
            .filter { activationId -> activationId > initialActivationId }
            .onEach { checkForUpdates(startup = false) }
            .launchIn(viewModelScope)
    }

    private var updateCheckJob: Job? = null

    private fun checkForUpdates(startup: Boolean = true) {
        if (updateCheckJob?.isActive == true) return
        updateCheckJob = viewModelScope.launch {
            when (val result = mainSideEffectsHandler.checkForUpdates()) {
                is MainUpdateCheckResult.Available -> {
                    // Повторная активация флагов не должна открывать готовое обновление поверх плеера.
                    if (!startup && !result.required) return@launch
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
                }

                MainUpdateCheckResult.NotAvailable -> Unit
            }
        }
    }

    private fun refreshAccountIfNeeded() {
        viewModelScope.launch {
            mainSideEffectsHandler.restoreAccountIfMissing()
            mainSideEffectsHandler.refreshAccountIfStale()
        }
    }
}
