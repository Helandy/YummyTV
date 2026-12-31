package su.afk.yummy.tv.source.collaps.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.source.collaps.data.network.CollapsApi
import su.afk.yummy.tv.source.collaps.data.utils.COLLAPS_DASH_DATA_URI_PREFIX
import su.afk.yummy.tv.source.collaps.data.utils.COLLAPS_HLS_DATA_URI_PREFIX
import su.afk.yummy.tv.source.collaps.data.utils.CollapsCodecSupport
import su.afk.yummy.tv.source.collaps.domain.model.CollapsStreamsResult
import su.afk.yummy.tv.source.collaps.domain.model.CollapsTarget

class CollapsRepositoryImplTest {

    private val seriesHtml = """
        <script>
        makePlayer({
          playlist: {
            seasons: [
              {"season":1,"blocked":false,"episodes":[
                {"episode":"1","dash":"https://cdn/vp9.mpd","dasha":"https://cdn/av1.mpd","hls":"https://cdn/master.m3u8","audio":{"names":["StudioBand","KANSAI"]},"cc":[{"url":"https://cdn/ru.vtt","name":"Русские"}]}
              ]}
            ]
          }
        });
        </script>
    """.trimIndent()

    private val sampleMpd = """
        <MPD><BaseURL>https://cdn/</BaseURL><Period id="0">
          <AdaptationSet id="0" contentType="audio"><Representation id="0"/></AdaptationSet>
          <AdaptationSet id="1" contentType="audio"><Representation id="1"/></AdaptationSet>
          <AdaptationSet id="2" contentType="video">
            <Representation height="720" id="2"/>
            <Representation height="1080" id="3"/>
          </AdaptationSet>
        </Period></MPD>
    """.trimIndent()

    private val sampleM3u8 = """
        #EXTM3U
        #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio0",NAME="rus0",DEFAULT=YES,AUTOSELECT=YES,URI="https://cdn/a1.m3u8"
        #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio0",NAME="rus1",DEFAULT=NO,AUTOSELECT=NO,URI="https://cdn/a2.m3u8"
        #EXT-X-STREAM-INF:BANDWIDTH=1000,RESOLUTION=1280x720,AUDIO="audio0"
        https://cdn/v720.m3u8
    """.trimIndent()

    @Test
    fun repeatedPlaybackRequestsFreshEmbed() = runTest {
        var requests = 0
        val client = HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath.startsWith("/embed/")) {
                    requests++
                    respond(seriesHtml, HttpStatusCode.OK)
                } else {
                    respond(sampleMpd, HttpStatusCode.OK)
                }
            },
        )
        val repo = CollapsRepositoryImpl(
            api = CollapsApi(client),
            codecSupport = fakeCodecs(vp9 = true, av1 = false),
            userAgents = fakeUserAgents(),
        )
        repeat(2) {
            assertTrue(
                repo.resolveStreams(CollapsTarget("imdb", "tt1", 1, "1", "KANSAI")) is CollapsStreamsResult.Success,
            )
        }
        assertEquals(2, requests)
    }

    @Test
    fun `prefers HLS when available and passes subtitles and user agent`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                when (request.url.toString()) {
                    "https://api.luxembd.ws/embed/imdb/tt1" -> respond(seriesHtml, HttpStatusCode.OK)
                    "https://cdn/master.m3u8" -> respond(sampleM3u8, HttpStatusCode.OK)
                    else -> respond("not found", HttpStatusCode.NotFound)
                }
            },
        )
        val repo = CollapsRepositoryImpl(
            api = CollapsApi(client),
            codecSupport = fakeCodecs(vp9 = true, av1 = false),
            userAgents = fakeUserAgents(),
        )

        val res = repo.resolveStreams(CollapsTarget("imdb", "tt1", 1, "1", "KANSAI"))
        assertTrue(res is CollapsStreamsResult.Success)
        val streams = (res as CollapsStreamsResult.Success).streams
        assertEquals(listOf("720p"), streams.qualities.keys.toList())
        assertTrue(streams.url.startsWith(COLLAPS_HLS_DATA_URI_PREFIX))
        assertEquals(1, streams.subtitles.size)
        assertEquals("https://kinokrad.my", streams.headers["Origin"])
        assertEquals("test-collaps-ua", streams.headers["User-Agent"])
    }

    @Test
    fun `uses DASH VP9 1080p when HLS is absent and passes subtitles and user agent`() = runTest {
        val dashOnlyHtml = seriesHtml.replace(""","hls":"https://cdn/master.m3u8"""", "")
        val client = HttpClient(
            MockEngine { request ->
                when (request.url.toString()) {
                    "https://api.luxembd.ws/embed/imdb/tt1" -> respond(dashOnlyHtml, HttpStatusCode.OK)
                    "https://cdn/vp9.mpd" -> respond(
                        sampleMpd,
                        HttpStatusCode.OK,
                        headersOf(HttpHeaders.ContentType, "application/dash+xml"),
                    )
                    else -> respond("not found", HttpStatusCode.NotFound)
                }
            },
        )
        val repo = CollapsRepositoryImpl(
            api = CollapsApi(client),
            codecSupport = fakeCodecs(vp9 = true, av1 = false),
            userAgents = fakeUserAgents(),
        )

        val res = repo.resolveStreams(CollapsTarget("imdb", "tt1", 1, "1", "KANSAI"))
        assertTrue(res is CollapsStreamsResult.Success)
        val streams = (res as CollapsStreamsResult.Success).streams
        assertEquals(listOf("720p", "1080p"), streams.qualities.keys.toList())
        assertTrue(streams.url.startsWith(COLLAPS_DASH_DATA_URI_PREFIX))
        assertEquals(1, streams.subtitles.size)
        assertEquals("https://kinokrad.my", streams.headers["Origin"])
        assertEquals("test-collaps-ua", streams.headers["User-Agent"])
    }

    @Test
    fun `falls back to HLS 720p when DASH fails or unsupported`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                when (request.url.toString()) {
                    "https://api.luxembd.ws/embed/imdb/tt1" -> respond(seriesHtml, HttpStatusCode.OK)
                    "https://cdn/vp9.mpd" -> respond("error", HttpStatusCode.InternalServerError)
                    "https://cdn/master.m3u8" -> respond(sampleM3u8, HttpStatusCode.OK)
                    else -> respond("not found", HttpStatusCode.NotFound)
                }
            },
        )
        val repo = CollapsRepositoryImpl(
            api = CollapsApi(client),
            codecSupport = fakeCodecs(vp9 = true, av1 = false),
            userAgents = fakeUserAgents(),
        )

        val res = repo.resolveStreams(CollapsTarget("imdb", "tt1", 1, "1", "StudioBand"))
        assertTrue(res is CollapsStreamsResult.Success)
        val streams = (res as CollapsStreamsResult.Success).streams
        assertEquals(listOf("720p"), streams.qualities.keys.toList())
        assertTrue(streams.url.startsWith(COLLAPS_HLS_DATA_URI_PREFIX))
        assertEquals("test-collaps-ua", streams.headers["User-Agent"])
    }

    private fun fakeCodecs(
        vp9: Boolean,
        av1: Boolean,
    ) = object : CollapsCodecSupport {
        override fun supportsVp9() = vp9
        override fun supportsAv1() = av1
    }

    private fun fakeUserAgents() = object : BrowserUserAgentProvider {
        override val userAgent: String = "test-collaps-ua"
    }
}
