package su.afk.yummy.tv.source.yummyplayer.data.extractor

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.PlayerStreamUnavailableCause
import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpResponse
import su.afk.yummy.tv.feature.player.extractor.testing.FakePlayerHttpClient
import su.afk.yummy.tv.feature.player.extractor.testing.httpResponse
import su.afk.yummy.tv.feature.player.extractor.testing.streamRequest

class YummyPlayerExtractorTest : BaseUnitTest() {

    private val http = FakePlayerHttpClient()
    private val analytics: AnalyticsTracker = mockk(relaxed = true)
    private val userAgents: BrowserUserAgentProvider = mockk()
    private var activeExtractor: YummyPlayerExtractor? = null

    @Before
    fun setUp() {
        every { userAgents.userAgent } returns "test-agent"
    }

    @After
    fun tearDown() {
        activeExtractor?.releaseSession()
        activeExtractor = null
    }

    private fun extractor(): YummyPlayerExtractor =
        YummyPlayerExtractor(http, analytics, userAgents).also { activeExtractor = it }

    @Test
    fun `supports recognizes yummyplayer, test subdomain, and protocol-relative URLs`() {
        val ext = extractor()
        assertTrue(ext.supports("https://yummyplayer.me/player/468/1?default_audio=44"))
        assertTrue(ext.supports("https://test.yummyplayer.me/player/468/1.5"))
        assertTrue(ext.supports("//yummyplayer.me/player/468/1"))
        assertFalse(ext.supports("https://kodik.info/seria/123"))
    }

