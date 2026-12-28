package su.afk.yummy.tv.feature.player.handler

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeEpisodes
import su.afk.yummy.tv.core.model.anime.AnimeRating
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAnimeListStateUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeListUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.library.usecase.RemoveLibraryItemUseCase
import su.afk.yummy.tv.domain.library.usecase.UpsertLibraryItemUseCase
import su.afk.yummy.tv.domain.player.usecase.GetAnimeWatchProgressUseCase
import su.afk.yummy.tv.feature.player.PlayerSourceBalancer
import su.afk.yummy.tv.feature.player.PlayerSourceDubbing
import su.afk.yummy.tv.feature.player.PlayerSourceEpisode
import su.afk.yummy.tv.feature.player.PlayerSourceGraph

class PlayerLibraryAutoListHandlerTest : BaseUnitTest() {

    private val settingsStore: PlayerSettingsStore = mockk()
    private val getAccountSession: GetAccountSessionUseCase = mockk()
    private val getAnimeWatchProgress: GetAnimeWatchProgressUseCase = mockk()
    private val getAnimeDetails: GetAnimeDetailsUseCase = mockk()
    private val getAnimeListState: GetAnimeListStateUseCase = mockk()
    private val setAnimeList: SetAnimeListUseCase = mockk(relaxed = true)
    private val upsertLibraryItem: UpsertLibraryItemUseCase = mockk(relaxed = true)
    private val removeLibraryItem: RemoveLibraryItemUseCase = mockk(relaxed = true)
    private val pendingMutationQueue: PendingMutationQueue = mockk(relaxed = true)

    private lateinit var handler: PlayerLibraryAutoListHandler

    @Before
    fun setUp() {
        every { settingsStore.autoManageLibraryLists } returns flowOf(true)
        coEvery { getAccountSession() } returns AccountSession(isAuthorized = true, userId = USER_ID)
        coEvery { getAnimeListState(ANIME_ID) } returns null
        handler = PlayerLibraryAutoListHandler(
            settingsStore = settingsStore,
            getAccountSession = getAccountSession,
            getAnimeWatchProgress = getAnimeWatchProgress,
            getAnimeDetails = getAnimeDetails,
            getAnimeListState = getAnimeListState,
            setAnimeList = setAnimeList,
            upsertLibraryItem = upsertLibraryItem,
            removeLibraryItem = removeLibraryItem,
            pendingMutationQueue = pendingMutationQueue,
        )
    }

    @Test
    fun `server watched episode plus local half-watched episode moves title to watching`() = runTest {
        coEvery { getAnimeDetails(ANIME_ID) } returns details(status = "ongoing", totalEpisodes = 12)
        coEvery { getAnimeWatchProgress(ANIME_ID) } returns listOf(localProgress("2", 13 * MINUTE_MS))
        val graph = sourceGraph(
            serverEpisode(id = 1, number = "1", watchedEndTimeSeconds = 23 * 60),
            serverEpisode(id = 2, number = "2", watchedEndTimeSeconds = null),
        )

        handler.onProgressSaved(
            animeId = ANIME_ID,
            sourceGraph = graph,
            positionMs = 13 * MINUTE_MS,
            durationMs = DURATION_MS,
        )

        coVerify(exactly = 1) { setAnimeList(ANIME_ID, UserAnimeList.WATCHING) }
    }

    @Test
    fun `all previous episodes on server plus final episode local moves released title to completed`() = runTest {
        coEvery { getAnimeDetails(ANIME_ID) } returns details(status = "released", totalEpisodes = 3)
        coEvery { getAnimeWatchProgress(ANIME_ID) } returns listOf(localProgress("3", 23 * MINUTE_MS))
        val graph = sourceGraph(
            serverEpisode(id = 1, number = "1", watchedEndTimeSeconds = 23 * 60),
            serverEpisode(id = 2, number = "2", watchedEndTimeSeconds = 23 * 60),
            serverEpisode(id = 3, number = "3", watchedEndTimeSeconds = null),
        )

        handler.onProgressSaved(
            animeId = ANIME_ID,
            sourceGraph = graph,
            positionMs = 23 * MINUTE_MS,
            durationMs = DURATION_MS,
        )

        coVerify(exactly = 1) { setAnimeList(ANIME_ID, UserAnimeList.COMPLETED) }
    }

