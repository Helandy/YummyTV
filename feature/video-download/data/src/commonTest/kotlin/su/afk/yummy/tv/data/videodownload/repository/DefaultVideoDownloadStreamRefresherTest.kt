package su.afk.yummy.tv.data.videodownload.repository

import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadCacheKeyScheme
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStreamRefreshResult
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.usecase.PrepareVideoDownloadQualityOptionsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DefaultVideoDownloadStreamRefresherTest {
    private val item = VideoDownloadItem(
        id = 1, animeId = 2, animeTitle = "Title", posterUrl = "", episode = "3",
        videoId = 30, playerName = "source", playerId = 5, dubbing = "dub", iframeUrl = "old",
        screenshotUrl = "", qualityLabel = "720p", streamUrl = "expired",
        headers = mapOf("Range" to "bytes=0-", "Referer" to "original", "Origin" to "old"),
        cacheKey = "video", cacheKeyScheme = VideoDownloadCacheKeyScheme.Namespaced,
        status = VideoDownloadStatus.Paused, progress = 0f, bytesDownloaded = 0, totalBytes = null,
        errorMessage = null, exportStatus = VideoExportStatus.Idle, exportProgress = 0f,
        exportDirectoryUri = null, exportedFileUri = null, exportErrorMessage = null,
        createdAt = 0, updatedAt = 0,
    )

    @Test
    fun keepsDubbingAndRequestedQualityWhenVideoIdChanges() = runTest {
        val video = AnimeVideo(31, "3", "dub", "source", 5, "new", null)
        val repository = DefaultVideoDownloadStreamRefresher(
            sources = { listOf(video.copy(id = 30, dubbing = "other"), video) },
            resolve = { refreshed, label, force ->
                assertEquals(31, refreshed.videoId)
                assertEquals("720p", label)
                assertEquals(true, force)
                DownloadStreamResolution.Stream(
                    url = "master",
                    headers = mapOf("origin" to "new"),
                    qualities = linkedMapOf("720" to "selected", "1080" to "other"),
                    qualityHeaders = emptyMap(),
                    numericQualitiesOnly = true,
                    allowsQualityFallbackToHighest = true,
                    reusesHeadersOnRefresh = true,
                )
            },
            prepareDownloadQualities = PrepareVideoDownloadQualityOptionsUseCase(),
        )
        val result = repository.refresh(item, "Auto", true)
        val stream = assertIs<VideoDownloadStreamRefreshResult.Success>(result).stream
        assertEquals("selected", stream.url)
        assertEquals("dub", stream.dubbing)
        assertEquals(mapOf("origin" to "new", "Referer" to "original"), stream.headers)
    }
}
