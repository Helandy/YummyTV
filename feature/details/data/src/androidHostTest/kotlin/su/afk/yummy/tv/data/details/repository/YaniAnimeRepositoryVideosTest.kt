package su.afk.yummy.tv.data.details.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeDetailsCache
import su.afk.yummy.tv.core.storage.anime.AnimeDetailsEntry
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.AnimeVideoCacheEntry
import su.afk.yummy.tv.core.storage.anime.AnimeVideosCache
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.details.dto.YaniAnimeVideosDto
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import java.util.concurrent.atomic.AtomicInteger

/**
 * Загрузка видео живёт в общем запросе на тайтл и пользователя: гонка вызывающих не должна слать
 * мегабайтный `/videos` несколько раз. Репозиторий ходит в реальные `Dispatchers.IO`, поэтому тесты —
 * на `runBlocking` с воротами, а не на виртуальном времени.
 */
class YaniAnimeRepositoryVideosTest : BaseUnitTest() {

    private val api: YaniAnimeApi = mockk()
    private val animeStorage: AnimeStorage = mockk(relaxed = true)
    private val settingsStore: YaniAccountSettingsStore = mockk()

    private val apiCalls = AtomicInteger()
    private val userIdReads = AtomicInteger()
    private var userIdOf: (read: Int) -> Int = { USER_ID }
    private val gate = CompletableDeferred<Unit>()

    @Before
    fun setUp() {
        every { settingsStore.yaniContentLanguage } returns flowOf(YaniContentLanguage.RUSSIAN)
        every { settingsStore.yaniUserId } answers {
            flow { emit(userIdOf(userIdReads.incrementAndGet())) }
        }
        coEvery { animeStorage.getVideos(any(), any()) } returns null
        coEvery { api.getAnimeVideos(ANIME_ID) } coAnswers {
            apiCalls.incrementAndGet()
            gate.await()
            YaniAnimeVideosDto()
        }
    }

    private fun createRepository(extraVideoRepositories: Set<ExtraVideoRepository> = emptySet()) =
        YaniAnimeVideosRepository(
            api = api,
            animeStorage = animeStorage,
            settingsStore = settingsStore,
            documentCache = passThroughDocumentCache(),
            extraVideoRepositories = extraVideoRepositories,
            detailsRepository = testDetailsRepository(
                api = api,
                animeStorage = animeStorage,
                accountStorage = mockk<AccountStorage>(relaxed = true),
                settingsStore = settingsStore,
            ),
            detailsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )

    private fun passThroughDocumentCache(): DocumentCacheStorage = object : DocumentCacheStorage {
        override suspend fun <T> getOrFetch(
            cacheKey: String,
            ttlMs: Long,
            forceRefresh: Boolean,
            decode: (String) -> T,
            encode: (T) -> String,
            fetch: suspend () -> T,
        ): T = fetch()

        override suspend fun read(cacheKey: String): String? = null
        override suspend fun delete(cacheKey: String) = Unit
        override suspend fun deleteByPrefix(prefix: String) = Unit
        override suspend fun deleteUserNamespace(namespace: String) = Unit
    }

    @Test
    fun `concurrent callers share one videos request`() = runBlocking {
        val repository = createRepository()

        val first = async(Dispatchers.Default) { repository.getAnimeVideos(ANIME_ID) }
        val second = async(Dispatchers.Default) { repository.refreshAnimeVideos(ANIME_ID) }
        awaitUntil { userIdReads.get() == 2 }
        delay(SETTLE_MS)
        gate.complete(Unit)
        first.await()
        second.await()

        coVerify(exactly = 1) { api.getAnimeVideos(ANIME_ID) }
    }

    @Test
    fun `callers of different users do not share a request`() = runBlocking {
        userIdOf = { read -> read }
        val repository = createRepository()

        val first = async(Dispatchers.Default) { repository.getAnimeVideos(ANIME_ID) }
        val second = async(Dispatchers.Default) { repository.getAnimeVideos(ANIME_ID) }
        awaitUntil { apiCalls.get() == 2 }
        gate.complete(Unit)
        first.await()
        second.await()

        coVerify(exactly = 2) { api.getAnimeVideos(ANIME_ID) }
    }

