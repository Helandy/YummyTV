package su.afk.yummy.tv.core.model.anime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorConfig
import su.afk.yummy.tv.core.model.anime.utils.isStaticMirrorPosterUrl
import su.afk.yummy.tv.core.model.anime.utils.yaniPosterCacheKey
import su.afk.yummy.tv.core.model.anime.utils.yaniStaticPosterFallback
import su.afk.yummy.tv.core.testing.BaseUnitTest

class AnimePosterTest : BaseUnitTest() {

    private val poster = AnimePoster(
        small = "small",
        medium = "medium",
        big = "big",
        fullsize = "fullsize",
        mega = "mega",
    )

    @Test
    fun `only the mega version is returned for display`() {
        assertEquals(listOf("mega"), poster.posterUrls())
    }

    @Test
    fun `missing or blank mega gives no urls`() {
        val sparse = AnimePoster(small = "small", medium = "medium", big = "big", fullsize = "fullsize", mega = " ")

        assertEquals(emptyList<String>(), sparse.posterUrls())
        assertEquals(emptyList<String>(), sparse.copy(mega = null).posterUrls())
    }

    @Test
    fun `default url is the mega version`() {
        assertEquals("mega", poster.defaultUrl())
        assertNull(poster.copy(mega = null).defaultUrl())
        assertNull(poster.copy(mega = " ").defaultUrl())
    }

    @Test
    fun `null poster gives no urls`() {
        val none: AnimePoster? = null

        assertEquals(emptyList<String>(), none.posterUrls())
        assertNull(none.defaultUrl())
    }

    @Test
    fun `without s3 mirror configured, yani mega avif returns only yani url`() {
        val avif =
            AnimePoster(null, null, null, null, "https://static.yani.tv/posters/mega/1636989985.avif?v=431865090")

        assertEquals(
            listOf("https://static.yani.tv/posters/mega/1636989985.avif?v=431865090"),
            avif.posterUrls(),
        )
        assertEquals("https://static.yani.tv/posters/mega/1636989985.avif?v=431865090", avif.defaultUrl())
    }

    @Test
    fun `invented yani host is normalized to static yani`() {
        val other = AnimePoster(null, null, null, null, "https://cdn.example.org/posters/mega/7.avif")
        val invented = AnimePoster(null, null, null, null, "https://static-ru.yani.tv/posters/mega/7.avif?v=1")

        assertEquals(listOf("https://cdn.example.org/posters/mega/7.avif"), other.posterUrls())
        assertEquals(listOf("https://static.yani.tv/posters/mega/7.avif?v=1"), invented.posterUrls())
    }

    @Test
    fun `api host goes first then static yani`() {
        val proxied = AnimePoster(null, null, null, null, "https://imgproxy.yani.tv/posters/mega/9.avif?v=5")

        assertEquals(
            listOf(
                "https://imgproxy.yani.tv/posters/mega/9.avif?v=5",
                "https://static.yani.tv/posters/mega/9.avif?v=5",
            ),
            proxied.posterUrls(),
        )
    }

    @Test
    fun `api host and foreign hosts get no static yani step`() {
        assertEquals(null, yaniStaticPosterFallback("https://api.yani.tv/posters/mega/9.avif"))
        assertEquals(null, yaniStaticPosterFallback("https://static.yani.tv/posters/mega/9.avif"))
        assertEquals(null, yaniStaticPosterFallback("https://cdn.example.org/posters/mega/9.avif"))
        assertEquals(null, yaniStaticPosterFallback("https://imgproxy.yani.tv/other/9.avif"))
    }

    @Test
    fun `cache key depends only on the poster id`() {
        val key = "yani-poster:9"

        assertEquals(key, yaniPosterCacheKey("https://imgproxy.yani.tv/posters/mega/9.avif?v=5"))
        assertEquals(key, yaniPosterCacheKey("https://static.yani.tv/posters/full/9.jpg"))
        assertEquals(key, yaniPosterCacheKey("https://s3.twcstorage.ru/yummytv/posters/mega/9.avif"))
        assertEquals(key, yaniPosterCacheKey("https://cdn.example.org/mirror/posters/mega/9.avif"))
        assertNull(yaniPosterCacheKey("https://image.tmdb.org/t/p/w300/abc.jpg"))
        assertNull(yaniPosterCacheKey("https://cdn.example.org/img/still/abc.avif"))
    }

    @Test
    fun `extra fallback urls respect preferExtraFirst flag and preserve cache key`() {
        val avif = AnimePoster(null, null, null, null, "https://static.yani.tv/posters/mega/42.avif")
        try {
            PosterMirrorConfig.extraMirrorBaseUrls = listOf("https://s3.twcstorage.ru/yummytv")
            PosterMirrorConfig.extraFallbackProvider = { id ->
                listOf("https://s3.twcstorage.ru/yummytv/posters/mega/$id.avif")
            }
            PosterMirrorConfig.preferExtraFirst = false
            assertEquals(
                listOf(
                    "https://static.yani.tv/posters/mega/42.avif",
                    "https://s3.twcstorage.ru/yummytv/posters/mega/42.avif",
                ),
                avif.posterUrls(),
            )

            PosterMirrorConfig.preferExtraFirst = true
            assertEquals(
                listOf(
                    "https://s3.twcstorage.ru/yummytv/posters/mega/42.avif",
                    "https://static.yani.tv/posters/mega/42.avif",
                ),
                avif.posterUrls(),
            )
            assertEquals(true, isStaticMirrorPosterUrl("https://s3.twcstorage.ru/yummytv/posters/mega/42.avif"))
        } finally {
            PosterMirrorConfig.extraFallbackProvider = null
            PosterMirrorConfig.extraMirrorBaseUrls = emptyList()
            PosterMirrorConfig.preferExtraFirst = false
        }
    }
}
