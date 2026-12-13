package su.afk.yummy.tv.source.collaps.data.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.source.collaps.domain.model.CollapsTarget

class CollapsSourceUrlsTest {

    @Test
    fun `round-trips series target with Cyrillic and spaces in dubbing`() {
        val target = CollapsTarget(
            kind = "imdb",
            externalId = "tt2560140",
            season = 2,
            episode = "12.5",
            dubbing = "Рус. Проф. многоголосый",
        )
        val url = target.toSourceUrl()
        assertTrue(isCollapsSourceUrl(url))
        assertEquals(target, parseCollapsSourceUrl(url))
    }

    @Test
    fun `round-trips movie target with kp id and season 0`() {
        val target = CollapsTarget(
            kind = "kp",
            externalId = "370",
            season = 0,
            episode = "1",
            dubbing = "Невафильм",
        )
        val url = target.toSourceUrl()
        assertEquals(target, parseCollapsSourceUrl(url))
    }

    @Test
    fun `rejects invalid source urls`() {
        assertFalse(isCollapsSourceUrl("source://anistar/1/2"))
        assertNull(parseCollapsSourceUrl("source://collaps/invalid/123/1/1?dub=A"))
        assertNull(parseCollapsSourceUrl("source://collaps/imdb/tt123/1/1"))
    }
}
