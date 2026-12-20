package su.afk.yummy.tv.feature.details.subscriptions

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.feature.details.DetailsAnalytics
import su.afk.yummy.tv.feature.details.details.handler.DetailsSubscriptionHandler
import su.afk.yummy.tv.feature.details.details.handler.ScreenSubscriptionBase
import su.afk.yummy.tv.feature.details.details.handler.ScreenSubscriptionBaseResult
import su.afk.yummy.tv.feature.details.details.model.SubscriptionOption
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsState.Event

class SubscriptionsViewModelTest : BaseUnitTest() {

    private val errorHandler: ErrorHandler = mockk(relaxed = true)
    private val retryStorage: RetryStorage = mockk(relaxed = true)
    private val nav: INavigationManager = mockk(relaxed = true)
    private val permissionRequested = MutableStateFlow(false)
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore = mockk(relaxed = true) {
        every { notificationPermissionRequested } returns permissionRequested
    }
    private val subscriptionHandler: DetailsSubscriptionHandler = mockk()
    private val tracker: AnalyticsTracker = mockk(relaxed = true)

    private fun option(key: String, subscribed: Boolean = false) = SubscriptionOption(
        key = key,
        playerId = 1,
        player = "Kodik",
        dubbing = key,
        episodesCount = 12,
        subscriptionVideoId = 100,
        isSubscribed = subscribed,
    )

    private fun content(vararg options: SubscriptionOption) =
        ScreenSubscriptionBaseResult.Content(ScreenSubscriptionBase(details = null, subscriptions = options.toList()))

    private fun createViewModel() = SubscriptionsViewModel(
        animeId = ANIME_ID,
        errorHandler = errorHandler,
        retryStorage = retryStorage,
        back = { nav.back() },
        subscriptionHandler = subscriptionHandler,
        analytics = DetailsAnalytics(tracker),
        permissionRequested = appLifecycleSettingsStore.notificationPermissionRequested,
        markRequested = appLifecycleSettingsStore::markNotificationPermissionRequested,
    )

    @Test
    fun `loads the subscription options`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a"), option("b"))

        val state = createViewModel().currentState

        assertFalse(state.isLoading)
        assertEquals(listOf("a", "b"), state.subscriptions.map { it.key })
    }

    @Test
    fun `signed out user sees no subscriptions`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns ScreenSubscriptionBaseResult.SignedOut

        val state = createViewModel().currentState

        assertFalse(state.isLoading)
        assertTrue(state.subscriptions.isEmpty())
        assertFalse(state.isSignedIn)
        assertNull(state.error)
    }

    @Test
    fun `failed load shows the message and retry recovers`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns
            ScreenSubscriptionBaseResult.Failure("offline", IllegalStateException("offline"))
        val vm = createViewModel()
        assertEquals("offline", (vm.currentState.error as UiText.Failure).cause.message)
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a"))

        vm.setEvent(Event.RetrySelected)

        assertNull(vm.currentState.error)
        assertEquals(1, vm.currentState.subscriptions.size)
    }

    @Test
    fun `toggle shows the new state immediately and takes the reloaded list`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a"))
        coEvery { subscriptionHandler.commitSubscriptionChange(ANIME_ID, any(), true) } returns true
        coEvery { subscriptionHandler.reloadSubscriptions(ANIME_ID) } returns
            Result.success(listOf(option("a", subscribed = true)))
        val vm = createViewModel()

        vm.setEvent(Event.SubscriptionToggled("a"))

        assertTrue(vm.currentState.subscriptions.single().isSubscribed)
        coVerify(exactly = 1) { subscriptionHandler.reloadSubscriptions(ANIME_ID) }
    }

    @Test
    fun `failed toggle is rolled back`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a"))
        coEvery { subscriptionHandler.commitSubscriptionChange(any(), any(), any()) } returns false
        val vm = createViewModel()

        vm.setEvent(Event.SubscriptionToggled("a"))

        assertFalse(vm.currentState.subscriptions.single().isSubscribed)
        coVerify(exactly = 0) { subscriptionHandler.reloadSubscriptions(any()) }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `a pending change blocks later changes until server refresh completes`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a"), option("b"))
        val gate = CompletableDeferred<Boolean>()
        coEvery { subscriptionHandler.commitSubscriptionChange(ANIME_ID, any(), true) } coAnswers { gate.await() }
        coEvery { subscriptionHandler.reloadSubscriptions(ANIME_ID) } returns Result.success(listOf(option("a", true), option("b")))
        val vm = createViewModel()

        vm.setEvent(Event.SubscriptionToggled("a"))
        assertTrue(vm.currentState.isMutationInProgress)
        vm.setEvent(Event.SubscriptionToggled("b"))
        vm.setEvent(Event.RetrySelected)
        coVerify(exactly = 1) { subscriptionHandler.commitSubscriptionChange(ANIME_ID, any(), true) }
        coVerify(exactly = 1) { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) }
        gate.complete(true)
        testScheduler.runCurrent()
        assertFalse(vm.currentState.isMutationInProgress)
        assertTrue(vm.currentState.subscriptions.first().isSubscribed)
    }

    @Test
    fun `failed refresh is reported and retry reloads authoritative state`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a"))
        coEvery { subscriptionHandler.commitSubscriptionChange(ANIME_ID, any(), true) } returns true
        coEvery { subscriptionHandler.reloadSubscriptions(ANIME_ID) } returns Result.failure(IllegalStateException("offline"))
        val vm = createViewModel()
        vm.setEvent(Event.SubscriptionToggled("a"))
        assertTrue(vm.currentState.mutationFailed)
        coVerify(exactly = 1) { subscriptionHandler.commitSubscriptionChange(ANIME_ID, any(), any()) }
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a", true))
        vm.setEvent(Event.RetrySelected)
        assertFalse(vm.currentState.mutationFailed)
        assertTrue(vm.currentState.subscriptions.single().isSubscribed)
    }

    @Test
    fun `unknown key is ignored`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns content(option("a"))
        val vm = createViewModel()

        vm.setEvent(Event.SubscriptionToggled("zzz"))

        coVerify(exactly = 0) { subscriptionHandler.commitSubscriptionChange(any(), any(), any()) }
    }

    @Test
    fun `back leaves the screen`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns ScreenSubscriptionBaseResult.SignedOut

        createViewModel().setEvent(Event.BackSelected)

        verify(exactly = 1) { nav.back() }
    }

    @Test
    fun `permission request flag is mirrored and remembered`() {
        coEvery { subscriptionHandler.loadScreenSubscriptionBase(ANIME_ID) } returns ScreenSubscriptionBaseResult.SignedOut
        val vm = createViewModel()
        assertFalse(vm.currentState.notificationPermissionRequested)

        vm.setEvent(Event.NotificationPermissionRequested)
        permissionRequested.value = true

        assertTrue(vm.currentState.notificationPermissionRequested)
        coVerify(exactly = 1) { appLifecycleSettingsStore.markNotificationPermissionRequested() }
    }

    private companion object {
        const val ANIME_ID = 4
    }
}
