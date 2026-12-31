package su.afk.yummy.tv.feature.main

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.seasonalAnnouncementKey
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.YaniApplicationTokenState
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.usecase.EnsureYaniDevAppTokenUseCase
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryListStatusesUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryUserRatingsUseCase
import su.afk.yummy.tv.feature.library.GuestLibraryTransferPromptTrigger
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler
import su.afk.yummy.tv.feature.main.handler.MainUpdateCheckResult
import su.afk.yummy.tv.feature.main.model.AppTokenSessionSnapshot
import su.afk.yummy.tv.feature.main.model.GuestLibraryTransferPromptUi
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_done_toast
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_empty_toast
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_error
import su.afk.yummy.tv.feature.main.resources.main_guest_transfer_partial_error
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
    private val ensureYaniDevAppToken: EnsureYaniDevAppTokenUseCase? = null,
    private val consumePendingSetup: () -> Boolean = { false },
    private val guestLibraryTransferTrigger: GuestLibraryTransferPromptTrigger? = null,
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

            MainState.Event.YaniAppLimitDialogDismissed -> {
                setState { copy(showYaniAppLimitDialog = false) }
                viewModelScope.launch {
                    settingsStore.setYaniAppTokenPromptDismissed(true)
                }
            }

            MainState.Event.GuestAuthPromptSignInSelected -> {
                setState { copy(showGuestAuthPrompt = false) }
                viewModelScope.launch {
                    settingsStore.setGuestAuthPromptDismissed(true)
                }
                nav.switchRoot(root = RootTab.ACCOUNT, reselectPopToRoot = true)
            }

            MainState.Event.GuestAuthPromptDismissed -> {
                setState { copy(showGuestAuthPrompt = false) }
                viewModelScope.launch {
                    settingsStore.setGuestAuthPromptDismissed(true)
                }
            }

            MainState.Event.GuestLibraryTransferConfirmed -> confirmGuestLibraryTransfer()

            MainState.Event.GuestLibraryTransferDismissed -> dismissGuestLibraryTransfer()
        }
    }

    private var appTokenProvisionJob: Job? = null
    private var attemptedAppTokenUserId: Int = 0
    private var currentAuthorizedUserId: Int = 0
    private var checkedGuestTransferUserId: Int = 0
    private var guestTransferCheckJob: Job? = null
    private var guestTransferJob: Job? = null

    /** Слушает ручной запуск переноса гостевых данных (например, из «Настройки → Хранилище»). */
    private fun observeManualGuestTransferRequests() {
        val trigger = guestLibraryTransferTrigger ?: return
        trigger.requests
            .onEach { openManualGuestTransferPrompt() }
            .launchIn(viewModelScope)
    }

    /**
     * Открывает диалог переноса по ручному запросу поверх текущего экрана, игнорируя флаг `handled`.
     * Если в гостевой базе (`ownerId = 0`) данных нет, показывает информационный тост.
     */
    private fun openManualGuestTransferPrompt() {
        val userId = currentAuthorizedUserId
        if (userId <= 0) return
        if (currentState.guestLibraryTransferPrompt?.isTransferring == true) return
        viewModelScope.launch {
            val summary = mainSideEffectsHandler.loadGuestTransferPromptManual()
            if (summary == null) {
                setEffect(
                    MainState.Effect.ShowToast(
                        stringProvider.getString(Res.string.main_guest_transfer_empty_toast),
                    ),
                )
                return@launch
            }
            if (currentAuthorizedUserId != userId) return@launch
            setState {
                copy(
                    guestLibraryTransferPrompt = GuestLibraryTransferPromptUi(
                        userId = userId,
                        libraryCount = summary.libraryCount,
                        continueWatchingCount = summary.continueWatchingCount,
                        watchLaterCount = summary.watchLaterCount,
                        isManualRequest = true,
                    ),
                )
            }
        }
    }

    /**
     * Один раз для вошедшего [userId] проверяет наличие гостевых данных (`ownerId = 0`):
     * показывает диалог переноса или автоматически продолжает его, если прошлый запуск был прерван.
     */
    private fun checkGuestLibraryTransferIfNeeded(userId: Int) {
        if (checkedGuestTransferUserId == userId || guestTransferCheckJob?.isActive == true) return
        checkedGuestTransferUserId = userId
        guestTransferCheckJob = viewModelScope.launch {
            val summary = mainSideEffectsHandler.loadGuestTransferPrompt(userId) ?: return@launch
            if (checkedGuestTransferUserId != userId) return@launch
            val shouldResume = mainSideEffectsHandler.shouldResumeGuestTransfer(userId)
            setState {
                copy(
                    guestLibraryTransferPrompt = GuestLibraryTransferPromptUi(
                        userId = userId,
                        libraryCount = summary.libraryCount,
                        continueWatchingCount = summary.continueWatchingCount,
                        watchLaterCount = summary.watchLaterCount,
                    ),
                )
            }
            if (shouldResume) {
                confirmGuestLibraryTransfer()
            }
        }
    }

    /**
     * Запускает дополняющий перенос гостевой библиотеки, прогресса и «Отложенного просмотра»
     * в активный аккаунт с обновлением прогресса в диалоге и сохранением флага на случай убийства процесса.
     */
    private fun confirmGuestLibraryTransfer() {
        val prompt = currentState.guestLibraryTransferPrompt ?: return
        if (prompt.isTransferring || guestTransferJob?.isActive == true) return
        setState {
            copy(
                guestLibraryTransferPrompt = prompt.copy(
                    isTransferring = true,
                    processedCount = 0,
                    totalCount = prompt.libraryCount,
                    errorMessage = null,
                ),
            )
        }
        guestTransferJob = viewModelScope.launch {
            mainSideEffectsHandler.setGuestTransferInProgress(prompt.userId, true)
            mainSideEffectsHandler.transferGuestData(prompt.userId) { processed, total ->
                setState {
                    copy(
                        guestLibraryTransferPrompt = guestLibraryTransferPrompt?.copy(
                            processedCount = processed,
                            totalCount = total,
                        ),
                    )
                }
            }
                .onSuccess { result ->
                    if (!result.hasFailures) {
                        mainSideEffectsHandler.markGuestTransferHandled(prompt.userId)
                        setState { copy(guestLibraryTransferPrompt = null) }
                        setEffect(
                            MainState.Effect.ShowToast(
                                stringProvider.getString(Res.string.main_guest_transfer_done_toast),
                            ),
                        )
                    } else {
                        mainSideEffectsHandler.setGuestTransferInProgress(prompt.userId, false)
                        setState {
                            copy(
                                guestLibraryTransferPrompt = guestLibraryTransferPrompt?.copy(
                                    isTransferring = false,
                                    errorMessage = stringProvider.getString(
                                        Res.string.main_guest_transfer_partial_error,
                                        result.failedLibraryCount,
                                    ),
                                ),
                            )
                        }
                    }
                }
                .onFailure {
                    mainSideEffectsHandler.setGuestTransferInProgress(prompt.userId, false)
                    setState {
                        copy(
                            guestLibraryTransferPrompt = guestLibraryTransferPrompt?.copy(
                                isTransferring = false,
                                errorMessage = stringProvider.getString(Res.string.main_guest_transfer_error),
                            ),
                        )
                    }
                }
        }
    }

    /** Закрывает диалог переноса и помечает предложение обработанным для аккаунта без изменения гостевой базы. */
    private fun dismissGuestLibraryTransfer() {
        val prompt = currentState.guestLibraryTransferPrompt ?: return
        if (prompt.isTransferring) return
        setState { copy(guestLibraryTransferPrompt = null) }
        viewModelScope.launch {
            mainSideEffectsHandler.markGuestTransferHandled(prompt.userId)
        }
    }

    /**
     * Тихо создаёт или переиспользует персональное developer-приложение пользователя сразу после входа.
     * При ошибке лимита и отсутствии существующих приложений показывает диалог со ссылкой на yummyid.me.
     */
    private fun ensurePersonalAppTokenSilently(userId: Int) {
        val useCase = ensureYaniDevAppToken ?: return
        if (attemptedAppTokenUserId == userId || appTokenProvisionJob?.isActive == true) return
        attemptedAppTokenUserId = userId
        appTokenProvisionJob = viewModelScope.launch {
            runSuspendCatching { useCase() }.onFailure { error ->
                if (error is YaniDevAppException && error.isAppLimitError) {
                    setState { copy(showYaniAppLimitDialog = true) }
                }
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
        observeManualGuestTransferRequests()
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
                settingsStore.yaniAppTokenPromptDismissed.distinctUntilChanged(),
                settingsStore.guestAuthPromptFirstSeenMs.distinctUntilChanged(),
                settingsStore.guestAuthPromptDismissed.distinctUntilChanged(),
            ) { session, tokenState, promptDismissed, guestFirstSeenMs, guestDismissed ->
                AppTokenSessionSnapshot(
                    session = session,
                    tokenState = tokenState,
                    promptDismissed = promptDismissed,
                    guestFirstSeenMs = guestFirstSeenMs,
                    guestDismissed = guestDismissed,
                )
            }.collect { snap ->
                val session = snap.session
                val tokenState = snap.tokenState
                val promptDismissed = snap.promptDismissed
                val signedIn = session.isAuthorized
                analytics.eventAppSession(
                    isAuthorized = signedIn,
                    yaniApplicationTokenState = tokenState,
                )
                if (signedIn && session.userId > 0) {
                    currentAuthorizedUserId = session.userId
                    launch { mainSideEffectsHandler.syncLibrary(session.userId) }
                    launch { mainSideEffectsHandler.refreshUnreadNotifications() }
                    checkGuestLibraryTransferIfNeeded(session.userId)
                }
                val shouldProvisionAppToken = signedIn &&
                    session.userId > 0 &&
                    tokenState == YaniApplicationTokenState.DEFAULT &&
                    !promptDismissed &&
                    ensureYaniDevAppToken != null
                if (!signedIn) {
                    currentAuthorizedUserId = 0
                    attemptedAppTokenUserId = 0
                    checkedGuestTransferUserId = 0
                    guestTransferCheckJob?.cancel()
                    guestTransferJob?.cancel()
                }
                if (shouldProvisionAppToken) {
                    ensurePersonalAppTokenSilently(session.userId)
                }
                val showGuestAuth = if (!signedIn && tokenState == YaniApplicationTokenState.DEFAULT &&
                    !snap.guestDismissed
                ) {
                    val nowMillis = appClock.nowMillis()
                    if (snap.guestFirstSeenMs <= 0L) {
                        if (nowMillis > 0L) {
                            launch { settingsStore.recordGuestAuthPromptFirstSeenIfEmpty(nowMillis) }
                        }
                        false
                    } else {
                        nowMillis - snap.guestFirstSeenMs >= GUEST_AUTH_PROMPT_DELAY_MS
                    }
                } else {
                    false
                }
                setState {
                    copy(
                        isYaniSignedIn = signedIn,
                        isYaniAuthResolved = true,
                        unreadNotificationsCount = if (signedIn) unreadNotificationsCount else 0,
                        showYaniAppLimitDialog = if (!signedIn || tokenState == YaniApplicationTokenState.CUSTOM ||
                            promptDismissed
                        ) {
                            false
                        } else {
                            showYaniAppLimitDialog
                        },
                        showGuestAuthPrompt = showGuestAuth,
                        guestLibraryTransferPrompt = if (signedIn && session.userId > 0) {
                            guestLibraryTransferPrompt?.takeIf { it.userId == session.userId }
                        } else {
                            null
                        },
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

    private companion object {
        const val GUEST_AUTH_PROMPT_DELAY_MS = 2L * 24 * 60 * 60 * 1_000L
    }
}
