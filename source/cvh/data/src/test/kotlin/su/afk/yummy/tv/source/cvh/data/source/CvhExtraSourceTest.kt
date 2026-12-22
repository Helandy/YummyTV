// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.cvh.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CvhExtraSourceTest {

    @Test
    fun `buildCvhSourceUrl encodes russian dubbing and episode`() {
        val url = CvhExtraVideoRepository.buildCvhSourceUrl(
            malId = 28851,
            episode = "1",
            dubbingCode = "Студийная Банда",
            dubbingLabel = "Дубляж Студийная Банда",
        )
        assertTrue(url.startsWith("source://cvh/?anime_id=28851&episode=1&dubbing_code="))
        assertTrue(url.contains("&dubbing="))
    }

    @Test
    fun `supports matches only cvh source scheme`() {
        assertTrue("source://cvh/?anime_id=1&episode=1".startsWith(CvhExtraStreamRepository.SOURCE_SCHEME_PREFIX))
        assertFalse("source://movy/1/1/dub".startsWith(CvhExtraStreamRepository.SOURCE_SCHEME_PREFIX))
        assertEquals("//ru.yummyani.me/iframeCVH.html", CvhExtraStreamRepository.IFRAME_BASE_URL)
    }
}
