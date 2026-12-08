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
import su.afk.yummy.tv.core.storage.account.ACCOUNT_PROFILE_KEY_CURRENT
import su.afk.yummy.tv.core.storage.account.AccountProfileEntry
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.accountProfileUserKey
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.dto.profile.YaniAvatarDto
import su.afk.yummy.tv.data.account.dto.profile.YaniProfileDto
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.repository.delegate.AccountProfileCacheDelegate
import su.afk.yummy.tv.data.account.repository.delegate.AccountSessionsDelegate
import su.afk.yummy.tv.domain.account.model.YaniAccount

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
        val profileCache = AccountProfileCacheDelegate(
            api = api,
            settingsStore = settingsStore,
            accountStorage = accountStorage,
            analyticsTracker = analyticsTracker,
        )
        return YaniAccountRepository(
            api = api,
            settingsStore = settingsStore,
            yaniAuthPreferences = authPreferences,
            accountStorage = accountStorage,
            analyticsTracker = analyticsTracker,
            authTokenBackup = authTokenBackup,
            profileCache = profileCache,
            sessionsDelegate = AccountSessionsDelegate(
                api = api,
                settingsStore = settingsStore,
                yaniAuthPreferences = authPreferences,
                accountStorage = accountStorage,
                documentCache = documentCache,
                animeStorage = animeStorage,
                authTokenBackup = authTokenBackup,
                pendingMutationFlusher = pendingMutationFlusher,
                profileCache = profileCache,
            ),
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

    @Test
    fun `getSavedAccounts hydrates missing inactive profile without overwriting current`() = runTest {
        val repo = createRepository()
        val storedProfiles = mutableMapOf(
            accountProfileUserKey(1) to AccountProfileEntry(
                profileKey = accountProfileUserKey(1),
                userId = 1,
                nickname = "ActiveUser",
                avatarUrl = "https://example.com/1.png",
                cachedAt = 100L,
            ),
        )
        coEvery { authPreferences.readSavedSessions() } returns SavedYaniSessions(
            activeUserId = 1,
            tokensByUserId = linkedMapOf(1 to "token-1", 2 to "token-2"),
        )
        coEvery { accountStorage.getProfile(any()) } answers { storedProfiles[firstArg()] }
        coEvery { accountStorage.saveProfile(any()) } answers {
            val entry = firstArg<AccountProfileEntry>()
            storedProfiles[entry.profileKey] = entry
        }
        coEvery { api.getProfile("token-2") } returns YaniProfileDto(
            id = 2,
            nickname = "RestoredUser",
            avatars = YaniAvatarDto(full = "https://example.com/2.png"),
        )

        val accounts = repo.getSavedAccounts()

        assertEquals(
            listOf(
                YaniAccount(id = 1, nickname = "ActiveUser", avatarUrl = "https://example.com/1.png"),
                YaniAccount(id = 2, nickname = "RestoredUser", avatarUrl = "https://example.com/2.png"),
            ),
            accounts,
        )
        coVerify(exactly = 1) { api.getProfile("token-2") }
        coVerify(exactly = 0) { api.getProfile("token-1") }
        assertNull(storedProfiles[ACCOUNT_PROFILE_KEY_CURRENT])
        assertEquals("RestoredUser", storedProfiles[accountProfileUserKey(2)]?.nickname)
    }

    @Test
    fun `getSavedAccounts skips network when all profiles are cached`() = runTest {
        val repo = createRepository()
        coEvery { authPreferences.readSavedSessions() } returns SavedYaniSessions(
            activeUserId = 1,
            tokensByUserId = linkedMapOf(1 to "token-1", 2 to "token-2"),
        )
        coEvery { accountStorage.getProfile(accountProfileUserKey(1)) } returns AccountProfileEntry(
            profileKey = accountProfileUserKey(1),
            userId = 1,
            nickname = "User1",
            cachedAt = 0L,
        )
        coEvery { accountStorage.getProfile(accountProfileUserKey(2)) } returns AccountProfileEntry(
            profileKey = accountProfileUserKey(2),
            userId = 2,
            nickname = "User2",
            cachedAt = 0L,
        )

        val accounts = repo.getSavedAccounts()

        assertEquals(listOf("User1", "User2"), accounts.map { it.nickname })
        coVerify(exactly = 0) { api.getProfile(any()) }
    }

    @Test
    fun `getSavedAccounts falls back to userId when hydration fails`() = runTest {
        val repo = createRepository()
        every { settingsStore.yaniUserId } returns MutableStateFlow(1)
        coEvery { authPreferences.readSavedSessions() } returns SavedYaniSessions(
            activeUserId = 1,
            tokensByUserId = linkedMapOf(1 to "token-1", 2 to "token-2"),
        )
        coEvery { accountStorage.getProfile(accountProfileUserKey(1)) } returns AccountProfileEntry(
            profileKey = accountProfileUserKey(1),
            userId = 1,
            nickname = "User1",
            cachedAt = 100L,
        )
        coEvery { accountStorage.getProfile(accountProfileUserKey(2)) } returns null
        coEvery { api.getProfile("token-2") } throws IllegalStateException("offline")

        val accounts = repo.getSavedAccounts()

        assertEquals(
            listOf(
                YaniAccount(id = 1, nickname = "User1", avatarUrl = null),
                YaniAccount(id = 2, nickname = "2", avatarUrl = null),
            ),
            accounts,
        )
    }

    @Test
    fun `getSavedAccounts does not save hydrated profile if account was removed in flight`() = runTest {
        val repo = createRepository()
        var sessions = SavedYaniSessions(
            activeUserId = 1,
            tokensByUserId = linkedMapOf(1 to "token-1", 2 to "token-2"),
        )
        coEvery { authPreferences.readSavedSessions() } answers { sessions }
        coEvery { accountStorage.getProfile(accountProfileUserKey(1)) } returns AccountProfileEntry(
            profileKey = accountProfileUserKey(1),
            userId = 1,
            nickname = "User1",
            cachedAt = 100L,
        )
        coEvery { accountStorage.getProfile(accountProfileUserKey(2)) } returns null
        coEvery { api.getProfile("token-2") } coAnswers {
            sessions = SavedYaniSessions(activeUserId = 1, tokensByUserId = linkedMapOf(1 to "token-1"))
            YaniProfileDto(id = 2, nickname = "RemovedUser")
        }

        val accounts = repo.getSavedAccounts()

        assertEquals(listOf(YaniAccount(id = 1, nickname = "User1", avatarUrl = null)), accounts)
        coVerify(exactly = 0) { accountStorage.saveProfile(any()) }
    }
}
