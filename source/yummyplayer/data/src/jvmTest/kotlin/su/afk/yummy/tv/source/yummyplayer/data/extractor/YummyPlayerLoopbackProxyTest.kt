package su.afk.yummy.tv.source.yummyplayer.data.extractor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.feature.player.extractor.testing.FakePlayerHttpClient
import su.afk.yummy.tv.feature.player.extractor.testing.httpResponse
import java.net.InetSocketAddress
import java.net.Socket

class YummyPlayerLoopbackProxyTest : BaseUnitTest() {

    private val http = FakePlayerHttpClient()
    private val proxy = YummyPlayerLoopbackProxy(http) { "test-agent" }

    @After
    fun tearDown() {
        proxy.release()
    }

    private fun registerSampleSession(
        id: String = "sess1",
        bases: List<String> = listOf("https://cdn1.example/data", "https://cdn2.example/data"),
        aesKey: ByteArray = YummyPlayerTestData.sampleKeyPair().second,
    ): Int = proxy.registerSession(
        YummyPlayerLoopbackProxy.Session(
            id = id,
            manifestRelPath = "468/1/manifest/abc/manifest.mpd",
            episodePrefix = "468/1/",
            manifestXml = YummyPlayerTestData.SAMPLE_MPD,
            bases = bases,
            aesKey = aesKey,
        ),
    )

