package su.afk.yummy.tv.data.details.repository

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeDetailsCache
import su.afk.yummy.tv.core.storage.anime.AnimeDetailsEntry
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.details.network.YaniAnimeApi

class YaniAnimeRepositoryStaticMirrorTmdbTest : BaseUnitTest() {

    private val animeStorage: AnimeStorage = mockk(relaxed = true)
    private val settingsStore: YaniAccountSettingsStore = mockk()
    private val documentCache: DocumentCacheStorage = mockk()

    @Test
    fun `reads from static mirror and applies language translation`() = runBlocking {
        val mirrorJson = """
            {
              "malId": 52991,
              "tmdbId": 209867,
              "seasonNumber": 1,
              "episodes": [
                {
                  "episodeNumber": 1,
                  "title": "Путешествие",
                  "overview": "Описание RU",
                  "translations": {
                    "en": { "title": "The Journey", "overview": "Overview EN" }
                  }
                }
              ]
            }
        """.trimIndent()
        val staticSource = object : StaticMirrorTmdbMetadataSource {
            override suspend fun fetchEpisodesJson(malId: Int): String = mirrorJson
        }
        val repo = createRepository(setOf(staticSource))

        val info = repo.getAnimeEpisodeInfo(ANIME_ID)

        assertEquals("The Journey", info["1"]?.title)
        assertEquals("Overview EN", info["1"]?.description)
    }

    @Test
    fun `without static mirror configured, returns empty episode info cleanly`() = runBlocking {
        val repo = createRepository(emptySet())

        val info = repo.getAnimeEpisodeInfo(ANIME_ID)

        assertTrue(info.isEmpty())
    }

    @Test
    fun `reads translations ru and falls back to ru overview when uk overview missing`() = runBlocking {
        val mirrorJson = """
            {
              "malId": 52991,
              "episodes": [
                {
                  "episodeNumber": 1,
                  "translations": {
                    "ru": { "title": "Путешествие", "overview": "Описание RU" },
                    "uk": { "title": "Подорож" }
                  }
                }
              ]
            }
        """.trimIndent()
        val staticSource = object : StaticMirrorTmdbMetadataSource {
            override suspend fun fetchEpisodesJson(malId: Int): String = mirrorJson
        }
        val repoRu = createRepository(setOf(staticSource), langCode = "ru")
        val infoRu = repoRu.getAnimeEpisodeInfo(ANIME_ID)
        assertEquals("Путешествие", infoRu["1"]?.title)
        assertEquals("Описание RU", infoRu["1"]?.description)

        val repoUk = createRepository(setOf(staticSource), langCode = "uk")
        val infoUk = repoUk.getAnimeEpisodeInfo(ANIME_ID)
        assertEquals("Подорож", infoUk["1"]?.title)
        assertEquals("Описание RU", infoUk["1"]?.description)
    }

    @Test
    fun `falls back to en when ru title or overview is missing`() = runBlocking {
        val mirrorJson = """
            {
              "malId": 52991,
              "episodes": [
                {
                  "episodeNumber": 1,
                  "translations": {
                    "ru": { "title": "Путешествие" },
                    "en": { "title": "The Journey", "overview": "Overview EN" }
                  }
                },
                {
                  "episodeNumber": 2,
                  "translations": {
                    "en": { "title": "Episode 2 EN", "overview": "Overview 2 EN" }
                  }
                }
              ]
            }
        """.trimIndent()
        val staticSource = object : StaticMirrorTmdbMetadataSource {
            override suspend fun fetchEpisodesJson(malId: Int): String = mirrorJson
        }
        val repoRu = createRepository(setOf(staticSource), langCode = "ru")
        val infoRu = repoRu.getAnimeEpisodeInfo(ANIME_ID)
        assertEquals("Путешествие", infoRu["1"]?.title)
        assertEquals("Overview EN", infoRu["1"]?.description)
        assertEquals("Episode 2 EN", infoRu["2"]?.title)
        assertEquals("Overview 2 EN", infoRu["2"]?.description)
    }

    @Test
    fun `uk falls back to en before ru when uk fields are missing`() = runBlocking {
        val mirrorJson = """
            {
              "malId": 52991,
              "episodes": [
                {
                  "episodeNumber": 1,
                  "translations": {
                    "ru": { "title": "Путешествие", "overview": "Описание RU" },
                    "en": { "title": "The Journey", "overview": "Overview EN" },
                    "uk": { "title": "Подорож" }
                  }
                }
              ]
            }
        """.trimIndent()
        val staticSource = object : StaticMirrorTmdbMetadataSource {
            override suspend fun fetchEpisodesJson(malId: Int): String = mirrorJson
        }
        val repoUk = createRepository(setOf(staticSource), langCode = "uk")
        val infoUk = repoUk.getAnimeEpisodeInfo(ANIME_ID)
        assertEquals("Подорож", infoUk["1"]?.title)
        assertEquals("Overview EN", infoUk["1"]?.description)
    }

    private fun createRepository(
        staticMirrorSources: Set<StaticMirrorTmdbMetadataSource>,
        langCode: String = "en",
    ): YaniAnimeEpisodeMetadataRepository {
        val lang = YaniContentLanguage.entries.first { it.apiCode == langCode }
        every { settingsStore.yaniContentLanguage } returns flowOf(lang)
        coEvery { animeStorage.getDetails(ANIME_ID, langCode) } returns AnimeDetailsCache(
            entry = AnimeDetailsEntry(
                animeId = ANIME_ID,
                language = langCode,
                animeUrl = "url",
                title = "title",
                description = "description",
                malId = MAL_ID,
                cachedAt = System.currentTimeMillis(),
            ),
            otherTitles = emptyList(),
            genres = emptyList(),
            creators = emptyList(),
            studios = emptyList(),
            viewingOrder = emptyList(),
            screenshots = emptyList(),
        )
        coEvery {
            documentCache.getOrFetch<Any?>(any(), any(), any(), any(), any(), any())
        } coAnswers { arg<suspend () -> Any?>(5).invoke() }

        return YaniAnimeEpisodeMetadataRepository(
            settingsStore = settingsStore,
            documentCache = documentCache,
            episodeFlagsSources = emptySet(),
            staticMirrorTmdbSources = staticMirrorSources,
            staticMirrorCatalogSources = emptySet(),
            detailsRepository = testDetailsRepository(
                api = mockk<YaniAnimeApi>(relaxed = true),
                animeStorage = animeStorage,
                accountStorage = mockk<AccountStorage>(relaxed = true),
                settingsStore = settingsStore,
            ),
        )
    }

    private companion object {
        const val ANIME_ID = 777
        const val MAL_ID = 52991
    }
}
