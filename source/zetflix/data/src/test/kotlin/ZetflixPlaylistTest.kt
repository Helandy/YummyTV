package su.afk.yummy.tv.source.zetflix.data.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget

class ZetflixPlaylistTest {
    private val target = ZetflixTarget("kp", "123", 2, "3", "Студия + A")
    private val row = """{"title":"Студия + A","folder":[{"comment":"3 серия","file":"[720p]https://prosto.hdvideobox.me/b.mp4,[360p]https://prosto.hdvideobox.me/a.mp4"}]}"""

    @Test
    fun stableLink() {
        assertEquals(target, parseZetflixSourceUrl(target.toSourceUrl()))
        val legacy = target.toSourceUrl().substringBefore("&catalog=")
        assertEquals(target, parseZetflixSourceUrl(legacy))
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
        assertTrue(parseZetflixPlaylist(script.replace("prosto.hdvideobox.me","localhost"), target).isEmpty())
    }

    @Test
    fun rejectsAmbiguousSeason() {
        assertTrue(parseZetflixPlaylist("file:[$row,${row.replace("b.mp4","c.mp4")}]", target).isEmpty())
    }
}
