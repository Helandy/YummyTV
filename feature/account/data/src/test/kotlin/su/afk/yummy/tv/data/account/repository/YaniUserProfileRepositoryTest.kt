package su.afk.yummy.tv.data.account.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.AccountUserProfileSummaryCache
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.dto.social.YaniUserProfileDto
import su.afk.yummy.tv.data.account.dto.social.YaniUserProfileResponseDto
import su.afk.yummy.tv.data.account.network.YaniAccountApi

class YaniUserProfileRepositoryTest : BaseUnitTest() {
    private val api: YaniAccountApi = mockk()
    private val storage: AccountStorage = mockk()
    private val settingsStore: YaniAccountSettingsStore = mockk()

    private var savedSummary: AccountUserProfileSummaryCache? = null

    @Before
    fun setUp() {
        every { settingsStore.yaniContentLanguage } returns flowOf(YaniContentLanguage.entries.first())
        coEvery { storage.getUserProfileSummary(USER_ID, any()) } answers { savedSummary }
        coEvery { storage.saveUserProfileSummary(any()) } answers { savedSummary = firstArg() }
    }

    private fun createRepository() = YaniUserProfileRepository(api, storage, settingsStore)

    @Test
    fun `concurrent summary requests for the same user share a single network call`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        coEvery { api.getUserProfile(USER_ID) } coAnswers {
            gate.await()
            YaniUserProfileResponseDto(response = YaniUserProfileDto(id = USER_ID, nickname = "Sandy"))
        }
        val repository = createRepository()

        val first = async { repository.getUserProfileSummary(USER_ID) }
        val second = async { repository.getUserProfileSummary(USER_ID) }
        gate.complete(Unit)

        val (firstResult, secondResult) = awaitAll(first, second)

        assertEquals("Sandy", firstResult.nickname)
        assertEquals("Sandy", secondResult.nickname)
        coVerify(exactly = 1) { api.getUserProfile(USER_ID) }
    }

    private companion object {
        const val USER_ID = 42
    }
}
