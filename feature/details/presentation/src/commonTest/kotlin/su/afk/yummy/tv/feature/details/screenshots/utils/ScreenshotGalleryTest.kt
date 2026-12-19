package su.afk.yummy.tv.feature.details.screenshots.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import su.afk.yummy.tv.core.model.anime.AnimeScreenshot

class ScreenshotGalleryTest {
    @Test fun preservesSelectionAndFallbacksWhenPrimaryUrlsRepeat() {
        val shots = listOf(
            AnimeScreenshot(null, null, "a", listOf("a-fallback")),
            AnimeScreenshot(null, null, null),
            AnimeScreenshot(null, null, "a", listOf("b-fallback", "", "b-fallback")),
        )
        assertEquals(
            ScreenshotGallery(listOf("a", "a"), 1, listOf(listOf("a-fallback"), listOf("b-fallback"))),
            shots.screenshotGallery(2),
        )
    }

    @Test fun invalidSelectionAndBlankUrlDoNotOpenGallery() {
        val shots = listOf(AnimeScreenshot(null, null, " "), AnimeScreenshot(null, null, "valid"))
        assertNull(shots.screenshotGallery(-1))
        assertNull(shots.screenshotGallery(0))
        assertNull(shots.screenshotGallery(2))
        assertEquals(ScreenshotGallery(listOf("valid"), 0, listOf(emptyList())), shots.screenshotGallery(1))
    }
}
