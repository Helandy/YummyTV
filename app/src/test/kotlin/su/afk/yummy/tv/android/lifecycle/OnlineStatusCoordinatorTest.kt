package su.afk.yummy.tv.android.lifecycle

import androidx.lifecycle.LifecycleOwner
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.utils.system.DeviceHashProvider
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.UpdateOnlineStatusUseCase
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class OnlineStatusCoordinatorTest {

    private val lifecycleOwner = mockk<LifecycleOwner>(relaxed = true)
    private val deviceHashProvider = mockk<DeviceHashProvider> {
        every { get() } returns DEVICE_HASH
    }
    private val analyticsTracker = mockk<AnalyticsTracker>(relaxed = true)
    private val updateOnlineStatus = mockk<UpdateOnlineStatusUseCase>(relaxed = true)

    private fun createSettingsStore(
        initialTimestamps: MutableMap<Int, Long> = mutableMapOf(),
    ): YaniAccountSettingsStore = mockk(relaxed = true) {
        coEvery { getYaniOnlinePingAtMs(any()) } answers { initialTimestamps[firstArg()] ?: 0L }
        coEvery { setYaniOnlinePingAtMs(any(), any()) } answers {
            initialTimestamps[firstArg()] = secondArg()
        }
    }

    private fun TestScope.createCoordinator(
        sessionFlow: MutableStateFlow<AccountSession>,
        accountSettingsStore: YaniAccountSettingsStore = createSettingsStore(),
    ): OnlineStatusCoordinator {
        val observeSession = mockk<ObserveAccountSessionUseCase> {
            every { this@mockk.invoke() } returns sessionFlow
        }
        val clock = object : AppClock {
            override fun nowMillis(): Long = BASE_TIME_MS + testScheduler.currentTime
        }
        return OnlineStatusCoordinator(
            deviceHashProvider = deviceHashProvider,
            observeAccountSession = observeSession,
            updateOnlineStatus = updateOnlineStatus,
            accountSettingsStore = accountSettingsStore,
            analyticsTracker = analyticsTracker,
            appClock = clock,
            scope = backgroundScope,
        ).also { it.startObserving() }
    }

    @Test
    fun authorizedForeground_sendsImmediatelyAndThenEvery30Minutes() = runTest {
        val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))
        val coordinator = createCoordinator(session)

        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(OnlineStatusCoordinator.HEARTBEAT_INTERVAL_MS - 1L)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(1L)
        runCurrent()
        coVerify(exactly = 2) { updateOnlineStatus(DEVICE_HASH) }
    }

    @Test
    fun backgroundAndQuickReturn_waitsRemainingCooldownInsteadOfResendingImmediately() = runTest {
        val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))
        val coordinator = createCoordinator(session)

        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(5 * MINUTE_MS)
        coordinator.onStop(lifecycleOwner)
        runCurrent()

        advanceTimeBy(5 * MINUTE_MS)
        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        // Осталось 20 минут из 30
        advanceTimeBy(20 * MINUTE_MS - 1L)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(1L)
        runCurrent()
        coVerify(exactly = 2) { updateOnlineStatus(DEVICE_HASH) }
    }

    @Test
    fun returnFromBackgroundAfterCooldown_sendsImmediately() = runTest {
        val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))
        val coordinator = createCoordinator(session)

        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        coordinator.onStop(lifecycleOwner)
        runCurrent()

        advanceTimeBy(OnlineStatusCoordinator.HEARTBEAT_INTERVAL_MS)
        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 2) { updateOnlineStatus(DEVICE_HASH) }
    }

    @Test
    fun accountSwitch_sendsImmediatelyForNewUserAndRespectsCooldownOnReturnToPreviousUser() = runTest {
        val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))
        val coordinator = createCoordinator(session)

        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(2 * MINUTE_MS)
        session.value = AccountSession(isAuthorized = true, userId = 2)
        runCurrent()
        coVerify(exactly = 2) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(2 * MINUTE_MS)
        session.value = AccountSession(isAuthorized = true, userId = 1)
        runCurrent()
        // У пользователя 1 прошло только 4 минуты — дубль не уходит
        coVerify(exactly = 2) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(26 * MINUTE_MS)
        runCurrent()
        coVerify(exactly = 3) { updateOnlineStatus(DEVICE_HASH) }
    }

    @Test
    fun failedRequest_stillAppliesCooldownAcrossBackgroundResume() = runTest {
        coEvery { updateOnlineStatus(DEVICE_HASH) } throws IOException("offline")
        val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))
        val coordinator = createCoordinator(session)

        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        coordinator.onStop(lifecycleOwner)
        runCurrent()
        advanceTimeBy(MINUTE_MS)
        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(29 * MINUTE_MS)
        runCurrent()
        coVerify(exactly = 2) { updateOnlineStatus(DEVICE_HASH) }
    }

    @Test
    fun unauthorizedOrInvalidUser_doesNotSendRequests() = runTest {
        val session = MutableStateFlow(AccountSession(isAuthorized = false, userId = 0))
        val coordinator = createCoordinator(session)

        coordinator.onStart(lifecycleOwner)
        runCurrent()
        advanceTimeBy(OnlineStatusCoordinator.HEARTBEAT_INTERVAL_MS * 2)
        runCurrent()

        session.value = AccountSession(isAuthorized = true, userId = 0)
        runCurrent()
        advanceTimeBy(OnlineStatusCoordinator.HEARTBEAT_INTERVAL_MS)
        runCurrent()

        coVerify(exactly = 0) { updateOnlineStatus(any()) }
    }

    @Test
    fun coldRestartWithinCooldown_waitsRemainingTimeFromPersistedTimestamp() = runTest {
        val persisted = mutableMapOf<Int, Long>()
        val store = createSettingsStore(persisted)
        val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))

        val firstProcess = createCoordinator(session, store)
        firstProcess.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        // Имитируем закрытие приложения и холодный перезапуск через 10 минут
        firstProcess.onStop(lifecycleOwner)
        runCurrent()
        advanceTimeBy(10 * MINUTE_MS)

        val secondProcess = createCoordinator(session, store)
        secondProcess.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        // Осталось 20 минут из 30
        advanceTimeBy(20 * MINUTE_MS - 1L)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }

        advanceTimeBy(1L)
        runCurrent()
        coVerify(exactly = 2) { updateOnlineStatus(DEVICE_HASH) }
    }

    @Test
    fun coldRestartAfterCooldown_sendsImmediately() = runTest {
        val persisted = mutableMapOf(1 to BASE_TIME_MS - OnlineStatusCoordinator.HEARTBEAT_INTERVAL_MS)
        val store = createSettingsStore(persisted)
        val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = 1))

        val coordinator = createCoordinator(session, store)
        coordinator.onStart(lifecycleOwner)
        runCurrent()
        coVerify(exactly = 1) { updateOnlineStatus(DEVICE_HASH) }
    }

    private companion object {
        const val DEVICE_HASH = "device-hash-123"
        const val BASE_TIME_MS = 1_700_000_000_000L
        const val MINUTE_MS = 60_000L
    }
}