    @Test
    fun `same episode watched on server and locally counts only once`() = runTest {
        coEvery { getAnimeDetails(ANIME_ID) } returns details(status = "ongoing", totalEpisodes = 12)
        coEvery { getAnimeWatchProgress(ANIME_ID) } returns listOf(localProgress("1", 13 * MINUTE_MS))
        val graph = sourceGraph(
            serverEpisode(id = 1, number = "01", watchedEndTimeSeconds = 13 * 60),
        )

        handler.onProgressSaved(
            animeId = ANIME_ID,
            sourceGraph = graph,
            positionMs = 13 * MINUTE_MS,
            durationMs = DURATION_MS,
        )

        coVerify(exactly = 0) { setAnimeList(any(), any()) }
    }

    @Test
    fun `disabled setting skips list update`() = runTest {
        every { settingsStore.autoManageLibraryLists } returns flowOf(false)
        val graph = sourceGraph(
            serverEpisode(id = 1, number = "1", watchedEndTimeSeconds = 23 * 60),
            serverEpisode(id = 2, number = "2", watchedEndTimeSeconds = 23 * 60),
        )

        handler.onProgressSaved(
            animeId = ANIME_ID,
            sourceGraph = graph,
            positionMs = 23 * MINUTE_MS,
            durationMs = DURATION_MS,
        )

        coVerify(exactly = 0) { setAnimeList(any(), any()) }
    }

    @Test
    fun `guest session skips list update`() = runTest {
        coEvery { getAccountSession() } returns AccountSession(isAuthorized = false, userId = 0)
        val graph = sourceGraph(
            serverEpisode(id = 1, number = "1", watchedEndTimeSeconds = 23 * 60),
            serverEpisode(id = 2, number = "2", watchedEndTimeSeconds = 23 * 60),
        )

        handler.onProgressSaved(
            animeId = ANIME_ID,
            sourceGraph = graph,
            positionMs = 23 * MINUTE_MS,
            durationMs = DURATION_MS,
        )

        coVerify(exactly = 0) { setAnimeList(any(), any()) }
    }

    private fun details(status: String, totalEpisodes: Int): AnimeDetails =
        AnimeDetails(
            id = ANIME_ID,
            animeUrl = "test-anime",
            title = "Test Anime",
            description = "",
            poster = null,
            rating = AnimeRating(
                average = null,
                counters = null,
                kinopoisk = null,
                shikimori = null,
                myAnimeList = null,
            ),
            genres = emptyList(),
            year = 2026,
            ageRating = null,
            views = null,
            status = status,
            type = "tv",
            episodes = AnimeEpisodes(
                count = totalEpisodes,
                aired = totalEpisodes,
                nextDateEpochSeconds = null,
                prevDateEpochSeconds = null,
            ),
            otherTitles = emptyList(),
            creators = emptyList(),
            studios = emptyList(),
            viewingOrder = emptyList(),
            screenshots = emptyList(),
        )

    private fun localProgress(episode: String, positionMs: Long): AnimeWatchProgress =
        AnimeWatchProgress(
            animeId = ANIME_ID,
            episode = episode,
            episodeUrl = "https://example.com/$episode",
            positionMs = positionMs,
            durationMs = DURATION_MS,
            updatedAt = 200_000L,
        )

    private fun serverEpisode(id: Int, number: String, watchedEndTimeSeconds: Int?): PlayerSourceEpisode =
        PlayerSourceEpisode(
            id = id,
            number = number,
            iframeUrl = "https://example.com/server/$id",
            watchedEndTimeSeconds = watchedEndTimeSeconds,
            watchedDateSeconds = watchedEndTimeSeconds?.let { 100L },
            durationSeconds = DURATION_SECONDS,
        )

    private fun sourceGraph(vararg episodes: PlayerSourceEpisode): PlayerSourceGraph =
        PlayerSourceGraph(
            balancers = listOf(
                PlayerSourceBalancer(
                    name = "Kodik",
                    dubbings = listOf(
                        PlayerSourceDubbing(
                            name = "AniLibria",
                            episodes = episodes.toList(),
                        ),
                    ),
                ),
            ),
        )

    private companion object {
        const val ANIME_ID = 42
        const val USER_ID = 7
        const val MINUTE_MS = 60_000L
        const val DURATION_SECONDS = 24 * 60
        const val DURATION_MS = DURATION_SECONDS * 1_000L
    }
}