    @Test
    fun `manifest GET, HEAD, and height query parameter work properly`() {
        val port = registerSampleSession()
        val url = "http://127.0.0.1:$port/s/sess1/468/1/manifest/abc/manifest.mpd"

        val head = YummyPlayerTestData.localRequest(url, method = "HEAD")
        assertEquals(200, head.code)
        assertEquals(0, head.body.size)
        assertEquals("application/dash+xml", head.headers["Content-Type"]?.first())

        val filtered = YummyPlayerTestData.localRequest("$url?h=480")
        assertEquals(200, filtered.code)
        val xml = filtered.body.toString(Charsets.UTF_8)
        assertTrue(xml.contains("""height="480""""))
        assertFalse(xml.contains("""height="1080""""))
    }

    @Test
    fun `segment failover switches preferred CDN base and serves byte ranges`() {
        val (_, aesKey) = YummyPlayerTestData.sampleKeyPair()
        val plain = "0123456789abcdefghijklmnopqrstuvwxyz".toByteArray(Charsets.UTF_8)
        val wrapped = YummyPlayerTestData.wrapBmp(YummyPlayerTestData.encryptSegment(plain, aesKey))

        http.get("cdn1.example/data/468/1/enc/video/v720/00001.bmp", httpResponse(503, "down"))
        http.get("cdn2.example/data/468/1/enc/video/v720/00001.bmp", YummyPlayerTestData.binaryResponse(wrapped))
        http.get("cdn1.example/data/468/1/enc/video/v720/00002.bmp", httpResponse(503, "down"))
        http.get("cdn2.example/data/468/1/enc/video/v720/00002.bmp", YummyPlayerTestData.binaryResponse(wrapped))

        val port = registerSampleSession(aesKey = aesKey)
        val seg1Url = "http://127.0.0.1:$port/s/sess1/468/1/enc/video/v720/00001.m4s"
        val seg2Url = "http://127.0.0.1:$port/s/sess1/468/1/enc/video/v720/00002.m4s"

        // First segment falls back from cdn1 to cdn2
        val first = YummyPlayerTestData.localRequest(seg1Url)
        assertEquals(200, first.code)
        assertArrayEquals(plain, first.body)
        assertEquals(1, http.callsTo("GET", "cdn1.example").size)
        assertEquals(1, http.callsTo("GET", "cdn2.example").size)

        // Second segment hits cdn2 directly without retrying failed cdn1
        val second = YummyPlayerTestData.localRequest(seg2Url)
        assertEquals(200, second.code)
        assertArrayEquals(plain, second.body)
        assertEquals(1, http.callsTo("GET", "cdn1.example").size)
        assertEquals(2, http.callsTo("GET", "cdn2.example").size)

        // Byte range requests: explicit range, open-ended, suffix, and invalid 416
        val partial = YummyPlayerTestData.localRequest(seg1Url, headers = mapOf("Range" to "bytes=0-9"))
        assertEquals(206, partial.code)
        assertEquals("0123456789", partial.body.toString(Charsets.UTF_8))

        val openEnd = YummyPlayerTestData.localRequest(seg1Url, headers = mapOf("Range" to "bytes=30-"))
        assertEquals(206, openEnd.code)
        assertEquals("uvwxyz", openEnd.body.toString(Charsets.UTF_8))

        val suffix = YummyPlayerTestData.localRequest(seg1Url, headers = mapOf("Range" to "bytes=-4"))
        assertEquals(206, suffix.code)
        assertEquals("wxyz", suffix.body.toString(Charsets.UTF_8))

        val outOfBounds = YummyPlayerTestData.localRequest(seg1Url, headers = mapOf("Range" to "bytes=999-"))
        assertEquals(416, outOfBounds.code)
    }

    @Test
    fun `unencrypted subtitle path is passed through without bmp rewrite or decryption`() {
        val assContent = "[Script Info]\nTitle: Hunter\n".toByteArray(Charsets.UTF_8)
        http.get("cdn1.example/data/468/1/subtitles/dialogue.ass", YummyPlayerTestData.binaryResponse(assContent))

        val port = registerSampleSession()
        val resp = YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/sess1/468/1/subtitles/dialogue.ass")

        assertEquals(200, resp.code)
        assertEquals("text/plain; charset=utf-8", resp.headers["Content-Type"]?.first())
        assertArrayEquals(assContent, resp.body)
    }

    @Test
    fun `proxy rejects unsupported methods, traversal paths, out-of-scope prefixes, unknown sessions, and dead CDNs`() {
        val port = registerSampleSession()

        assertEquals(
            405,
            YummyPlayerTestData.localRequest(
                "http://127.0.0.1:$port/s/sess1/468/1/manifest/abc/manifest.mpd",
                method = "POST",
            ).code,
        )
        assertEquals(
            404,
            YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/unknown/468/1/manifest/abc/manifest.mpd").code,
        )
        assertEquals(404, YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/sess1/468/1/%2e%2e/secret").code)
        assertEquals(
            403,
            YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/sess1/999/1/enc/video/init.m4s").code,
        )

        http.get("cdn1.example/data/468/1/enc/video/missing.bmp", httpResponse(500, "err"))
        http.get("cdn2.example/data/468/1/enc/video/missing.bmp", httpResponse(502, "err"))
        assertEquals(
            502,
            YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/sess1/468/1/enc/video/missing.m4s").code,
        )
    }

    @Test
    fun `abrupt client disconnect does not crash proxy or leak active sockets`() {
        val port = registerSampleSession()

        // Open socket, send partial request line, abruptly close
        Socket().use { raw ->
            raw.connect(InetSocketAddress("127.0.0.1", port), 2_000)
            raw.getOutputStream().write("GET /s/sess1/468/1/manifest/abc/manifest.mpd".toByteArray())
            raw.getOutputStream().flush()
        }

        // Subsequent normal request still works cleanly
        val resp = YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/sess1/468/1/manifest/abc/manifest.mpd")
        assertEquals(200, resp.code)
    }

    @Test
    fun `release closes server socket, forcibly closes open idle clients, and clears sessions`() {
        val port = registerSampleSession()
        assertTrue(proxy.isRunning)
        assertEquals(1, proxy.sessionCount)

        // Hold an idle client socket open (blocked on server reading request line)
        val idleClient = Socket()
        idleClient.connect(InetSocketAddress("127.0.0.1", port), 2_000)
        idleClient.soTimeout = 2_000

        // Wait briefly for accept loop to register the client
        val deadline = System.currentTimeMillis() + 2_000
        while (proxy.activeClientCount == 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10)
        }
        assertEquals(1, proxy.activeClientCount)

        assertTrue(proxy.release())
        assertFalse(proxy.isRunning)
        assertEquals(0, proxy.sessionCount)
        assertEquals(0, proxy.activeClientCount)
        assertFalse(proxy.release())

        // Idle client must see EOF / closed socket immediately instead of hanging 30s
        val readResult = runCatching { idleClient.getInputStream().read() }.getOrElse { -1 }
        assertEquals(-1, readResult)
        idleClient.close()
    }

    @Test
    fun `concurrent segment requests complete accurately and LRU evicts oldest session`() = runBlocking {
        val (_, aesKey) = YummyPlayerTestData.sampleKeyPair()
        val payloads = (1..6).associateWith { idx -> "segment-payload-$idx".toByteArray(Charsets.UTF_8) }
        payloads.forEach { (idx, bytes) ->
            val wrapped = YummyPlayerTestData.wrapBmp(YummyPlayerTestData.encryptSegment(bytes, aesKey, ivSeed = idx))
            http.get("cdn1.example/data/468/1/enc/video/0000$idx.bmp", YummyPlayerTestData.binaryResponse(wrapped))
        }

        val port = registerSampleSession(id = "s1", aesKey = aesKey)
        val results = (1..6).map { idx ->
            async(Dispatchers.IO) {
                idx to YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/s1/468/1/enc/video/0000$idx.m4s")
            }
        }.awaitAll()

        results.forEach { (idx, resp) ->
            assertEquals(200, resp.code)
            assertArrayEquals(payloads[idx], resp.body)
        }

        // Register 4 more sessions -> LRU holds max 4, so s1 gets evicted
        listOf("s2", "s3", "s4", "s5").forEach { registerSampleSession(id = it, aesKey = aesKey) }
        assertEquals(4, proxy.sessionCount)
        assertEquals(
            404,
            YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/s1/468/1/manifest/abc/manifest.mpd").code,
        )
        assertEquals(
            200,
            YummyPlayerTestData.localRequest("http://127.0.0.1:$port/s/s5/468/1/manifest/abc/manifest.mpd").code,
        )
    }
}
