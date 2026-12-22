package su.afk.yummy.tv.core.model.anime.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class StillMirrorUtilsTest : BaseUnitTest() {

    @Test
    fun `extracts 20-hex hash and detects static mirror still urls`() {
        assertEquals(
            "0123456789abcdef0123",
            extractStillHash("https://static.example.org/img/still/0123456789abcdef0123.avif"),
        )
        assertNull(extractStillHash("https://static.example.org/posters/mega/123.avif"))
        assertTrue(isStaticMirrorStillUrl("https://s3.twcstorage.ru/yummytv/still/01/0123456789abcdef0123.avif"))
        assertTrue(isStaticMirrorStillUrl("https://cdn.example.org/still/01/0123456789abcdef0123.avif"))
        assertFalse(isStaticMirrorStillUrl("https://static.example.org/img/still/0123456789abcdef0123.avif"))
    }

    @Test
    fun `orders mirror and static mirror candidates according to preferExtraFirst`() {
        val mirror = "https://static.example.org/img/still/0123456789abcdef0123.avif"
        try {
            StillMirrorConfig.extraFallbackProvider = { hash ->
                listOf("https://s3.twcstorage.ru/yummytv/still/${hash.take(2)}/$hash.avif")
            }
            StillMirrorConfig.preferExtraFirst = false
            assertEquals(
                listOf(mirror, "https://s3.twcstorage.ru/yummytv/still/01/0123456789abcdef0123.avif"),
                stillMirrorCandidates(mirror),
            )

            StillMirrorConfig.preferExtraFirst = true
            assertEquals(
                listOf("https://s3.twcstorage.ru/yummytv/still/01/0123456789abcdef0123.avif", mirror),
                stillMirrorCandidates(mirror),
            )
        } finally {
            StillMirrorConfig.extraFallbackProvider = null
            StillMirrorConfig.preferExtraFirst = false
        }
    }

    @Test
    fun `computes still hash from tmdb url without mirror domain`() {
        val tmdbUrl = "https://image.tmdb.org/t/p/w300/iVrdlxroQAPcMzTQl9IoTJM55Dz.jpg"
        assertEquals("a3d2884b938c7aba8249", stillHashFromTmdbUrl(tmdbUrl))
        assertEquals("a3d2884b938c7aba8249", stillHashFromTmdbUrl("/iVrdlxroQAPcMzTQl9IoTJM55Dz.jpg"))

        try {
            StillMirrorConfig.extraFallbackProvider = { hash ->
                listOf("https://s3.twcstorage.ru/yummytv/still/${hash.take(2)}/$hash.avif")
            }
            assertEquals(
                listOf("https://s3.twcstorage.ru/yummytv/still/a3/a3d2884b938c7aba8249.avif"),
                stillMirrorCandidates(mirrorUrl = null, tmdbUrl = tmdbUrl),
            )
        } finally {
            StillMirrorConfig.extraFallbackProvider = null
        }
    }
}
