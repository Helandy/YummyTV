package su.afk.yummy.tv.feature.details.mapper

import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.core.model.anime.AnimeScreenshot
import su.afk.yummy.tv.core.model.anime.utils.StillMirrorConfig

class ScreenshotSourcesMapperTest {

    private fun yani(vararg urls: String) = urls.mapIndexed { i, url ->
        AnimeScreenshot(id = i + 100, episode = null, url = url)
    }

    @Test
    fun `without frames the yani screenshots stay as they are`() {
        val screenshots = yani("y1", "y2")

        assertEquals(screenshots, mergeScreenshotSources(ANIME_ID, AnimeEpisodeFrames(), screenshots))
    }

    @Test
    fun `tmdb sets the count and every card falls back to yani`() {
        val frames = AnimeEpisodeFrames(tmdbStillUrls = listOf("t1", "t2", "t3"))

        val merged = mergeScreenshotSources(ANIME_ID, frames, yani("y1", "y2"))

        assertEquals(listOf("t1", "t2", "t3"), merged.map { it.url })
        assertEquals(listOf(listOf("y1"), listOf("y2"), emptyList()), merged.map { it.fallbackUrls })
        assertEquals(listOf("1", "1", "1"), merged.map { it.episode })
    }

    @Test
    fun `chain is tmdb then our copy then yani, and a missing copy is skipped`() {
        val frames = AnimeEpisodeFrames(
            tmdbStillUrls = listOf("t1", "t2"),
            tmdbStillMirrorUrls = listOf("m1", ""),
        )

        val merged = mergeScreenshotSources(ANIME_ID, frames, yani("y1", "y2"))

        assertEquals(listOf("t1", "t2"), merged.map { it.url })
        assertEquals(listOf(listOf("m1", "y1"), listOf("y2")), merged.map { it.fallbackUrls })
    }

    @Test
    fun `repeated and blank urls are dropped from the chain`() {
        val frames = AnimeEpisodeFrames(tmdbStillUrls = listOf("same"))

        val merged = mergeScreenshotSources(ANIME_ID, frames, yani("same"))

        assertEquals("same", merged.single().url)
        assertEquals(emptyList<String>(), merged.single().fallbackUrls)
    }

    @Test
    fun `every card has one stable cache key for all its urls`() {
        val frames = AnimeEpisodeFrames(tmdbStillUrls = listOf("t1", "t2"))

        val merged = mergeScreenshotSources(ANIME_ID, frames, yani("y1", "y2"))

        assertEquals(listOf("screenshot_v1:7:0", "screenshot_v1:7:1"), merged.map { it.cacheKey })
    }

    @Test
    fun `single tmdb frame is topped up with yani screenshots up to six`() {
        val frames = AnimeEpisodeFrames(tmdbStillUrls = listOf("t1"))

        val merged = mergeScreenshotSources(ANIME_ID, frames, yani("y1", "y2", "y3", "y4", "y5", "y6", "y7"))

        assertEquals(listOf("t1", "y2", "y3", "y4", "y5", "y6"), merged.map { it.url })
        assertEquals(listOf("y1"), merged.first().fallbackUrls)
        assertEquals("screenshot_v1:7:5", merged.last().cacheKey)
    }

    @Test
    fun `static mirror still fallback is inserted according to preferExtraFirst`() {
        val mirror = "https://static.self.made/img/still/0123456789abcdef0123.avif"
        val s3 = "https://s3.twcstorage.ru/yummytv/still/01/0123456789abcdef0123.avif"
        val frames = AnimeEpisodeFrames(
            tmdbStillUrls = listOf("t1"),
            tmdbStillMirrorUrls = listOf(mirror),
        )
        try {
            StillMirrorConfig.extraFallbackProvider = { hash ->
                listOf("https://s3.twcstorage.ru/yummytv/still/${hash.take(2)}/$hash.avif")
            }
            StillMirrorConfig.preferExtraFirst = false
            val defaultMerged = mergeScreenshotSources(ANIME_ID, frames, yani("y1"))
            assertEquals("t1", defaultMerged.first().url)
            assertEquals(listOf(mirror, s3, "y1"), defaultMerged.first().fallbackUrls)

            StillMirrorConfig.preferExtraFirst = true
            val s3FirstMerged = mergeScreenshotSources(ANIME_ID, frames, yani("y1"))
            assertEquals(s3, s3FirstMerged.first().url)
            assertEquals(listOf("t1", mirror, "y1"), s3FirstMerged.first().fallbackUrls)
        } finally {
            StillMirrorConfig.extraFallbackProvider = null
            StillMirrorConfig.preferExtraFirst = false
        }
    }

    private companion object {
        const val ANIME_ID = 7
    }
}
