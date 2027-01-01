package su.afk.yummy.tv.core.model.anime.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AnimeExternalLinksTest {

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
