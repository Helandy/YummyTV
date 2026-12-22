package su.afk.yummy.tv.feature.player.ui.common.android.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleSyncFormatUtilsTest {

    @Test
    fun `formats zero, positive, and negative offsets in seconds`() {
        assertEquals("0.0 с", formatSubtitleSyncOffsetSeconds(0L, "с"))
        assertEquals("+0.5 с", formatSubtitleSyncOffsetSeconds(500L, "с"))
        assertEquals("-1.5 с", formatSubtitleSyncOffsetSeconds(-1500L, "с"))
    }
}