    @Test
    fun `a finished request is not reused by a later call`() = runBlocking {
        gate.complete(Unit)
        val repository = createRepository()

        repository.getAnimeVideos(ANIME_ID)
        repository.getAnimeVideos(ANIME_ID)

        coVerify(exactly = 2) { api.getAnimeVideos(ANIME_ID) }
    }

    @Test
    fun `cancelling one waiter does not cancel the shared request for the others`() = runBlocking {
        val repository = createRepository()

        val cancelled = async(Dispatchers.Default) { repository.getAnimeVideos(ANIME_ID) }
        val survivor = async(Dispatchers.Default) { repository.getAnimeVideos(ANIME_ID) }
        awaitUntil { userIdReads.get() == 2 }
        delay(SETTLE_MS)
        cancelled.cancelAndJoin()
        gate.complete(Unit)

        withTimeout(TIMEOUT_MS) { survivor.await() }
        coVerify(exactly = 1) { api.getAnimeVideos(ANIME_ID) }
    }

    @Test
    fun `refreshAnimeVideos with empty extraSourceIds skips all extra repositories`() = runBlocking {
        gate.complete(Unit)
        val sameband = extraRepo("sameband")
        val anilibria = extraRepo("anilibria")
        val repository = createRepository(extraVideoRepositories = setOf(sameband, anilibria))

        repository.refreshAnimeVideos(ANIME_ID, extraSourceIds = emptySet())

        coVerify(exactly = 0) { sameband.videos(any()) }
        coVerify(exactly = 0) { anilibria.videos(any()) }
    }

    @Test
    fun `refreshAnimeVideos with specific extraSourceIds queries only matching extra repository`() = runBlocking {
        gate.complete(Unit)
        coEvery { animeStorage.getDetails(ANIME_ID, any()) } returns AnimeDetailsCache(
            entry = AnimeDetailsEntry(
                animeId = ANIME_ID,
                language = "ru",
                animeUrl = "konosuba-3",
                title = "KonoSuba 3",
                description = "",
                cachedAt = System.currentTimeMillis(),
            ),
            otherTitles = emptyList(),
            genres = emptyList(),
            creators = emptyList(),
            studios = emptyList(),
            viewingOrder = emptyList(),
            screenshots = emptyList(),
        )
        val sameband = extraRepo("sameband")
        val anilibria = extraRepo("anilibria")
        val repository = createRepository(extraVideoRepositories = setOf(sameband, anilibria))

        repository.refreshAnimeVideos(ANIME_ID, extraSourceIds = setOf("sameband"))

        coVerify(exactly = 1) { sameband.videos(any()) }
        coVerify(exactly = 0) { anilibria.videos(any()) }
    }

    @Test
    fun `getAnimeVideos keeps 12 hour old cache for released guest title without network`() = runBlocking {
        gate.complete(Unit)
        userIdOf = { 0 }
        val twelveHoursAgo = System.currentTimeMillis() - 12 * 60 * 60 * 1000L
        coEvery { animeStorage.getDetails(ANIME_ID, any()) } returns AnimeDetailsCache(
            entry = AnimeDetailsEntry(
                animeId = ANIME_ID,
                language = "ru",
                animeUrl = "frieren",
                title = "Frieren",
                description = "",
                status = "released",
                cachedAt = twelveHoursAgo,
            ),
            otherTitles = emptyList(),
            genres = emptyList(),
            creators = emptyList(),
            studios = emptyList(),
            viewingOrder = emptyList(),
            screenshots = emptyList(),
        )
        coEvery { animeStorage.getVideos(ANIME_ID, any()) } returns AnimeVideosCache(
            entry = AnimeVideoCacheEntry(animeId = ANIME_ID, language = "ru", cachedAt = twelveHoursAgo),
            videos = emptyList(),
        )

        createRepository().getAnimeVideos(ANIME_ID)

        coVerify(exactly = 0) { api.getAnimeVideos(any()) }
    }

