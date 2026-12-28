package su.afk.yummy.tv.data.account.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountRatingBucketCacheEntry
import su.afk.yummy.tv.core.storage.account.AccountRatingBucketEntry
import su.afk.yummy.tv.core.storage.account.AccountRatingBucketsCache
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.AccountUserRatingEntry
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.network.YaniAccountApi

class YaniAnimeExtrasRepositoryTest : BaseUnitTest() {
    private val api: YaniAccountApi = mockk()
    private val storage: AccountStorage = mockk(relaxed = true)
    private val settingsStore: YaniAccountSettingsStore = mockk()

    @Before
    fun setUp() {
        every { settingsStore.yaniContentLanguage } returns flowOf(YaniContentLanguage.RUSSIAN)
        every { settingsStore.yaniUserId } returns flowOf(USER_ID)
    }

    private fun createRepository() = YaniAnimeExtrasRepository(api, storage, settingsStore)

    @Test
    fun `getUserRating returns null without network for guest`() = runBlocking {
        every { settingsStore.yaniUserId } returns flowOf(0)

        val rating = createRepository().getUserRating(ANIME_ID)

        assertNull(rating)
        coVerify(exactly = 0) { api.getUserRating(any()) }
    }

    @Test
    fun `getUserRating reuses 2 hour old cached rating without network`() = runBlocking {
        val twoHoursAgo = kotlin.time.Clock.System.now().toEpochMilliseconds() - 2 * 60 * 60 * 1000L
        coEvery { storage.getUserRating(USER_ID, ANIME_ID) } returns AccountUserRatingEntry(
            userId = USER_ID,
            animeId = ANIME_ID,
            rating = 9,
            cachedAt = twoHoursAgo,
        )

        val rating = createRepository().getUserRating(ANIME_ID)

        assertEquals(9, rating)
        coVerify(exactly = 0) { api.getUserRating(any()) }
    }

    @Test
    fun `getRatingSummary reuses 2 hour old cache without network`() = runBlocking {
        val twoHoursAgo = kotlin.time.Clock.System.now().toEpochMilliseconds() - 2 * 60 * 60 * 1000L
        coEvery { storage.getRatingBuckets(ANIME_ID) } returns AccountRatingBucketsCache(
            entry = AccountRatingBucketCacheEntry(animeId = ANIME_ID, cachedAt = twoHoursAgo),
            buckets = listOf(AccountRatingBucketEntry(animeId = ANIME_ID, position = 0, rating = 10, count = 5)),
        )

        val summary = createRepository().getRatingSummary(ANIME_ID)

        assertEquals(1, summary.distribution.size)
        assertEquals(5, summary.distribution.first().count)
        coVerify(exactly = 0) { api.getRatingBuckets(any()) }
    }

    private companion object {
        const val USER_ID = 42
        const val ANIME_ID = 100
    }
}
