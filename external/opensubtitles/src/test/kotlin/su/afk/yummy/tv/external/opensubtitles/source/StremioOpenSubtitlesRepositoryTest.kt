package su.afk.yummy.tv.external.opensubtitles.source

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchQuery
import java.io.File

class StremioOpenSubtitlesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `resolves via Cinemeta when imdbId is missing and filters by language with cache`() = runTest {
        var openSubtitlesRequests = 0
        val engine = MockEngine { request ->
            val url = request.url.toString()
            when {
                url.startsWith("https://v3-cinemeta.strem.io/catalog/series/top/search=") -> respond(
                    content = """
                        {
                          "metas": [
                            {"id":"tt2560140","imdb_id":"tt2560140","type":"series","name":"Attack on Titan","releaseInfo":"2013"}
                          ]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )

                url == "https://opensubtitles-v3.strem.io/subtitles/series/tt2560140:1:1.json" -> {
                    openSubtitlesRequests++
                    respond(
                        content = """
                            {
                              "subtitles": [
                                {"id":"1","url":"https://subs5.strem.io/1.srt","lang":"rus","subtitleFileName":"AoT.S01E01.ru.srt","releaseGroup":"Fansub"},
                                {"id":"2","url":"https://subs5.strem.io/2.srt","lang":"eng","subtitleFileName":"AoT.S01E01.en.srt"}
                              ]
                            }
                        """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

                else -> respond("not found", status = HttpStatusCode.NotFound)
            }
        }
        val context = mockk<Context> { every { cacheDir } returns tempFolder.root }
        val repo = StremioOpenSubtitlesRepository(context, HttpClient(engine))

        val ruResult = repo.search(
            OpenSubtitlesSearchQuery(
                titleQuery = "Attack on Titan",
                mediaType = OpenSubtitlesMediaType.SERIES,
                season = 1,
                episode = 1,
                language = "ru",
            ),
        )
        assertEquals("tt2560140", ruResult.usedImdbId)
        assertEquals(2, ruResult.totalAvailableCount)
        assertEquals(1, ruResult.items.size)
        assertEquals("1", ruResult.items.single().id)
        assertEquals(1, openSubtitlesRequests)

        // Смена языка на en использует кэш эпизода без повторного сетевого запроса.
        val enResult = repo.search(
            OpenSubtitlesSearchQuery(
                imdbId = "tt2560140",
                mediaType = OpenSubtitlesMediaType.SERIES,
                season = 1,
                episode = 1,
                language = "en",
            ),
        )
        assertEquals(1, enResult.items.size)
        assertEquals("2", enResult.items.single().id)
        assertEquals(1, openSubtitlesRequests)
    }

    @Test
    fun `downloads srt into local cache and returns file URI`() = runTest {
        val srtBody = "1\n00:00:01,000 --> 00:00:03,000\nПривет\n"
        val engine = MockEngine {
            respond(
                content = srtBody,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "text/plain"),
            )
        }
        val context = mockk<Context> { every { cacheDir } returns tempFolder.root }
        val repo = StremioOpenSubtitlesRepository(context, HttpClient(engine))

        val track = repo.downloadToCache(
            OpenSubtitlesItem(
                id = "42",
                url = "https://subs5.strem.io/42.srt",
                languageCode = "rus",
                label = "[RU] Ep 1",
            ),
        )

        assertEquals("42", track.id)
        assertTrue(track.localFileUri.startsWith("file:"))
        val cached = File(tempFolder.root, "opensubtitles/os_42.srt")
        assertTrue(cached.exists())
        assertEquals(srtBody, cached.readText())
    }
}
