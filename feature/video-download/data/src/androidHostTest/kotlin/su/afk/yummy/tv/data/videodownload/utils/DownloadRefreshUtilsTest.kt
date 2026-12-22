package su.afk.yummy.tv.data.videodownload.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadCacheKeyScheme
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus

class DownloadRefreshUtilsTest : BaseUnitTest() {

    @Test
    fun `базовый плеер Yani не запрашивает extra-источники`() {
        val item = downloadItem(
            videoId = 664760,
            playerName = "Плеер Kodik",
            iframeUrl = "//kodikplayer.com/season/100638/abc/720p?episode=1",
        )

        assertEquals(emptySet<String>(), item.refreshExtraSourceIds())
    }

    @Test
    fun `extra-источник source-url обновляет только свой sourceId`() {
        val sameband = downloadItem(
            videoId = -12345,
            playerName = "Sameband",
            iframeUrl = "source://sameband/54-jetot-zamechatelnyj-mir-3/1",
        )
        val mikai = downloadItem(
            videoId = -54321,
            playerName = "Ashdi",
            iframeUrl = "source://mikai/ashdi/123632",
        )

        assertEquals(setOf("sameband"), sameband.refreshExtraSourceIds())
        assertEquals(setOf("mikai"), mikai.refreshExtraSourceIds())
    }

    @Test
    fun `нестандартный extra-источник без source-схемы откатывается на все extra`() {
        val amediaRutube = downloadItem(
            videoId = -999,
            playerName = "Amedia",
            iframeUrl = "https://rutube.ru/play/embed/123456",
        )

        assertNull(amediaRutube.refreshExtraSourceIds())
    }

    private fun downloadItem(
        videoId: Int,
        playerName: String,
        iframeUrl: String,
    ): VideoDownloadItem = VideoDownloadItem(
        id = 1L,
        animeId = 10649,
        animeTitle = "KonoSuba 3",
        posterUrl = "",
        episode = "1",
        videoId = videoId,
        playerName = playerName,
        playerId = 4,
        dubbing = "Озвучка",
        iframeUrl = iframeUrl,
        screenshotUrl = "",
        qualityLabel = "720p",
        streamUrl = "https://example.com/stream.m3u8",
        headers = emptyMap(),
        cacheKey = "cache-key",
        cacheKeyScheme = VideoDownloadCacheKeyScheme.Namespaced,
        status = VideoDownloadStatus.Downloading,
        progress = 0f,
        bytesDownloaded = 0L,
        totalBytes = null,
        errorMessage = null,
        exportStatus = VideoExportStatus.Idle,
        exportProgress = 0f,
        exportDirectoryUri = null,
        exportedFileUri = null,
        exportErrorMessage = null,
        createdAt = 0L,
        updatedAt = 0L,
    )
}
