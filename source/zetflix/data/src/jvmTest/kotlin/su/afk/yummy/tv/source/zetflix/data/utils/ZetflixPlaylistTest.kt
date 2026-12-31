package su.afk.yummy.tv.source.zetflix.data.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget

class ZetflixPlaylistTest {
    private val target = ZetflixTarget("kp", "123", 2, "3", "Студия + A", "https://catalog.example.org/serials/")
    private val row = """{"title":"Студия + A","folder":[{"comment":"3 серия",""" +
        """"file":"[720p]https://prosto.hdvideobox.me/b.mp4,[360p]https://prosto.hdvideobox.me/a.mp4"}]}"""

    @Test
    fun stableLink() {
        assertEquals(target, parseZetflixSourceUrl(target.toSourceUrl()))
        val legacy = target.toSourceUrl().substringBefore("&catalog=")
        assertNull(parseZetflixSourceUrl(legacy))
        val other = target.copy(catalogUrl = "https://zet-flix.online/serials/?a=1&b=2")
        assertEquals(other, parseZetflixSourceUrl(other.toSourceUrl()))
        assertNull(parseZetflixSourceUrl("source://zetflix/kp/abc/1/1?dub=A"))
    }

    @Test
    fun selectsEpisodeAndSortsQuality() {
        val script = "file:[$row,],"
        assertEquals(listOf("360p", "720p"), parseZetflixPlaylist(script, target).keys.toList())
        assertTrue(parseZetflixPlaylist(script, target.copy(episode = "1")).isEmpty())
        assertTrue(parseZetflixPlaylist(script, target.copy(dubbing = "A")).isEmpty())
        assertTrue(parseZetflixPlaylist(script.replace("prosto.hdvideobox.me", "localhost"), target).isEmpty())
    }

    @Test
    fun rejectsAmbiguousSeason() {
        assertTrue(parseZetflixPlaylist("file:[$row,${row.replace("b.mp4","c.mp4")}]", target).isEmpty())
    }

    @Test
    fun acceptsRotatingHostsAndRejectsLocalUrls() {
        val script = "file:[$row,],".replace("prosto.hdvideobox.me", "fresh.example.org")
        assertEquals(2, parseZetflixPlaylist(script, target).size)
        for (host in listOf(
            "localhost",
            "127.0.0.1",
            "[::1]",
            "router.local",
            "user@a.example.org",
            "a.example.org:8080",
        )) {
            assertTrue(parseZetflixPlaylist(script.replace("fresh.example.org", host), target).isEmpty())
            assertNull(parseZetflixSourceUrl(target.copy(catalogUrl = "https://$host/").toSourceUrl()))
        }
        assertTrue(parseZetflixPlaylist(script.replace(".mp4", ".js"), target).isEmpty())
    }

    @Test
    fun acceptsOnlyCatalogMirrors() {
        assertEquals("https://today.example.org", mirrorOrigin("https://today.example.org/serials/", "example.org"))
        assertNull(mirrorOrigin("https://example.org.evil.org/", "example.org"))
        assertNull(mirrorOrigin("https://today.badexample.org/", "example.org"))
    }

    @Test
    fun requiresHlsMasterWithVariant() {
        assertTrue(isVideoManifest("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=123\nvideo.m3u8"))
        assertTrue(!isVideoManifest("#EXTM3U\n#EXTINF:4\nad.ts"))
        assertTrue(!isVideoManifest("<html>error</html>"))
    }
}