    @Test
    fun `extract resolves manifest, forwards cookies and token, filters audio, and decrypts segments`() =
        runTest {
            val (keyBase64, aesKey) = YummyPlayerTestData.sampleKeyPair()
            val plainSegment = "ftypiso5-video-init-bytes-1234567890".toByteArray(Charsets.UTF_8)
            val bmpEncryptedSegment = YummyPlayerTestData.wrapBmp(
                YummyPlayerTestData.encryptSegment(plainSegment, aesKey),
            )

            http.get(
                "yummyplayer.me/player/468/1",
                PlayerHttpResponse(
                    statusCode = 200,
                    body = """<html><head><meta name="yp-token" content="tok.123"></head></html>""",
                    headers = mapOf("Set-Cookie" to listOf("yp_sid=abc; Path=/; HttpOnly")),
                ),
            )
            http.get(
                "yummyplayer.me/api/media/468/episodes/1",
                httpResponse(
                    200,
                    """
                    {
                      "url": "https://cdn2.example/data/468/1/manifest/abc123/manifest.mpd",
                      "bases": ["https://cdn1.example/data", "https://cdn2.example/data"],
                      "k": "$keyBase64",
                      "default_audio": "original",
                      "tracks": [
                        {"id": "cb97", "type": "original", "studio": null},
                        {"id": "a175", "type": "voiceover", "studio": 44}
                      ]
                    }
                    """.trimIndent(),
                ),
            )
            http.get("cdn1.example/data/468/1/manifest/abc123/manifest.bmp", httpResponse(502, "bad gateway"))
            http.get(
                "cdn2.example/data/468/1/manifest/abc123/manifest.bmp",
                YummyPlayerTestData.binaryResponse(YummyPlayerTestData.wrapBmp(YummyPlayerTestData.SAMPLE_MPD.toByteArray())),
            )
            http.get("cdn1.example/data/468/1/enc/video/v720/init.bmp", httpResponse(500, "err"))
            http.get(
                "cdn2.example/data/468/1/enc/video/v720/init.bmp",
                YummyPlayerTestData.binaryResponse(bmpEncryptedSegment),
            )

            val ext = extractor()
            val result = ext.extract(
                streamRequest("https://yummyplayer.me/player/468/1?default_audio=44", autoQualityLabel = "Авто"),
            ) as PlayerStreamResolveResult.Stream

            // Verify token, cookies, Referer, Origin were sent to /api/media/
            val apiCall = http.callsTo("GET", "/api/media/468/episodes/1").single()
            assertEquals("tok.123", apiCall.headers["X-Player-Token"])
            assertEquals("yp_sid=abc", apiCall.headers["Cookie"])
            assertEquals("https://yummyplayer.me", apiCall.headers["Origin"])

            assertEquals(listOf("Авто", "480p", "720p", "1080p"), result.qualities!!.keys.toList())
            assertTrue(result.url.startsWith("http://127.0.0.1:"))

            val mpd720 = YummyPlayerTestData.localRequest(result.qualities!!["720p"]!!).body.toString(Charsets.UTF_8)
            assertTrue(mpd720.contains("""height="720""""))
            assertFalse(mpd720.contains("""height="1080""""))
            assertTrue(mpd720.contains("""value="alias:a175""""))
            assertFalse(mpd720.contains("""value="alias:original""""))

            val basePrefix = result.qualities!!["Авто"]!!.substringBefore("/468/1/manifest/")
            val segResp = YummyPlayerTestData.localRequest("$basePrefix/468/1/enc/video/v720/init.m4s")
            assertEquals(200, segResp.code)
            assertArrayEquals(plainSegment, segResp.body)

            assertTrue(ext.releaseSession())
            assertFalse(ext.releaseSession())
        }

    @Test
    fun `extract supports test subdomain, fractional episode, JSON default_audio fallback, and rotated manifest host`() =
        runTest {
            val (keyBase64, _) = YummyPlayerTestData.sampleKeyPair()
            http.get(
                "test.yummyplayer.me/player/468/12.5",
                httpResponse(200, """<meta content="tok.test" name="yp-token">"""),
            )
            http.get(
                "test.yummyplayer.me/api/media/468/episodes/12.5",
                httpResponse(
                    200,
                    """
                    {
                      "url": "https://rotated-cdn.example/data/468/12.5/manifest/xyz/manifest.mpd",
                      "bases": ["https://cdn1.example/data"],
                      "k": "$keyBase64",
                      "default_audio": "original",
                      "tracks": [{"id": "cb97", "type": "original", "studio": null}]
                    }
                    """.trimIndent(),
                ),
            )
            http.get(
                "cdn1.example/data/468/12.5/manifest/xyz/manifest.bmp",
                YummyPlayerTestData.binaryResponse(YummyPlayerTestData.wrapBmp(YummyPlayerTestData.SAMPLE_MPD.toByteArray())),
            )

            val ext = extractor()
            val result = ext.extract(streamRequest("//test.yummyplayer.me/player/468/12.5")) as PlayerStreamResolveResult.Stream

            val mpd = YummyPlayerTestData.localRequest(result.url).body.toString(Charsets.UTF_8)
            assertTrue(mpd.contains("""value="alias:original""""))
            assertFalse(mpd.contains("""value="alias:a175""""))
        }

    @Test
    fun `extract returns Unavailable when player page or API answers 404`() = runTest {
        http.get("yummyplayer.me/player/468/998", httpResponse(404, "not found"))
        val page404 = extractor().extract(streamRequest("https://yummyplayer.me/player/468/998"))
        assertEquals(
            PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.VideoNotFound),
            page404,
        )

        http.get(
            "yummyplayer.me/player/468/999",
            httpResponse(200, """<meta name="yp-token" content="tok.999">"""),
        )
        http.get("yummyplayer.me/api/media/468/episodes/999", httpResponse(404, """{"detail":"Not found"}"""))
        val ext = extractor()
        val api404 = ext.extract(streamRequest("https://yummyplayer.me/player/468/999"))
        assertEquals(
            PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.VideoNotFound),
            api404,
        )
        assertFalse("proxy must not start on failure", ext.releaseSession())
    }

    @Test
    fun `extract returns Failed without starting proxy on invalid token, 401, bad key, or dead CDNs`() = runTest {
        val ext = extractor()

        // Invalid URL
        assertTrue(ext.extract(streamRequest("https://yummyplayer.me/player/invalid")) is PlayerStreamResolveResult.Failed)

        // Placeholder SSI token
        http.get("yummyplayer.me/player/468/1", httpResponse(200, """<meta name="yp-token" content="<!--#token-->">"""))
        assertTrue(ext.extract(streamRequest("https://yummyplayer.me/player/468/1")) is PlayerStreamResolveResult.Failed)

        // API 401
        http.get("yummyplayer.me/player/468/2", httpResponse(200, """<meta name="yp-token" content="tok.2">"""))
        http.get("yummyplayer.me/api/media/468/episodes/2", httpResponse(401, """{"detail":"Invalid player token"}"""))
        assertTrue(ext.extract(streamRequest("https://yummyplayer.me/player/468/2")) is PlayerStreamResolveResult.Failed)

        // Empty bases
        val (keyBase64, _) = YummyPlayerTestData.sampleKeyPair()
        http.get("yummyplayer.me/player/468/3", httpResponse(200, """<meta name="yp-token" content="tok.3">"""))
        http.get(
            "yummyplayer.me/api/media/468/episodes/3",
            httpResponse(200, """{"url":"https://cdn/data/468/3/manifest/a/manifest.mpd","bases":[],"k":"$keyBase64"}"""),
        )
        assertTrue(ext.extract(streamRequest("https://yummyplayer.me/player/468/3")) is PlayerStreamResolveResult.Failed)

        // All CDN bases fail
        http.get("yummyplayer.me/player/468/4", httpResponse(200, """<meta name="yp-token" content="tok.4">"""))
        http.get(
            "yummyplayer.me/api/media/468/episodes/4",
            httpResponse(
                200,
                """{"url":"https://cdn1/data/468/4/manifest/a/manifest.mpd","bases":["https://cdn1/data"],"k":"$keyBase64"}""",
            ),
        )
        http.get("cdn1/data/468/4/manifest/a/manifest.bmp", httpResponse(503, "down"))
        val deadCdn = ext.extract(streamRequest("https://yummyplayer.me/player/468/4")) as PlayerStreamResolveResult.Failed
        assertTrue(deadCdn.reason.orEmpty().contains("HTTP 503"))

        assertFalse("proxy must never be started on failed resolutions", ext.releaseSession())
    }

    @Test
    fun `extract returns Unavailable when all CDN bases answer 404`() = runTest {
        val (keyBase64, _) = YummyPlayerTestData.sampleKeyPair()
        http.get("yummyplayer.me/player/468/404", httpResponse(200, """<meta name="yp-token" content="tok.404">"""))
        http.get(
            "yummyplayer.me/api/media/468/episodes/404",
            httpResponse(
                200,
                """{"url":"https://cdn1/data/468/404/manifest/a/manifest.mpd","bases":["https://cdn1/data","https://cdn2/data"],"k":"$keyBase64"}""",
            ),
        )
        http.get("cdn1/data/468/404/manifest/a/manifest.bmp", httpResponse(404, "not found"))
        http.get("cdn2/data/468/404/manifest/a/manifest.bmp", httpResponse(404, "not found"))

        val ext = extractor()
        val result = ext.extract(streamRequest("https://yummyplayer.me/player/468/404"))
        assertEquals(
            PlayerStreamResolveResult.Unavailable(cause = PlayerStreamUnavailableCause.VideoNotFound),
            result,
        )
        assertFalse("proxy must not start on 404", ext.releaseSession())
    }
}
