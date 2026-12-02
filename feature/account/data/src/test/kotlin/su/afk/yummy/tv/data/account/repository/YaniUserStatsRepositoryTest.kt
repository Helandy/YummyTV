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
import su.afk.yummy.tv.core.storage.account.AccountUserStatsCache
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.network.YaniAccountApi

class YaniUserStatsRepositoryTest : BaseUnitTest() {
    private val api: YaniAccountApi = mockk()
    private val storage: AccountStorage = mockk()
    private val settingsStore: YaniAccountSettingsStore = mockk()

    private var savedStats: AccountUserStatsCache? = null

    @Before
    fun setUp() {
        every { settingsStore.yaniContentLanguage } returns flowOf(YaniContentLanguage.entries.first())
        coEvery { storage.getUserStats(USER_ID, any()) } answers { savedStats }
        coEvery { storage.saveUserStats(any()) } answers { savedStats = firstArg() }
    }

    private fun createRepository() = YaniUserStatsRepository(api, storage, settingsStore)

    @Test
    fun `concurrent stats requests for the same user share a single network batch`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        coEvery { api.getUserStatsGenres(USER_ID) } coAnswers {
            gate.await()
            emptyList()
        }
        coEvery { api.getUserStatsRatings(USER_ID) } returns emptyList()
        coEvery { api.getUserStatsLists(USER_ID) } returns emptyList()
        coEvery { api.getUserStatsTypes(USER_ID) } returns emptyList()
        val repository = createRepository()

        val first = async { repository.getUserStats(USER_ID) }
        val second = async { repository.getUserStats(USER_ID) }
        gate.complete(Unit)

        val (firstResult, secondResult) = awaitAll(first, second)

        assertEquals(firstResult, secondResult)
        coVerify(exactly = 1) { api.getUserStatsGenres(USER_ID) }
        coVerify(exactly = 1) { api.getUserStatsRatings(USER_ID) }
        coVerify(exactly = 1) { api.getUserStatsLists(USER_ID) }
        coVerify(exactly = 1) { api.getUserStatsTypes(USER_ID) }
    }

    private companion object {
        const val USER_ID = 42
    }
}
