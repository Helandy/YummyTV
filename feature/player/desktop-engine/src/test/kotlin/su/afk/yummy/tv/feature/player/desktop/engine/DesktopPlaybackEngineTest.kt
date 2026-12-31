package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopPlaybackEngineTest {
    @Test
    fun headerValidationAndProxyNeed() {
        assertFalse(VlcHttpHeaderProxy.needsProxy(emptyMap()))
        assertFalse(VlcHttpHeaderProxy.needsProxy(mapOf("Referer" to "https://a.test", "User-Agent" to "UA")))
        assertTrue(VlcHttpHeaderProxy.needsProxy(mapOf("Cookie" to "sid=1", "Referer" to "https://a.test")))
        assertTrue(VlcHttpHeaderProxy.needsProxy(mapOf("Origin" to "https://a.test")))
        assertFailsWith<IllegalArgumentException> {
            VlcHttpHeaderProxy.validateHeaders(mapOf("Cookie" to "a\r\nX: b"))
        }
        assertFailsWith<IllegalArgumentException> {
            VlcHttpHeaderProxy.validateHeaders(mapOf("Bad: Key" to "a"))
        }
    }

    @Test
    fun mediaProtocols() {
        assertFailsWith<IllegalArgumentException> { mediaUri("edl://foo") }
        assertEquals("file:///a%20b", mediaUri("file:///a%20b"))
        assertEquals("file:///a%20b%23c", mediaUri("file:/a%20b%23c"))
        assertEquals("file:///C:/movie.mp4", mediaUri("file:/C:/movie.mp4"))
        assertEquals("file://server/share/movie.mp4", mediaUri("file://server/share/movie.mp4"))
        assertFailsWith<IllegalArgumentException> { mediaUri("file:relative.mp4") }
    }

    @Test
    fun missingLibrary() = runBlocking {
        DesktopPlaybackEngine({ throw UnsatisfiedLinkError("libvlc") }, headless = true).use { engine ->
            engine.open("https://example.org/a")
            assertEquals("libvlc", withTimeout(3000) { engine.state.first { it.error != null } }.error)
        }
    }

    @Test
    fun locatorPrefersBundledOverEnvAndSystem() {
        val bundledRoot = File("/app/res/vlc")
        val envRoot = File("/custom/vlc")
        val existingDirs = setOf(
            bundledRoot,
            File(bundledRoot, "lib"),
            File(bundledRoot, "plugins"),
            envRoot,
            File(envRoot, "lib"),
        )
        val existingFiles = setOf(
            File(bundledRoot, "lib/libvlc.dylib"),
            File(bundledRoot, "lib/libvlccore.dylib"),
            File(envRoot, "lib/libvlc.dylib"),
        )
        val found = VlcLibraryLocator.resolveInstallation(
            resourcesDir = "/app/res",
            envPath = "/custom/vlc",
            isMac = true,
            isWindows = false,
            isDir = { it in existingDirs },
            isFile = { it in existingFiles },
        )
        assertNotNull(found)
        assertEquals(File(bundledRoot, "lib"), found.libDir)
        assertEquals(File(bundledRoot, "plugins"), found.pluginsDir)
        assertEquals(File(bundledRoot, "lib/libvlccore.dylib"), found.coreLib)
    }

    @Test
    fun frameBufferClampsOversizedDimensionsProportionally() {
        assertEquals(1920 to 1080, VlcVideoFrameBuffer.clampDimensions(1920, 1080, 1920, 1080))
        assertEquals(1280 to 720, VlcVideoFrameBuffer.clampDimensions(1280, 720, 1920, 1080))
        assertEquals(1920 to 1080, VlcVideoFrameBuffer.clampDimensions(3840, 2160, 1920, 1080))
    }

    @Test
    fun headerProxyForwardsHeadersRangeAndRewritesHls() {
        val received = mutableMapOf<String, String?>()
        val upstream = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/video/master.m3u8") { ex ->
                received["cookie"] = ex.requestHeaders.getFirst("Cookie")
                received["origin"] = ex.requestHeaders.getFirst("Origin")
                val body = """
                    #EXTM3U
                    #EXT-X-KEY:METHOD=AES-128,URI="key.bin"
                    #EXTINF:4.0,
                    seg0.ts
                """.trimIndent().toByteArray(StandardCharsets.UTF_8)
                ex.responseHeaders.set("Content-Type", "application/vnd.apple.mpegurl")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            createContext("/video/seg0.ts") { ex ->
                received["range"] = ex.requestHeaders.getFirst("Range")
                val payload = "0123456789".toByteArray(StandardCharsets.UTF_8)
                ex.responseHeaders.set("Content-Type", "video/mp2t")
                ex.responseHeaders.set("Content-Range", "bytes 0-3/10")
                ex.sendResponseHeaders(206, 4)
                ex.responseBody.use { it.write(payload, 0, 4) }
            }
            start()
        }
        try {
            VlcHttpHeaderProxy().use { proxy ->
                val client = HttpClient.newHttpClient()
                val upstreamUrl = "http://127.0.0.1:${upstream.address.port}/video/master.m3u8"
                val proxied = proxy.register(
                    upstreamUrl,
                    mapOf("Cookie" to "session=abc", "Origin" to "https://player.example"),
                )

                // Без валидного токена прокси отвечает 403.
                val forbidden = client.send(
                    HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:${proxy.port}/stream?t=bad&u=abc"),
                    ).GET().build(),
                    HttpResponse.BodyHandlers.discarding(),
                )
                assertEquals(403, forbidden.statusCode())

                // Плейлист переписывает ссылки сегментов и ключей через прокси.
                val playlistResp = client.send(
                    HttpRequest.newBuilder(URI.create(proxied)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                assertEquals(200, playlistResp.statusCode())
                assertEquals("session=abc", received["cookie"])
                assertEquals("https://player.example", received["origin"])
                val lines = playlistResp.body().lines()
                val segUrl = lines.last()
                assertTrue(segUrl.startsWith("http://127.0.0.1:${proxy.port}/stream?t="), segUrl)
                assertTrue(
                    lines.any {
                        it.contains("""URI="http://127.0.0.1:${proxy.port}/stream?t=""")
                    },
                    playlistResp.body(),
                )

                // Запрос сегмента пробрасывает Range и возвращает 206.
                val segResp = client.send(
                    HttpRequest.newBuilder(URI.create(segUrl)).header("Range", "bytes=0-3").GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
                assertEquals(206, segResp.statusCode())
                assertEquals("bytes=0-3", received["range"])
                assertEquals("0123", segResp.body())
            }
        } finally {
            upstream.stop(0)
        }
    }

    @Test
    fun vlcPlayback() {
        val input = System.getenv("YUMMY_VLC_TEST_URI") ?: return
        val url = if (input.startsWith("https://dreamerscast.com/home/release/")) {
            runBlocking {
                su.afk.yummy.tv.core.network.platformClient().use { client ->
                    checkNotNull(su.afk.yummy.tv.source.dreamerscast.DreamerscastResolver(client).resolve(input, 1))
                }
            }
        } else {
            input
        }
        DesktopPlaybackEngine(VlcLibraryLocator::load, headless = true).use { engine ->
            engine.open(url)
            val state = runBlocking {
                withTimeout(20000) { engine.state.first { it.positionSeconds > 0 || it.error != null } }
            }
            assertTrue(state.ready && state.playing, state.toString())
        }
    }
}
