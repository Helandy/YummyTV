package su.afk.yummy.tv.source.aniboom.data.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class AniboomEmbedUtilsTest : BaseUnitTest() {

    private fun fixture(): String =
        requireNotNull(javaClass.getResourceAsStream("/aniboom-embed.html")).readBytes().decodeToString()

    @Test
    fun `hls url is read from a real embed page`() {
        assertEquals(
            "https://poppy.ya-ligh123.site/lk/lk8qW4J5Mmo/master.m3u8",
            parseAniboomHlsUrl(fixture()),
        )
    }

    @Test
    fun `page without parameters or with broken ones has no hls`() {
        assertNull(parseAniboomHlsUrl("<html><body>nothing</body></html>"))
        assertNull(parseAniboomHlsUrl("""<video data-parameters="not json">"""))
        assertNull(parseAniboomHlsUrl("""<video data-parameters="{&quot;id&quot;:&quot;x&quot;}">"""))
    }

    @Test
    fun `non http link is rejected`() {
        val html = """<video data-parameters="{&quot;hls&quot;:""" +
            """&quot;{\&quot;src\&quot;:\&quot;javascript:alert(1)\&quot;}&quot;}">"""

        assertNull(parseAniboomHlsUrl(html))
    }

    @Test
    fun `sourceEndpoint is read from new embed format`() {
        val html = """<video data-parameters="{&quot;id&quot;:&quot;x6ldxRl0MJn&quot;,&quot;sourceEndpoint&quot;:""" +
            """&quot;https:\/\/aniboom.one\/embed\/media\/x6ldxRl0MJn\/sources?_expiration=1&amp;_hash=abc&quot;}">"""

        assertEquals(
            "https://aniboom.one/embed/media/x6ldxRl0MJn/sources?_expiration=1&_hash=abc",
            parseAniboomSourceEndpoint(html),
        )
    }

    @Test
    fun `sources json prefers hls then fallbackHls then dash`() {
        val withHls = """{"dash":{"src":"https://cdn/a.mpd"},"hls":{"src":"https://cdn/master.m3u8"},""" +
            """"fallbackDash":null,"fallbackHls":null}"""
        assertEquals(AniboomMediaLink("https://cdn/master.m3u8", isHls = true), parseAniboomSourcesJson(withHls))

        val withFallbackHls = """{"dash":{"src":"https://cdn/a.mpd"},"hls":null,""" +
            """"fallbackHls":{"src":"https://cdn/fb.m3u8"}}"""
        assertEquals(AniboomMediaLink("https://cdn/fb.m3u8", isHls = true), parseAniboomSourcesJson(withFallbackHls))

        val dashOnly = """{"dash":{"src":"https://cdn/a.mpd"},"hls":null,"fallbackHls":null}"""
        assertEquals(AniboomMediaLink("https://cdn/a.mpd", isHls = false), parseAniboomSourcesJson(dashOnly))
    }

    @Test
    fun `missing media diagnostics distinguishes missing parameters from empty fields`() {
        assertEquals(
            "no data-parameters (title=Access Denied)",
            diagnoseAniboomMissingMedia("<html><head><title>  Access Denied </title></head></html>"),
        )
        assertEquals("no data-parameters", diagnoseAniboomMissingMedia("<html><body>empty</body></html>"))
        assertEquals(
            "invalid data-parameters json",
            diagnoseAniboomMissingMedia("""<video data-parameters="broken">"""),
        )
        assertEquals(
            "no hls/dash/sourceEndpoint",
            diagnoseAniboomMissingMedia("""<video data-parameters="{&quot;id&quot;:&quot;x&quot;}">"""),
        )
    }
}
