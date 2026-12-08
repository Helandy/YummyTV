package su.afk.yummy.tv.domain.account.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.domain.account.model.PasskeyCreationOptions
import su.afk.yummy.tv.domain.account.model.PasskeyLoginRequest
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

class PasskeyUseCasesTest {

    private val repository: PasskeyRepository = mockk(relaxed = true)

    @Test
    fun `GetPasskeyCreationOptionsUseCase delegates to repository`() = runTest {
        val expected = PasskeyCreationOptions(requestJson = """{"challenge":"abc"}""")
        coEvery { repository.getCreationOptions() } returns expected

        val actual = GetPasskeyCreationOptionsUseCase(repository)()

        assertEquals(expected, actual)
    }

    @Test
    fun `RegisterPasskeyUseCase forwards registration json to repository`() = runTest {
        RegisterPasskeyUseCase(repository)("""{"id":"cred-1"}""")

        coVerify(exactly = 1) { repository.registerPasskey("""{"id":"cred-1"}""") }
    }

    @Test
    fun `GetPasskeyLoginRequestUseCase delegates to repository`() = runTest {
        val expected = PasskeyLoginRequest(challengeId = 42L, requestJson = """{"challenge":"xyz"}""")
        coEvery { repository.getLoginRequest() } returns expected

        val actual = GetPasskeyLoginRequestUseCase(repository)()

        assertEquals(expected, actual)
    }

    @Test
    fun `LoginWithPasskeyUseCase passes challengeId and response json`() = runTest {
        val account = YaniAccount(id = 7, nickname = "sandy")
        coEvery { repository.loginWithPasskey(99L, """{"id":"cred-2"}""") } returns account

        val actual = LoginWithPasskeyUseCase(repository)(99L, """{"id":"cred-2"}""")

        assertEquals(account, actual)
    }
}
