package su.afk.yummy.tv.core.common.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerUrlUtilsTest {

    @Test
    fun `isYummyPlayerUrl matches production, test subdomain, and protocol-relative player URLs`() {
        assertTrue("https://yummyplayer.me/player/468/1?default_audio=44".isYummyPlayerUrl())
        assertTrue("https://test.yummyplayer.me/player/468/1.5".isYummyPlayerUrl())
        assertTrue("//yummyplayer.me/player/468/1".isYummyPlayerUrl())
        assertFalse("https://yummyplayer.me/api/v1/media/468/episodes".isYummyPlayerUrl())
        assertFalse("https://kodik.info/seria/1".isYummyPlayerUrl())
    }

    @Test
    fun `isSupportedPlayerUrl includes YummyPlayer URLs`() {
        assertTrue("https://yummyplayer.me/player/468/1?default_audio=44".isSupportedPlayerUrl())
        assertFalse("https://unknown.example/embed/1".isSupportedPlayerUrl())
    }
}
