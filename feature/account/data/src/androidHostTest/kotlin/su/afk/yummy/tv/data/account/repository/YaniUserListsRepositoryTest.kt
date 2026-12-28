package su.afk.yummy.tv.data.account.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountAnimeListStateEntry
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.AccountUserListCache
import su.afk.yummy.tv.core.storage.account.AccountUserListItemEntry
import su.afk.yummy.tv.core.storage.account.AccountUserListPageEntry
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.dto.lists.YaniAnimeListStateDto
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.domain.account.model.UserAnimeList

class YaniUserListsRepositoryTest : BaseUnitTest() {
    private val api: YaniAccountApi = mockk()
    private val storage: AccountStorage = mockk(relaxed = true)
    private val settingsStore: YaniAccountSettingsStore = mockk()

    private val listCaches = mutableMapOf<Int, AccountUserListCache>()
    private var savedState: AccountAnimeListStateEntry? = null

    @Before
    fun setUp() {
        every { settingsStore.yaniUserId } returns flowOf(USER_ID)
        every { settingsStore.yaniContentLanguage } returns flowOf(YaniContentLanguage.RUSSIAN)
        coEvery { storage.getAnimeListState(USER_ID, any()) } answers {
            val id = secondArg<Int>()
            savedState?.takeIf { it.animeId == id }
        }
        coEvery { storage.saveAnimeListState(any()) } answers { savedState = firstArg() }
        coEvery { storage.getUserList(USER_ID, any(), any()) } answers { listCaches[secondArg()] }
    }

    private fun createRepository() = YaniUserListsRepository(api, storage, settingsStore)

    @Test
    fun `getAnimeListState derives list and favorite from fresh cached user lists without network`() = runBlocking {
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        populateAllLists(
            cachedAt = now - 60_000L,
            itemsByList = mapOf(
                UserAnimeList.WATCHING.id to listOf(ANIME_ID),
                FAVORITES_LIST_ID to listOf(ANIME_ID),
            ),
        )

        val state = createRepository().getAnimeListState(ANIME_ID)

        assertEquals(UserAnimeList.WATCHING, state?.list)
        assertTrue(state?.isFavorite == true)
        coVerify(exactly = 0) { api.getAnimeListState(any()) }
    }

    @Test
    fun `getAnimeListState returns empty state from fresh cached user lists for unlisted anime`() = runBlocking {
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        populateAllLists(cachedAt = now - 60_000L, itemsByList = emptyMap())

        val state = createRepository().getAnimeListState(ANIME_ID)

        assertNull(state?.list)
        assertFalse(state?.isFavorite == true)
        coVerify(exactly = 0) { api.getAnimeListState(any()) }
    }

    @Test
    fun `getAnimeListState hits network when forceRefresh is true`() = runBlocking {
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        populateAllLists(cachedAt = now - 60_000L, itemsByList = emptyMap())
        coEvery { api.getAnimeListState(ANIME_ID) } returns YaniAnimeListStateDto(
            isFavorite = true,
            list = UserAnimeList.COMPLETED.id,
        )

        val state = createRepository().getAnimeListState(ANIME_ID, forceRefresh = true)

        assertEquals(UserAnimeList.COMPLETED, state?.list)
        assertTrue(state?.isFavorite == true)
        coVerify(exactly = 1) { api.getAnimeListState(ANIME_ID) }
    }

    @Test
    fun `getAnimeListState hits network when cached user lists are stale`() = runBlocking {
        populateAllLists(cachedAt = 0L, itemsByList = emptyMap())
        coEvery { api.getAnimeListState(ANIME_ID) } returns YaniAnimeListStateDto(
            isFavorite = false,
            list = UserAnimeList.PLANNED.id,
        )

        val state = createRepository().getAnimeListState(ANIME_ID)

        assertEquals(UserAnimeList.PLANNED, state?.list)
        coVerify(exactly = 1) { api.getAnimeListState(ANIME_ID) }
    }

    private fun populateAllLists(
        cachedAt: Long,
        itemsByList: Map<Int, List<Int>>,
    ) {
        val allIds = UserAnimeList.entries.map(UserAnimeList::id) + FAVORITES_LIST_ID
        allIds.forEach { listId ->
            val items = itemsByList[listId].orEmpty().mapIndexed { index, animeId ->
                AccountUserListItemEntry(
                    userId = USER_ID,
                    listId = listId,
                    language = LANGUAGE,
                    position = index,
                    animeId = animeId,
                    title = "Anime $animeId",
                    posterUrl = null,
                    rating = null,
                    userRating = null,
                    year = null,
                    isFavorite = listId == FAVORITES_LIST_ID,
                    updatedAtSeconds = cachedAt / 1000L,
                )
            }
            listCaches[listId] = AccountUserListCache(
                entry = AccountUserListPageEntry(
                    userId = USER_ID,
                    listId = listId,
                    language = LANGUAGE,
                    cachedAt = cachedAt,
                ),
                items = items,
            )
        }
    }

    private companion object {
        const val USER_ID = 42
        const val ANIME_ID = 777
        const val FAVORITES_LIST_ID = 4
        const val LANGUAGE = "ru"
    }
}
