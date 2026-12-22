package su.afk.yummy.tv.data.videodownload.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DownloadStreamTest {
    @Test fun respectsHeightAndIgnoresInvalidStreams() {
        val lines = listOf("0,1080", "1,480", "2,720", "not-a-stream", "3,0")
        assertEquals(2, selectDownloadStream(lines, 720))
        assertEquals(0, selectDownloadStream(lines, 2160))
        assertNull(selectDownloadStream(lines, 360))
    }
}
