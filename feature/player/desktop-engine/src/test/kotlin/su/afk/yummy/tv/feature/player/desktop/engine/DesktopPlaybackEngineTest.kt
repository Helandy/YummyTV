package su.afk.yummy.tv.feature.player.desktop.engine

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DesktopPlaybackEngineTest {
    @Test
    fun headers() {
        assertEquals(
            "Referer: https://test/a\\,b,Cookie: a=b", headerList(
                mapOf("Referer" to "https://test/a,b", "Cookie" to "a=b")
            )
        )
        assertFailsWith<IllegalArgumentException> { headerList(mapOf("Cookie" to "a\r\nX: b")) }
        assertFailsWith<IllegalArgumentException> { headerList(mapOf("Bad: Key" to "a")) }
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
        DesktopPlaybackEngine({ throw UnsatisfiedLinkError() }).use { engine ->
            engine.open("https://example.org/a")
            assertEquals("libmpv", withTimeout(3000) { engine.state.first { it.error != null } }.error)
            engine.close()
        }
    }

    @Test
    fun vlcPlayback() {
        val input = System.getenv("YUMMY_VLC_TEST_URI") ?: return
        val url = if (input.startsWith("https://dreamerscast.com/home/release/")) runBlocking {
            su.afk.yummy.tv.core.network.platformClient().use { client ->
                checkNotNull(su.afk.yummy.tv.source.dreamerscast.DreamerscastResolver(client).resolve(input, 1))
            }
        } else input
        DesktopPlaybackEngine({ throw UnsatisfiedLinkError() }, fallback = true, headless = true).use { engine ->
            engine.open(url)
            val state = runBlocking {
                withTimeout(20000) { engine.state.first { it.positionSeconds > 0 || it.error != null } }
            }
            assertTrue(state.ready && state.playing, state.toString())
        }
    }

    @Test
    fun nativePlayback() {
        val url = System.getenv("YUMMY_MPV_TEST_URI") ?: return
        DesktopPlaybackEngine({ Mpv.load() }, headless = true).use { engine ->
            engine.open(url)
            val state = runBlocking {
                withTimeout(20000) { engine.state.first { it.positionSeconds > 0 || it.error != null } }
            }
            assertTrue(state.ready && state.playing, state.toString())
        }
    }
}
