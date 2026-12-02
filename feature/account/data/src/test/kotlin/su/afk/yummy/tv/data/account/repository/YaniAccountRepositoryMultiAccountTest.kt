package su.afk.yummy.tv.data.account.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.api.YaniSessionSnapshot
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.network.YaniAccountApi

class YaniAccountRepositoryMultiAccountTest : BaseUnitTest() {

    private val api = mockk<YaniAccountApi>(relaxed = true)
    private val settingsStore = mockk<YaniAccountSettingsStore>(relaxed = true)
    private val authPreferences = mockk<YaniAuthPreferences>(relaxed = true)
    private val accountStorage = mockk<AccountStorage>(relaxed = true)
    private val documentCache = mockk<DocumentCacheStorage>(relaxed = true)
    private val animeStorage = mockk<AnimeStorage>(relaxed = true)
    private val analyticsTracker = mockk<AnalyticsTracker>(relaxed = true)
    private val authTokenBackup = mockk<AuthTokenBackup>(relaxed = true)
    private val pendingMutationFlusher = mockk<PendingMutationFlusher>(relaxed = true)

    private val activeSession = MutableStateFlow(YaniSessionSnapshot(1, "token-1"))
    private val projectedUserId = MutableStateFlow(1)

    private fun createRepository(): YaniAccountRepository {
        every { authPreferences.activeSession } returns activeSession
        every { settingsStore.projectedYaniUserId } returns projectedUserId
        return YaniAccountRepository(
            api = api,
            settingsStore = settingsStore,
            yaniAuthPreferences = authPreferences,
            accountStorage = accountStorage,
            documentCache = documentCache,
            animeStorage = animeStorage,
            analyticsTracker = analyticsTracker,
            authTokenBackup = authTokenBackup,
            pendingMutationFlusher = pendingMutationFlusher,
        )
    }

    @Test
    fun `removeSavedAccount removes inactive account and clears only its scoped data`() = runTest {
        val repo = createRepository()
        coEvery { authPreferences.readSavedSessions() } returns SavedYaniSessions(
            activeUserId = 1,
            tokensByUserId = mapOf(1 to "token-1", 2 to "token-2"),
        )
        val written = slot<SavedYaniSessions>()
        coEvery { authPreferences.writeSavedSessions(capture(written)) } returns Unit

        repo.removeSavedAccount(2)

        assertEquals(1, written.captured.activeUserId)
        assertEquals(mapOf(1 to "token-1"), written.captured.tokensByUserId)
        coVerify(exactly = 1) { documentCache.deleteByPrefix("user:2:") }
        coVerify(exactly = 1) { accountStorage.clearUserScoped(2) }
        coVerify(exactly = 1) { settingsStore.clearUserAccountSettings(2) }
        coVerify(exactly = 0) { api.logout() }
    }

    @Test
    fun `logout preserves block store backup with remaining account token`() = runTest {
        val repo = createRepository()
        coEvery { authPreferences.readSavedSessions() } returns SavedYaniSessions(
            activeUserId = 1,
            tokensByUserId = mapOf(1 to "token-1", 2 to "token-2"),
        )
        val written = slot<SavedYaniSessions>()
        coEvery { authPreferences.writeSavedSessions(capture(written)) } returns Unit

        repo.logout()

        assertNull(written.captured.activeUserId)
        assertEquals(mapOf(2 to "token-2"), written.captured.tokensByUserId)
        coVerify(exactly = 1) { authTokenBackup.save("token-2") }
        coVerify(exactly = 0) { authTokenBackup.clear() }
        coVerify(exactly = 1) { settingsStore.clearUserAccountSettings(1) }
    }
}
