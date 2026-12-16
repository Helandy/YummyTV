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
import su.afk.yummy.tv.core.storage.account.AccountNotificationCountsCache
import su.afk.yummy.tv.core.storage.account.AccountNotificationsPageCache
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.dto.notifications.YaniNotificationDto
import su.afk.yummy.tv.data.account.network.YaniAccountApi

class YaniProfileNotificationsRepositoryTest : BaseUnitTest() {
    private val api: YaniAccountApi = mockk()
    private val storage: AccountStorage = mockk()
    private val settingsStore: YaniAccountSettingsStore = mockk()

    private var savedPage: AccountNotificationsPageCache? = null
    private var savedCounts: AccountNotificationCountsCache? = null

    @Before
    fun setUp() {
        every { settingsStore.yaniUserId } returns flowOf(USER_ID)
        every { settingsStore.yaniContentLanguage } returns flowOf(YaniContentLanguage.entries.first())
        coEvery { storage.getNotifications(USER_ID, any(), 50, 0) } answers { savedPage }
        coEvery { storage.saveNotifications(any(), any()) } answers { savedPage = firstArg() }
        coEvery { storage.getNotificationCounts(USER_ID) } answers { savedCounts }
        coEvery { storage.saveNotificationCounts(any()) } answers { savedCounts = firstArg() }
    }

    private fun createRepository() = YaniProfileNotificationsRepository(api, storage, settingsStore)

    @Test
    fun `concurrent counts and first-page requests share a single network call`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        coEvery { api.getNotifications(limit = 50, offset = 0) } coAnswers {
            gate.await()
            listOf(
                YaniNotificationDto(id = 1, type = "anime", viewed = false),
                YaniNotificationDto(id = 2, type = "anime", viewed = true),
            )
        }
        val repository = createRepository()

        val countsFirst = async { repository.getNotificationCounts() }
        val countsSecond = async { repository.getNotificationCounts() }
        val page = async { repository.getNotifications(limit = 50, offset = 0) }
        gate.complete(Unit)

        val (firstCounts, secondCounts) = awaitAll(countsFirst, countsSecond)
        val notifications = page.await()

        assertEquals(1, firstCounts.single().count)
        assertEquals(1, secondCounts.single().count)
        assertEquals(listOf(1, 2), notifications.map { it.id })
        coVerify(exactly = 1) { api.getNotifications(limit = 50, offset = 0) }
    }

    @Test
    fun `first-page fetch populates notification counts cache`() = runBlocking {
        coEvery { api.getNotifications(limit = 50, offset = 0) } returns listOf(
            YaniNotificationDto(id = 10, type = "comment", viewed = false),
        )
        val repository = createRepository()

        val notifications = repository.getNotifications(limit = 50, offset = 0)
        val counts = repository.getNotificationCounts()

        assertEquals(listOf(10), notifications.map { it.id })
        assertEquals("comment", counts.single().type)
        assertEquals(1, counts.single().count)
        coVerify(exactly = 1) { api.getNotifications(limit = 50, offset = 0) }
    }

    @Test
    fun `invalidation during in-flight fetch skips writing stale cache`() = runBlocking {
        val fetchStarted = CompletableDeferred<Unit>()
        val releaseFetch = CompletableDeferred<Unit>()
        coEvery { api.getNotifications(limit = 50, offset = 0) } coAnswers {
            fetchStarted.complete(Unit)
            releaseFetch.await()
            listOf(YaniNotificationDto(id = 1, type = "anime", viewed = false))
        }
        coEvery { api.markNotificationRead(1) } returns true
        coEvery { storage.deleteNotifications(USER_ID) } answers { savedPage = null }
        coEvery { storage.deleteNotificationCounts(USER_ID) } answers { savedCounts = null }
        val repository = createRepository()

        val inFlight = async { repository.getNotifications(limit = 50, offset = 0) }
        fetchStarted.await()
        repository.markNotificationRead(1)
        releaseFetch.complete(Unit)
        inFlight.await()

        assertEquals(null, savedPage)
        assertEquals(null, savedCounts)
    }

    private companion object {
        const val USER_ID = 42
    }
}
