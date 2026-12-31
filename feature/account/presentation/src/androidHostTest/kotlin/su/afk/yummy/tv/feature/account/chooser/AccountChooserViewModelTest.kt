package su.afk.yummy.tv.feature.account.chooser

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetSavedAccountsUseCase
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveSavedAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.SelectSavedAccountUseCase
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import java.io.IOException

class AccountChooserViewModelTest : BaseUnitTest() {

    private val first = YaniAccount(1, "First")
    private val second = YaniAccount(2, "Second")
    private val repository = mockk<AccountRepository>()
    private val session = MutableStateFlow(AccountSession(isAuthorized = true, userId = first.id))

    private fun create(
        accounts: List<YaniAccount>,
        tv: Boolean = true,
        showOnStart: Boolean = true,
    ): AccountChooserViewModel {
        every { repository.observeSession() } returns session
        coEvery { repository.getSession() } coAnswers { session.value }
        coEvery { repository.getSavedAccounts() } returns accounts
        return AccountChooserViewModel(
            getSavedAccounts = GetSavedAccountsUseCase(repository),
            getSession = GetAccountSessionUseCase(repository),
            observeSession = ObserveAccountSessionUseCase(repository),
            selectAccount = SelectSavedAccountUseCase(repository),
            removeAccount = RemoveSavedAccountUseCase(repository),
            lifecycleSettings = mockk<AppLifecycleSettingsStore> {
                every { tvViewerPickerOnStart } returns flowOf(showOnStart)
            },
            errorHandler = mockk(relaxed = true),
            retryStorage = mockk(relaxed = true),
        ).apply { setEvent(Event.Start(tv)) }
    }

    @Test
    fun `mobile and TV with disabled picker open the active account`() = runTest {
        val mobile = create(listOf(first, second), tv = false)
        val television = create(listOf(first, second), showOnStart = false)
        testScheduler.runCurrent()

        assertEquals(Phase.OPEN, mobile.state.value.phase)
        assertEquals(Phase.OPEN, television.state.value.phase)
        mobile.setEvent(Event.OpenChooser)
        television.setEvent(Event.OpenChooser)
        testScheduler.runCurrent()
        assertEquals(Phase.CHOOSE, mobile.state.value.phase)
        assertEquals(Phase.CHOOSE, television.state.value.phase)
        assertTrue(television.state.value.showTvStartupPickerHint)
        assertTrue(!mobile.state.value.showTvStartupPickerHint)
    }

    @Test
    fun `one account opens directly`() = runTest {
        val chooser = create(listOf(first))
        testScheduler.runCurrent()

        assertEquals(Phase.OPEN, chooser.state.value.phase)
        assertEquals(first.id, chooser.state.value.activeUserId)
    }

    @Test
    fun `cold start asks for viewer and successful switch opens the graph`() = runTest {
        val chooser = create(listOf(first, second))
        coEvery { repository.isSavedAccountRejected(second.id) } returns false
        coEvery { repository.selectSavedAccount(second.id) } coAnswers {
            session.value = AccountSession(isAuthorized = true, userId = second.id)
        }
        testScheduler.runCurrent()

        assertEquals(Phase.CHOOSE, chooser.state.value.phase)
        chooser.setEvent(Event.Select(second.id))
        testScheduler.runCurrent()

        assertEquals(Phase.OPEN, chooser.state.value.phase)
        assertEquals(second.id, chooser.state.value.activeUserId)
    }

    @Test
    fun `rejected token opens sign-in for that viewer`() = runTest {
        val chooser = create(listOf(first, second))
        coEvery { repository.isSavedAccountRejected(second.id) } returns true
        testScheduler.runCurrent()

        chooser.setEvent(Event.Select(second.id))
        testScheduler.runCurrent()

        assertEquals(Phase.SIGN_IN, chooser.state.value.phase)
        assertEquals(second.id, chooser.state.value.rejectedUserId)
        coVerify(exactly = 0) { repository.selectSavedAccount(any()) }
    }

    @Test
    fun `failed local switch keeps the previous account`() = runTest {
        val chooser = create(listOf(first, second))
        coEvery { repository.isSavedAccountRejected(second.id) } returns false
        coEvery { repository.selectSavedAccount(second.id) } throws IOException("disk")
        testScheduler.runCurrent()

        chooser.setEvent(Event.Select(second.id))
        testScheduler.runCurrent()

        assertEquals(Phase.CHOOSE, chooser.state.value.phase)
        assertEquals(first.id, chooser.state.value.activeUserId)
        assertTrue(chooser.state.value.failed)
    }

    @Test
    fun `selecting active account skips rejection check and opens graph`() = runTest {
        val chooser = create(listOf(first, second))
        testScheduler.runCurrent()

        chooser.setEvent(Event.Select(first.id))
        testScheduler.runCurrent()

        assertEquals(Phase.OPEN, chooser.state.value.phase)
        coVerify(exactly = 0) { repository.isSavedAccountRejected(any()) }
        coVerify(exactly = 0) { repository.selectSavedAccount(any()) }
    }

    @Test
    fun `removing saved account reloads remaining accounts`() = runTest {
        var stored = listOf(first, second)
        every { repository.observeSession() } returns session
        coEvery { repository.getSession() } coAnswers { session.value }
        coEvery { repository.getSavedAccounts() } coAnswers { stored }
        coEvery { repository.removeSavedAccount(second.id) } coAnswers { stored = listOf(first) }
        val chooser = AccountChooserViewModel(
            getSavedAccounts = GetSavedAccountsUseCase(repository),
            getSession = GetAccountSessionUseCase(repository),
            observeSession = ObserveAccountSessionUseCase(repository),
            selectAccount = SelectSavedAccountUseCase(repository),
            removeAccount = RemoveSavedAccountUseCase(repository),
            lifecycleSettings = mockk<AppLifecycleSettingsStore> {
                every { tvViewerPickerOnStart } returns flowOf(true)
            },
            errorHandler = mockk(relaxed = true),
            retryStorage = mockk(relaxed = true),
        ).apply { setEvent(Event.Start(true)) }
        testScheduler.runCurrent()

        chooser.setEvent(Event.RemoveAccount(second.id))
        testScheduler.runCurrent()

        assertEquals(listOf(first), chooser.state.value.accounts)
        assertEquals(Phase.CHOOSE, chooser.state.value.phase)
    }

    @Test
    fun `dismissing chooser without active account opens guest mode`() = runTest {
        session.value = AccountSession(isAuthorized = false, userId = 0)
        val chooser = create(listOf(first), tv = false)
        testScheduler.runCurrent()

        assertEquals(Phase.CHOOSE, chooser.state.value.phase)
        chooser.setEvent(Event.DismissChooser)
        testScheduler.runCurrent()

        assertEquals(Phase.OPEN, chooser.state.value.phase)
        assertEquals(0, chooser.state.value.activeUserId)
    }
}
