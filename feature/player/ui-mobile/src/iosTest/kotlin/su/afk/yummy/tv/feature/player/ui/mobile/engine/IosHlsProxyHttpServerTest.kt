package su.afk.yummy.tv.feature.player.ui.mobile.engine

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosHlsProxyHttpServerTest {
    private lateinit var server: IosHlsProxyHttpServer

    @BeforeTest
    fun setUp() {
        server = IosHlsProxyHttpServer(
            baseHeaders = mapOf("origin" to "https://example.org"),
            isAlloha = true,
        )
        server.start()
    }

    @AfterTest
    fun tearDown() {
        server.stop()
    }

    @Test
    fun rewritesRelativeAndAttributeUrisToLoopbackProxy() {
        val playlist = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-MAP:URI="init.mp4"
            #EXT-X-KEY:METHOD=AES-128,URI="/keys/k1.key"
            #EXTINF:6.0,
            seg_00001.ts?token=abc
            #EXTINF:6.0,
            https://cdn.example.net/v1/seg_00002.m4s
            #EXT-X-ENDLIST
        """.trimIndent()

        val rewritten = server.rewritePlaylist(
            playlistText = playlist,
            baseUrl = "https://cdn.example.net/streams/1080/index.m3u8",
        )

        val prefix = "http://127.0.0.1:${server.port}/hls/"
        assertTrue(rewritten.contains("""#EXT-X-MAP:URI="${prefix}item.mp4?u="""), rewritten)
        assertTrue(rewritten.contains("""#EXT-X-KEY:METHOD=AES-128,URI="${prefix}item.key?u="""), rewritten)
        assertTrue(rewritten.contains("${prefix}item.ts?u="), rewritten)
        assertTrue(rewritten.contains("${prefix}item.m4s?u="), rewritten)
        assertFalse(rewritten.contains("seg_00001.ts?token=abc"), rewritten)
    }
}