    @Test
    fun `getAnimeVideos refreshes 12 hour old cache for released signed-in title`() = runBlocking {
        gate.complete(Unit)
        val twelveHoursAgo = System.currentTimeMillis() - 12 * 60 * 60 * 1000L
        coEvery { animeStorage.getDetails(ANIME_ID, any()) } returns AnimeDetailsCache(
            entry = AnimeDetailsEntry(
                animeId = ANIME_ID,
                language = "ru",
                animeUrl = "frieren",
                title = "Frieren",
                description = "",
                status = "released",
                cachedAt = twelveHoursAgo,
            ),
            otherTitles = emptyList(),
            genres = emptyList(),
            creators = emptyList(),
            studios = emptyList(),
            viewingOrder = emptyList(),
            screenshots = emptyList(),
        )
        coEvery { animeStorage.getVideos(ANIME_ID, any()) } returns AnimeVideosCache(
            entry = AnimeVideoCacheEntry(animeId = ANIME_ID, language = "ru", cachedAt = twelveHoursAgo),
            videos = emptyList(),
        )

        createRepository().getAnimeVideos(ANIME_ID)

        coVerify(exactly = 1) { api.getAnimeVideos(ANIME_ID) }
    }

    @Test
    fun `getAnimeVideos keeps 3 hour old cache for ongoing guest title without network`() = runBlocking {
        gate.complete(Unit)
        userIdOf = { 0 }
        val threeHoursAgo = System.currentTimeMillis() - 3 * 60 * 60 * 1000L
        coEvery { animeStorage.getDetails(ANIME_ID, any()) } returns AnimeDetailsCache(
            entry = AnimeDetailsEntry(
                animeId = ANIME_ID,
                language = "ru",
                animeUrl = "ongoing-show",
                title = "Ongoing",
                description = "",
                status = "ongoing",
                cachedAt = threeHoursAgo,
            ),
            otherTitles = emptyList(),
            genres = emptyList(),
            creators = emptyList(),
            studios = emptyList(),
            viewingOrder = emptyList(),
            screenshots = emptyList(),
        )
        coEvery { animeStorage.getVideos(ANIME_ID, any()) } returns AnimeVideosCache(
            entry = AnimeVideoCacheEntry(animeId = ANIME_ID, language = "ru", cachedAt = threeHoursAgo),
            videos = emptyList(),
        )

        createRepository().getAnimeVideos(ANIME_ID)

        coVerify(exactly = 0) { api.getAnimeVideos(any()) }
    }

    @Test
    fun `getAnimeVideos refreshes 40 minute old cache for ongoing signed-in title`() = runBlocking {
        gate.complete(Unit)
        val fortyMinAgo = System.currentTimeMillis() - 40 * 60 * 1000L
        coEvery { animeStorage.getDetails(ANIME_ID, any()) } returns AnimeDetailsCache(
            entry = AnimeDetailsEntry(
                animeId = ANIME_ID,
                language = "ru",
                animeUrl = "ongoing-show",
                title = "Ongoing",
                description = "",
                status = "ongoing",
                cachedAt = fortyMinAgo,
            ),
            otherTitles = emptyList(),
            genres = emptyList(),
            creators = emptyList(),
            studios = emptyList(),
            viewingOrder = emptyList(),
            screenshots = emptyList(),
        )
        coEvery { animeStorage.getVideos(ANIME_ID, any()) } returns AnimeVideosCache(
            entry = AnimeVideoCacheEntry(animeId = ANIME_ID, language = "ru", cachedAt = fortyMinAgo),
            videos = emptyList(),
        )

        createRepository().getAnimeVideos(ANIME_ID)

        coVerify(exactly = 1) { api.getAnimeVideos(ANIME_ID) }
    }

    private fun extraRepo(sourceId: String): ExtraVideoRepository = mockk(relaxed = true) {
        every { this@mockk.sourceId } returns sourceId
        coEvery { videos(any()) } returns emptyList()
    }

    private suspend fun awaitUntil(condition: () -> Boolean) = withTimeout(TIMEOUT_MS) {
        while (!condition()) delay(POLL_MS)
    }

    private companion object {
        const val ANIME_ID = 1512
        const val USER_ID = 7
        const val SETTLE_MS = 100L
        const val POLL_MS = 5L
        const val TIMEOUT_MS = 5_000L
    }
}
