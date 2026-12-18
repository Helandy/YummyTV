package su.afk.yummy.tv.domain.videodownload.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadTaskTest {
    @Test
    fun restoreRespectsExistingFileAndExpiredSource() {
        val row = DownloadTask("id", "title", false, DownloadStatus.Running)
        assertEquals(DownloadStatus.Done, row.restoredStatus(true, false))
        assertEquals(DownloadStatus.Queued, row.restoredStatus(false, true))
        assertEquals(DownloadStatus.NeedsLink, row.restoredStatus(false, false))
        assertEquals(DownloadStatus.Missing, row.copy(status = DownloadStatus.Done).restoredStatus(false, true))
    }
}
