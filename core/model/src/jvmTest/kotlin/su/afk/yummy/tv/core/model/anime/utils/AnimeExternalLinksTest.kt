package su.afk.yummy.tv.core.model.anime.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class AnimeExternalLinksTest : BaseUnitTest() {

    @Test
    fun buildsValidExternalUrls() {
        assertEquals("https://www.kinopoisk.ru/film/123456/", kinopoiskUrl(123456))
        assertEquals("https://shikimori.io/animes/38000", shikimoriUrl(38000))
        assertEquals("https://myanimelist.net/anime/38000", myAnimeListUrl(38000))
    }

    @Test
    fun returnsNullForMissingOrNonPositiveIds() {
        assertNull(kinopoiskUrl(null))
        assertNull(kinopoiskUrl(0))
        assertNull(kinopoiskUrl(-5))

        assertNull(shikimoriUrl(null))
        assertNull(shikimoriUrl(0))

        assertNull(myAnimeListUrl(null))
        assertNull(myAnimeListUrl(-1))
    }
}
