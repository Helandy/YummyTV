package su.afk.yummy.tv.feature.main

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.seasonal.seasonalAnnouncementKey
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.MainSettingsSnapshot
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.YaniApplicationTokenState
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.yani.MirrorState
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.preferences.interfacemode.AppInterfaceModePreferences
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.core.testing.collectEmissions
import su.afk.yummy.tv.domain.account.model.AccountMutationAction
import su.afk.yummy.tv.domain.account.model.AccountMutationErrorEvent
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.model.YaniDevAppDetails
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository
import su.afk.yummy.tv.domain.account.usecase.EnsureYaniDevAppTokenUseCase
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferResult
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferSummary
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryListStatusesUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryUserRatingsUseCase
import su.afk.yummy.tv.feature.library.GuestLibraryTransferPromptTrigger
import su.afk.yummy.tv.feature.main.MainState.Effect
import su.afk.yummy.tv.feature.main.MainState.Event
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler
import su.afk.yummy.tv.feature.main.handler.MainUpdateCheckResult
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_mutation_error_toast
import su.afk.yummy.tv.feature.main.utils.MAIN_ONBOARDING_TOUR_ID
import su.afk.yummy.tv.feature.playersetup.navigator.PlayerSetupDestination
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class MainViewModelTest : BaseUnitTest() {

    private val errorHandler: ErrorHandler = mockk(relaxed = true)
    private val retryStorage: RetryStorage = mockk(relaxed = true)
    private val analytics: MainAnalytics = mockk(relaxed = true)
    private val settingsStore: SettingsStore = mockk()
    private val nav: INavigationManager = mockk(relaxed = true)
    private val featureToggleUpdateObserver: FeatureToggleUpdateObserver = mockk()
    private val accountRepository: AccountRepository = mockk()
    private val mainSideEffectsHandler: MainSideEffectsHandler = mockk()
    private val accountMutationErrorRepository: AccountMutationErrorRepository = mockk()
    private val stringProvider: StringProvider = mockk()
    private val networkConnectivityMonitor: NetworkConnectivityMonitor = mockk()
    private val yaniMirrorFallback: YaniMirrorFallback = mockk()
    private val mirrorState = MutableStateFlow(MirrorState())
    private val libraryRepository: LibraryRepository = mockk()

    private val snapshot = MutableStateFlow(snapshot(nickname = "sandy", unread = 4))
    private val tokenState = MutableStateFlow(YaniApplicationTokenState.DEFAULT)
    private val appTokenPromptDismissed = MutableStateFlow(false)
    private val guestAuthFirstSeenMs = MutableStateFlow(0L)
    private val guestAuthDismissed = MutableStateFlow(false)
    private val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))
    private val isOnline = MutableStateFlow(true)
    private val toursSeen = MutableStateFlow(emptySet<String>())
    private val mutationErrors = MutableSharedFlow<AccountMutationErrorEvent>()
    private val toggleUpdates = MutableSharedFlow<Long>()

    @Before
    fun setUp() {
        every { settingsStore.mainSettingsSnapshot } returns snapshot
        every { settingsStore.yaniApplicationTokenState } returns tokenState
        every { settingsStore.yaniAppTokenPromptDismissed } returns appTokenPromptDismissed
        coEvery { settingsStore.setYaniAppTokenPromptDismissed(any()) } returns Unit
        every { settingsStore.guestAuthPromptFirstSeenMs } returns guestAuthFirstSeenMs
        every { settingsStore.guestAuthPromptDismissed } returns guestAuthDismissed
        coEvery { settingsStore.recordGuestAuthPromptFirstSeenIfEmpty(any()) } returns Unit
        coEvery { settingsStore.setGuestAuthPromptDismissed(any()) } returns Unit
        every { settingsStore.onboardingToursSeen } returns toursSeen
        every { settingsStore.appLogRecordingEnabled } returns MutableStateFlow(false)
        coEvery { settingsStore.markOnboardingTourSeen(any()) } returns Unit
        every { accountRepository.observeSession() } returns session
        every { networkConnectivityMonitor.isOnline } returns isOnline
        every { yaniMirrorFallback.state } returns mirrorState
        every { libraryRepository.observeAll() } returns flowOf(emptyList())
        every { accountMutationErrorRepository.events } returns mutationErrors
        every { featureToggleUpdateObserver.currentActivationId } returns 1L
        every { featureToggleUpdateObserver.updates } returns toggleUpdates
        every { stringProvider.getString(any()) } returns "mutation error"
        every { stringProvider.getString(any(), *anyVararg()) } returns "reused toast"
        coEvery { mainSideEffectsHandler.checkForUpdates() } returns MainUpdateCheckResult.NotAvailable
        coEvery { mainSideEffectsHandler.restoreAccountIfMissing() } returns Unit
        coEvery { mainSideEffectsHandler.refreshAccountIfStale(any()) } returns Unit
        coEvery { mainSideEffectsHandler.syncLibrary(any()) } returns Unit
        coEvery { mainSideEffectsHandler.refreshUnreadNotifications() } returns Unit
        coEvery { mainSideEffectsHandler.loadGuestTransferPrompt(any()) } returns null
        coEvery { mainSideEffectsHandler.loadGuestTransferPromptManual() } returns null
        coEvery { mainSideEffectsHandler.shouldResumeGuestTransfer(any()) } returns false
        coEvery { mainSideEffectsHandler.setGuestTransferInProgress(any(), any()) } returns Unit
        coEvery { mainSideEffectsHandler.markGuestTransferHandled(any()) } returns Unit
    }

    private fun createViewModel(
        ensureYaniDevAppToken: EnsureYaniDevAppTokenUseCase? = null,
        guestLibraryTransferTrigger: GuestLibraryTransferPromptTrigger? = null,
    ): MainViewModel {
        val interfaceModePreferences: AppInterfaceModePreferences = mockk(relaxed = true)
        return MainViewModel(
            errorHandler = errorHandler,
            retryStorage = retryStorage,
            analytics = analytics,
            settingsStore = settingsStore,
            nav = nav,
            featureToggleUpdateObserver = featureToggleUpdateObserver,
            observeAccountSession = ObserveAccountSessionUseCase(accountRepository),
            mainSideEffectsHandler = mainSideEffectsHandler,
            accountMutationErrorRepository = accountMutationErrorRepository,
            stringProvider = stringProvider,
            connectivityMonitor = networkConnectivityMonitor,
            yaniMirrorFallback = yaniMirrorFallback,
            observeLibraryListStatuses = ObserveLibraryListStatusesUseCase(libraryRepository),
            observeLibraryUserRatings = ObserveLibraryUserRatingsUseCase(libraryRepository),
            appClock = object : AppClock {
                // Середина июня 2025: вне праздничных периодов.
                override fun nowMillis() = 1_750_000_000_000L
            },
            ensureYaniDevAppToken = ensureYaniDevAppToken,
            consumePendingSetup = interfaceModePreferences::consumePlayerSetupPending,
            guestLibraryTransferTrigger = guestLibraryTransferTrigger,
        )
    }

    private fun snapshot(
        nickname: String,
        unread: Int,
    ) = MainSettingsSnapshot(
        appTheme = AppTheme.entries.first(),
        backgroundStyle = BackgroundStyle.entries.first(),
        posterCardSize = PosterCardSize.entries.first(),
        yaniNickname = nickname,
        yaniAvatarUrl = "avatar",
        yaniUnreadNotificationsCount = unread,
    )

    private fun update(required: Boolean) = MainUpdateCheckResult.Available(
        version = "2.0",
        apkUrl = "url",
        changelog = "log",
        required = required,
        updatesCount = 2,
        isPrerelease = false,
    )

    @Test
    fun `settings and the signed-in session are mirrored into the state`() {
        val state = createViewModel().currentState

        assertEquals("sandy", state.yaniNickname)
        assertEquals("avatar", state.yaniAvatarUrl)
        assertEquals(4, state.unreadNotificationsCount)
        assertTrue(state.isYaniSignedIn)
        assertTrue(state.isYaniAuthResolved)
        verify(exactly = 1) { analytics.eventScreenOpened() }
        verify(exactly = 1) { analytics.eventAppSession(true, YaniApplicationTokenState.DEFAULT) }
    }

    @Test
    fun `mobile navigation style follows settings changes`() {
        val vm = createViewModel()
        assertEquals(MobileNavigationBarStyle.STANDARD, vm.currentState.mobileNavigationBarStyle)

        snapshot.value = snapshot.value.copy(mobileNavigationBarStyle = MobileNavigationBarStyle.FLOATING)

        assertEquals(MobileNavigationBarStyle.FLOATING, vm.currentState.mobileNavigationBarStyle)
    }

    @Test
    fun `main tour is shown until it is passed`() {
        val viewModel = createViewModel()
        assertTrue(viewModel.currentState.showMainOnboardingTour)

        toursSeen.value = setOf(MAIN_ONBOARDING_TOUR_ID)
        assertFalse(viewModel.currentState.showMainOnboardingTour)
    }

    @Test
    fun `finished onboarding events are persisted`() {
        val viewModel = createViewModel()

        viewModel.setEvent(Event.OnboardingMainTourFinished)

        coVerify(exactly = 1) { settingsStore.markOnboardingTourSeen(MAIN_ONBOARDING_TOUR_ID) }
    }

    @Test
    fun `guest has no unread notifications`() {
        session.value = AccountSession(isAuthorized = false, userId = 0)

        val state = createViewModel().currentState

        assertFalse(state.isYaniSignedIn)
        assertEquals(0, state.unreadNotificationsCount)
    }

    @Test
    fun `connectivity changes are mirrored`() {
        val vm = createViewModel()

        isOnline.value = false

        assertFalse(vm.currentState.isOnline)
    }

    @Test
    fun `startup restores and refreshes the account`() {
        createViewModel()

        coVerify(exactly = 1) { mainSideEffectsHandler.restoreAccountIfMissing() }
        coVerify(exactly = 1) { mainSideEffectsHandler.refreshAccountIfStale(any()) }
    }

    @Test
    fun `optional update opens the update screen on top`() {
        coEvery { mainSideEffectsHandler.checkForUpdates() } returns update(required = false)
        val destination = slot<UpdateDestination>()

        createViewModel()

        verify(exactly = 1) { nav.navigate(capture(destination)) }
        assertEquals("2.0", destination.captured.version)
        verify(exactly = 0) { nav.replace(any()) }
    }

    @Test
    fun `required update replaces the current screen`() {
        coEvery { mainSideEffectsHandler.checkForUpdates() } returns update(required = true)

        createViewModel()

        verify(exactly = 1) { nav.replace(any()) }
        verify(exactly = 0) { nav.navigate(any()) }
    }

    @Test
    fun `late optional update waits for the next launch`() = runTest {
        createViewModel()
        coEvery { mainSideEffectsHandler.checkForUpdates() } returns update(required = false)
        toggleUpdates.emit(2L)
        verify(exactly = 0) { nav.navigate(any()) }
        coEvery { mainSideEffectsHandler.checkForUpdates() } returns update(required = true)
        toggleUpdates.emit(3L)
        verify(exactly = 1) { nav.replace(any()) }
    }

    @Test
    fun `newer feature toggle activation rechecks updates`() = runTest {
        createViewModel()
        coVerify(exactly = 1) { mainSideEffectsHandler.checkForUpdates() }

        toggleUpdates.emit(1L)
        coVerify(exactly = 1) { mainSideEffectsHandler.checkForUpdates() }

        toggleUpdates.emit(2L)
        coVerify(exactly = 2) { mainSideEffectsHandler.checkForUpdates() }
    }

    @Test
    fun `account mutation error becomes a toast`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        mutationErrors.emit(AccountMutationErrorEvent(AccountMutationAction.entries.first(), null))

        assertEquals(listOf<Effect>(Effect.ShowToast("mutation error")), effects)
    }

    @Test
    fun `root selection switches the tab`() {
        createViewModel().setEvent(Event.RootSelected(RootTab.HOME, popToRootOnReselect = true))

        verify(exactly = 1) { nav.switchRoot(RootTab.HOME, true) }
    }

    @Test
    fun `silently creates personal app token for authorized user on default token`() = runTest {
        val repo = mockk<DeveloperAppsRepository>()
        coEvery { repo.getApps(any(), any(), any()) } returns emptyList()
        coEvery { repo.createApp(any(), any()) } returns 11
        coEvery { repo.getAppById(11) } returns YaniDevAppDetails(11, "YummyTV", "", "tok_11")
        coEvery { repo.saveApplicationToken("tok_11") } answers {
            tokenState.value = YaniApplicationTokenState.CUSTOM
            appTokenPromptDismissed.value = true
        }
        coEvery { repo.refreshQuota() } returns Unit
        val vm = createViewModel(EnsureYaniDevAppTokenUseCase(repo))

        assertFalse(vm.currentState.showYaniAppLimitDialog)
        coVerify(exactly = 1) { repo.saveApplicationToken("tok_11") }
    }

    @Test
    fun `does not provision app token when custom token is already configured`() = runTest {
        tokenState.value = YaniApplicationTokenState.CUSTOM
        val repo = mockk<DeveloperAppsRepository>(relaxed = true)
        val vm = createViewModel(EnsureYaniDevAppTokenUseCase(repo))

        assertFalse(vm.currentState.showYaniAppLimitDialog)
        coVerify(exactly = 0) { repo.getApps(any(), any(), any()) }
        coVerify(exactly = 0) { repo.createApp(any(), any()) }
    }

    @Test
    fun `shows limit dialog when create fails with 400 and no existing app can be reused`() = runTest {
        val repo = mockk<DeveloperAppsRepository>()
        coEvery { repo.getApps(any(), any(), any()) } returns emptyList()
        coEvery { repo.createApp(any(), any()) } throws YaniDevAppException("App limit reached", httpStatus = 400)
        val vm = createViewModel(EnsureYaniDevAppTokenUseCase(repo))

        assertTrue(vm.currentState.showYaniAppLimitDialog)

        vm.setEvent(Event.YaniAppLimitDialogDismissed)

        assertFalse(vm.currentState.showYaniAppLimitDialog)
        coVerify(exactly = 1) { settingsStore.setYaniAppTokenPromptDismissed(true) }
    }

    @Test
    fun `does not show limit dialog on 401 or 429 or 500 errors`() = runTest {
        for (status in listOf(401, 429, 500)) {
            val repo = mockk<DeveloperAppsRepository>()
            coEvery { repo.getApps(any(), any(), any()) } returns emptyList()
            coEvery { repo.createApp(any(), any()) } throws YaniDevAppException("Error $status", httpStatus = status)
            val vm = createViewModel(EnsureYaniDevAppTokenUseCase(repo))

            assertFalse(vm.currentState.showYaniAppLimitDialog)
        }
    }

    @Test
    fun `does not show limit dialog on transient network error`() = runTest {
        val repo = mockk<DeveloperAppsRepository>()
        coEvery { repo.getApps(any(), any(), any()) } returns emptyList()
        coEvery { repo.createApp(any(), any()) } throws RuntimeException("No internet")
        val vm = createViewModel(EnsureYaniDevAppTokenUseCase(repo))

        assertFalse(vm.currentState.showYaniAppLimitDialog)
    }

    @Test
    fun `records first seen for guest on default token and shows prompt after two days`() = runTest {
        session.value = AccountSession(isAuthorized = false, userId = 0)
        val vm = createViewModel()

        assertFalse(vm.currentState.showGuestAuthPrompt)
        coVerify(exactly = 1) { settingsStore.recordGuestAuthPromptFirstSeenIfEmpty(1_750_000_000_000L) }

        // 2 дня назад от appClock.nowMillis() (1_750_000_000_000L)
        guestAuthFirstSeenMs.value = 1_750_000_000_000L - 2L * 24 * 60 * 60 * 1_000L

        assertTrue(vm.currentState.showGuestAuthPrompt)

        vm.setEvent(Event.GuestAuthPromptSignInSelected)

        assertFalse(vm.currentState.showGuestAuthPrompt)
        coVerify(exactly = 1) { settingsStore.setGuestAuthPromptDismissed(true) }
        verify(exactly = 1) { nav.switchRoot(RootTab.ACCOUNT, true) }
    }

    @Test
    fun `shows guest transfer prompt on sign in and confirms transfer`() = runTest {
        coEvery { mainSideEffectsHandler.loadGuestTransferPrompt(1) } returns GuestLibraryTransferSummary(
            libraryCount = 5,
            continueWatchingCount = 2,
            watchLaterCount = 1,
        )
        coEvery { mainSideEffectsHandler.transferGuestData(1, any()) } returns Result.success(
            GuestLibraryTransferResult(
                transferredLibraryCount = 5,
                transferredWatchProgressCount = 2,
                transferredWatchLaterCount = 1,
            ),
        )
        val vm = createViewModel()

        val prompt = vm.currentState.guestLibraryTransferPrompt
        assertEquals(1, prompt?.userId)
        assertEquals(5, prompt?.libraryCount)
        assertEquals(2, prompt?.continueWatchingCount)
        assertEquals(1, prompt?.watchLaterCount)

        vm.setEvent(Event.GuestLibraryTransferConfirmed)

        assertEquals(null, vm.currentState.guestLibraryTransferPrompt)
        coVerify(exactly = 1) { mainSideEffectsHandler.setGuestTransferInProgress(1, true) }
        coVerify(exactly = 1) { mainSideEffectsHandler.transferGuestData(1, any()) }
        coVerify(exactly = 1) { mainSideEffectsHandler.markGuestTransferHandled(1) }
    }

    @Test
    fun `automatically resumes interrupted guest transfer after process restart`() = runTest {
        coEvery { mainSideEffectsHandler.loadGuestTransferPrompt(1) } returns GuestLibraryTransferSummary(
            libraryCount = 4,
        )
        coEvery { mainSideEffectsHandler.shouldResumeGuestTransfer(1) } returns true
        coEvery { mainSideEffectsHandler.transferGuestData(1, any()) } returns Result.success(
            GuestLibraryTransferResult(transferredLibraryCount = 4),
        )

        val vm = createViewModel()

        assertEquals(null, vm.currentState.guestLibraryTransferPrompt)
        coVerify(exactly = 1) { mainSideEffectsHandler.transferGuestData(1, any()) }
        coVerify(exactly = 1) { mainSideEffectsHandler.markGuestTransferHandled(1) }
    }

    @Test
    fun `keeps guest transfer dialog open with error on partial failure`() = runTest {
        coEvery { mainSideEffectsHandler.loadGuestTransferPrompt(1) } returns GuestLibraryTransferSummary(
            libraryCount = 3,
        )
        coEvery { mainSideEffectsHandler.transferGuestData(1, any()) } returns Result.success(
            GuestLibraryTransferResult(transferredLibraryCount = 2, failedLibraryCount = 1),
        )
        val vm = createViewModel()

        vm.setEvent(Event.GuestLibraryTransferConfirmed)

        val prompt = vm.currentState.guestLibraryTransferPrompt
        assertFalse(prompt?.isTransferring ?: true)
        assertEquals("reused toast", prompt?.errorMessage)
        coVerify(exactly = 1) { mainSideEffectsHandler.setGuestTransferInProgress(1, false) }
        coVerify(exactly = 0) { mainSideEffectsHandler.markGuestTransferHandled(any()) }
    }

    @Test
    fun `dismissing guest transfer prompt marks account handled without transferring`() = runTest {
        coEvery { mainSideEffectsHandler.loadGuestTransferPrompt(1) } returns GuestLibraryTransferSummary(
            libraryCount = 2,
        )
        val vm = createViewModel()

        vm.setEvent(Event.GuestLibraryTransferDismissed)

        assertEquals(null, vm.currentState.guestLibraryTransferPrompt)
        coVerify(exactly = 0) { mainSideEffectsHandler.transferGuestData(any(), any()) }
        coVerify(exactly = 1) { mainSideEffectsHandler.markGuestTransferHandled(1) }
    }

    @Test
    fun `manual guest transfer trigger opens dialog immediately over current screen`() = runTest {
        val trigger = GuestLibraryTransferPromptTrigger()
        coEvery { mainSideEffectsHandler.loadGuestTransferPromptManual() } returns GuestLibraryTransferSummary(
            libraryCount = 3,
            watchLaterCount = 1,
        )
        val vm = createViewModel(guestLibraryTransferTrigger = trigger)

        assertEquals(null, vm.currentState.guestLibraryTransferPrompt)

        trigger.requestPrompt()

        val prompt = vm.currentState.guestLibraryTransferPrompt
        assertEquals(1, prompt?.userId)
        assertEquals(3, prompt?.libraryCount)
        assertEquals(1, prompt?.watchLaterCount)
        assertTrue(prompt?.isManualRequest == true)
    }
}
