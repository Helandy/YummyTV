package su.afk.yummy.tv.data.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.fullPath
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.data.update.mapper.toReleaseNotes
import su.afk.yummy.tv.data.update.network.GitHubReleaseParser
import su.afk.yummy.tv.data.update.network.GitHubReleaseSource
import su.afk.yummy.tv.data.update.repository.GitHubUpdateRepository
import su.afk.yummy.tv.domain.update.model.ReleasesUnavailableException

class GitHubReleaseTest {
    private val parser = GitHubReleaseParser()
    private val stable = fixture("v1.33")
    private val beta = fixture("v1.32")
    private val assets = fixture("assets")
    private val flags = mockk<FeatureToggleProvider>(relaxed = true)

    @Test
    fun stableRelease() = runBlocking {
        val requests = mutableListOf<String>()
        val repository = repository {
            requests.add(it)
            if (it == "/latest") stable else assets
        }
        val release = requireNotNull(repository.latestRelease("1.31", false))
        assertEquals("1.33", release.version)
        assertEquals("• Добавлен новый источник Collaps\n• Добавлен новый источник Movy", release.changelog)
        assertEquals(
            "https://github.com/Helandy/YummyTV/releases/download/v1.33/YummyTV-1.33-release.apk",
            release.apkUrl,
        )
        assertEquals(listOf("/latest", "/expanded_assets/v1.33"), requests)
    }

    @Test
    fun historyLoadsOnePagePerRequestWithoutAssets() = runBlocking {
        val requests = mutableListOf<String>()
        val repository = repository {
            requests.add(it)
            when (it) {
                "" -> stable
                "?page=2" -> beta
                else -> error("Unexpected request $it")
            }
        }
        val first = repository.releaseHistory("1.33", true)
        assertEquals(listOf(""), requests)
        assertEquals(true, first.hasNext)
        assertEquals("2026-12-15", first.items.single().publishedDate)
        val second = repository.releaseHistory("1.33", true, 2)
        assertEquals(listOf("", "?page=2"), requests)
        assertEquals(false, second.hasNext)
        assertEquals("1.32-beta", second.items.single().version)
        assertEquals(0, repository.releaseHistory("1.33", false, 2).items.size)
        assertEquals(0, repository.releaseHistory("1.31", true).items.size)
    }

    @Test
    fun betaChannelSkipsMissingApkInVersionOrder() = runBlocking {
        val requests = mutableListOf<String>()
        val repository = repository {
            requests.add(it)
            when (it) {
                "" -> beta + stable.substringBefore("<a rel=")
                "/expanded_assets/v1.33" -> assets.substringAfter("</a>")
                "/expanded_assets/v1.32" -> assets.replace("1.33", "1.32")
                else -> error(it)
            }
        }
        assertEquals("1.32-beta", repository.latestRelease("1.31", true)?.version)
        assertEquals(listOf("", "/expanded_assets/v1.33", "/expanded_assets/v1.32"), requests)
    }

    @Test
    fun stableSkipsBetaAndDoesNotRetryMissingApk() = runBlocking {
        val requests = mutableListOf<String>()
        val repository = repository {
            requests.add(it)
            when (it) {
                "/latest" -> stable
                "/expanded_assets/v1.33" -> assets.substringAfter("</a>")
                "" -> stable.substringBefore("<a rel=") + beta +
                    stable.substringBefore("<a rel=").replace("1.33", "1.31")
                "/expanded_assets/v1.31" -> assets.replace("1.33", "1.31")
                else -> error(it)
            }
        }
        assertEquals("1.31", repository.latestRelease("1.30", false)?.version)
        assertEquals(listOf("/latest", "/expanded_assets/v1.33", "", "/expanded_assets/v1.31"), requests)
    }

    @Test
    fun betaCheckOnlyLoadsFirstPageAndSelectedAssets() = runBlocking {
        val requests = mutableListOf<String>()
        val repository = repository {
            requests.add(it)
            if (it == "") stable else assets
        }
        assertEquals("1.33", repository.latestRelease("1.31", true)?.version)
        assertEquals(listOf("", "/expanded_assets/v1.33"), requests)
    }

    @Test
    fun malformedHtmlUsesFallbackOnlyForUpdates() {
        every { flags.getString(FeatureFlags.updateFallbackVersion) } returns "2.0"
        every { flags.getString(FeatureFlags.updateFallbackApkUrl) } returns "https://example.com/app.apk"
        val repository = repository { "<html>Unavailable</html>" }
        assertEquals("2.0", runBlocking { repository.latestRelease("1.0", false) }?.version)
        assertThrows(ReleasesUnavailableException::class.java) {
            runBlocking { repository.releaseHistory("1.0", true) }
        }
        assertThrows(IllegalArgumentException::class.java) { parser.apk("<html/>", "v1.33") }
        assertNull(parser.apk(assets.replace(".apk", ".txt"), "v1.33"))
    }

    @Test
    fun betaFallbackFlagsApplyOnlyForBetaChannelAndBeatOlderGithubRelease() = runBlocking {
        every { flags.getString(FeatureFlags.updateFallbackBetaVersion) } returns "2.1"
        every { flags.getString(FeatureFlags.updateFallbackBetaApkUrl) } returns "https://example.com/beta-2.1.apk"
        every { flags.getString(FeatureFlags.updateFallbackBetaChangelog) } returns "Beta notes"
        val repository = repository { if (it == "/latest" || it == "") stable else assets }

        val stableChannel = repository.latestRelease("1.30", includePrerelease = false)
        assertEquals("1.33", stableChannel?.version)
        assertEquals(false, stableChannel?.isPrerelease)

        val betaChannel = repository.latestRelease("2.0", includePrerelease = true)
        assertEquals("2.1-beta", betaChannel?.version)
        assertEquals("https://example.com/beta-2.1.apk", betaChannel?.apkUrl)
        assertEquals("Beta notes", betaChannel?.changelog)
        assertEquals(true, betaChannel?.isPrerelease)
    }

    @Test
    fun stableGithubReleaseBeatsSameVersionVarioqubBeta() = runBlocking {
        every { flags.getString(FeatureFlags.updateFallbackBetaVersion) } returns "1.33"
        every { flags.getString(FeatureFlags.updateFallbackBetaApkUrl) } returns "https://example.com/beta-1.33.apk"
        val repository = repository { if (it == "") stable else assets }

        val release = repository.latestRelease("1.30", includePrerelease = true)
        assertEquals("1.33", release?.version)
        assertEquals(false, release?.isPrerelease)
    }

    @Test
    fun legacyBetaTagAndParagraphs() {
        val html = beta.replace("v1.32", "b1.25.2.3").replace(Regex("<ul>.*</ul>"), "<p>A &amp; B</p><p>C</p>")
        val notes = requireNotNull(parser.latest(html).toReleaseNotes())
        assertEquals("1.25.2.3-beta", notes.version)
        assertEquals("A & B\nC", notes.changelog)
    }

    @Test
    fun cancellationPropagates() {
        val repository = repository { throw CancellationException() }
        assertThrows(CancellationException::class.java) { runBlocking { repository.latestRelease("1.0", false) } }
    }

    private val apiRelease = """
        {"tag_name":"v1.33","body":"API notes","published_at":"2026-12-15T15:41:33Z",
         "id":123,"assets":[{"browser_download_url":"https://github.com/Helandy/YummyTV/releases/download/v1.33/app.apk"}]}
    """.trimIndent()

    @Test
    fun apiUsesEmbeddedApkAndLinkHeader() = runBlocking {
        val requests = mutableListOf<String>()
        val repository = fromEngine(
            MockEngine { request ->
                assertEquals("api.github.com", request.url.host)
                val path = request.url.fullPath.removePrefix("/repos/Helandy/YummyTV/releases")
                requests.add(path)
                when (path) {
                    "/latest" -> respond(apiRelease)
                    "?per_page=10&page=1" -> respond(
                        "[$apiRelease]",
                        headers = headersOf("Link", "<https://api.github.com/releases?page=2>; rel=\"next\""),
                    )
                    "?per_page=10&page=2" -> respond("[]")
                    else -> error(path)
                }
            },
        )
        assertEquals("API notes", repository.latestRelease("1.32", false)?.changelog)
        assertEquals("1.33", repository.latestRelease("1.32", true)?.version)
        assertEquals(true, repository.releaseHistory("1.33", true).hasNext)
        assertEquals(false, repository.releaseHistory("1.33", true, 2).hasNext)
        assertEquals(4, requests.size)
    }

    @Test
    fun exhaustedApiSwitchesToSameHtmlPageAndWaitsForReset() = runBlocking {
        val requests = mutableListOf<String>()
        val repository = fromEngine(
            MockEngine { request ->
                requests.add(request.url.fullPath)
                if (request.url.host == "api.github.com") {
                    respond("{}", HttpStatusCode.Forbidden, headersOf("X-RateLimit-Remaining", "0"))
                } else {
                    respond(beta)
                }
            },
        )
        repeat(2) {
            assertEquals("1.32-beta", repository.releaseHistory("1.33", true, 2).items.single().version)
        }
        assertEquals(
            listOf(
                "/repos/Helandy/YummyTV/releases?per_page=10&page=2",
                "/Helandy/YummyTV/releases?page=2",
                "/Helandy/YummyTV/releases?page=2",
            ),
            requests,
        )
    }

    @Test
    fun secondaryLimitUsesHtml() = runBlocking {
        val repository = fromEngine(
            MockEngine { request ->
                if (request.url.host == "api.github.com") {
                    respond("You have exceeded a secondary rate limit", HttpStatusCode.Forbidden)
                } else {
                    respond(stable)
                }
            },
        )
        assertEquals("1.33", repository.releaseHistory("1.33", false).items.single().version)
    }

    @Test
    fun unrelatedForbiddenDoesNotUseHtml() {
        val repository = fromEngine(
            MockEngine { request ->
                assertEquals("api.github.com", request.url.host)
                respond("Access denied", HttpStatusCode.Forbidden)
            },
        )
        assertThrows(ReleasesUnavailableException::class.java) {
            runBlocking { repository.releaseHistory("1.33", true) }
        }
    }

    private fun fixture(name: String) = requireNotNull(javaClass.getResource("/github/$name.html")).readText()

    private fun repository(html: (String) -> String): GitHubUpdateRepository = fromEngine(
        MockEngine { request ->
            if (request.url.host == "api.github.com") {
                respond("{}", HttpStatusCode.TooManyRequests)
            } else {
                assertEquals("github.com", request.url.host)
                respond(html(request.url.fullPath.removePrefix("/Helandy/YummyTV/releases")))
            }
        },
    )

    private fun fromEngine(engine: MockEngine): GitHubUpdateRepository {
        val source = GitHubReleaseSource(HttpClient(engine), parser, Json { ignoreUnknownKeys = true })
        return GitHubUpdateRepository(source, flags)
    }
}
