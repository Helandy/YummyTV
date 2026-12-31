package su.afk.yummy.tv.data.videodownload.worker

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadCacheKeyScheme
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus

@OptIn(UnstableApi::class)
class VideoDownloadAnalyticsTest : BaseUnitTest() {

    private var nowMs = 1_000L
    private val tracker = FakeAnalyticsTracker()
    private val analytics = VideoDownloadAnalytics(tracker = tracker, clock = { nowMs })

    @Test
    fun `одинаковая ошибка на разных сериях и тайтлах того же плеера репортится один раз в окне`() {
        val error = IllegalStateException("Broken manifest")

        repeat(5) { index ->
            analytics.reportFailed(
                item = item(
                    id = index.toLong() + 1L,
                    animeId = 100 + index,
                    episode = "${index + 1}",
                    playerName = "4K",
                ),
                details = "IllegalStateException: Broken manifest",
                throwable = error,
            )
        }

        assertEquals(1, tracker.errors.size)
        assertEquals(VideoDownloadAnalytics.ERROR_GROUP, tracker.errors.single().groupIdentifier)
    }

    @Test
    fun `HTTP-ошибки с одинаковым кодом на разных URL дедуплицируются по коду`() {
        val first = HttpDataSource.InvalidResponseCodeException(
            403,
            "Forbidden",
            null,
            emptyMap(),
            DataSpec(mockk<Uri>(relaxed = true)),
            ByteArray(0),
        )
        val second = HttpDataSource.InvalidResponseCodeException(
            403,
            "Forbidden",
            null,
            emptyMap(),
            DataSpec(mockk<Uri>(relaxed = true)),
            ByteArray(0),
        )

        analytics.reportFailed(item(id = 1L, playerName = "Alloha"), "http=403", first)
        analytics.reportFailed(item(id = 2L, playerName = "Alloha"), "http=403", second)

        assertEquals(1, tracker.errors.size)
    }

    @Test
    fun `разный плеер или другой код ошибки репортятся отдельно`() {
        analytics.reportFailed(item(id = 1L, playerName = "4K"), "boom", IllegalStateException("boom"))
        analytics.reportFailed(item(id = 2L, playerName = "Alloha"), "boom", IllegalStateException("boom"))
        analytics.reportFailed(item(id = 3L, playerName = "4K"), "other", IllegalArgumentException("other"))

        assertEquals(3, tracker.errors.size)
    }

    @Test
    fun `после истечения окна дедупликации ошибка репортится снова`() {
        val error = IllegalStateException("Broken manifest")

        analytics.reportFailed(item(id = 1L, playerName = "4K"), "boom", error)
        nowMs += VideoDownloadAnalytics.ERROR_DEDUP_WINDOW_MS - 1L
        analytics.reportFailed(item(id = 2L, playerName = "4K"), "boom", error)
        assertEquals(1, tracker.errors.size)

        nowMs += 1L
        analytics.reportFailed(item(id = 3L, playerName = "4K"), "boom", error)
        assertEquals(2, tracker.errors.size)
    }

    @Test
    fun `ожидаемый сбой недоступной озвучки уходит в обычное событие, а не в reportError`() {
        analytics.reportExpectedFailure(
            item = item(id = 4L, animeId = 10661, playerName = "4K"),
            reason = VideoDownloadAnalytics.REASON_DUBBING_UNAVAILABLE,
        )

        assertEquals(0, tracker.errors.size)
        assertEquals(1, tracker.events.size)
        val event = tracker.events.single()
        assertEquals(VideoDownloadAnalytics.EVENT_FAILED_EXPECTED, event.name)
        assertEquals(
            VideoDownloadAnalytics.REASON_DUBBING_UNAVAILABLE,
            event.params[VideoDownloadAnalytics.PARAM_REASON],
        )
    }

    private fun item(
        id: Long,
        animeId: Int = 10661,
        episode: String = "4",
        playerName: String = "4K",
    ) = VideoDownloadItem(
        id = id,
        animeId = animeId,
        animeTitle = "Title",
        posterUrl = "",
        episode = episode,
        videoId = 30 + id.toInt(),
        playerName = playerName,
        playerId = 5,
        dubbing = "AniLibria",
        iframeUrl = "https://example.com/iframe",
        screenshotUrl = "",
        qualityLabel = "720p",
        streamUrl = "https://example.com/stream.m3u8",
        headers = emptyMap(),
        cacheKey = "video-$id",
        cacheKeyScheme = VideoDownloadCacheKeyScheme.Namespaced,
        status = VideoDownloadStatus.Failed,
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

    private class FakeAnalyticsTracker : AnalyticsTracker {
        val events = mutableListOf<TrackedEvent>()
        val errors = mutableListOf<ReportedError>()

        override fun track(
            eventName: String,
            params: Map<String, String>,
        ) {
            events += TrackedEvent(eventName, params)
        }

        override fun reportError(
            message: String,
            throwable: Throwable,
            groupIdentifier: String?,
        ) {
            errors += ReportedError(message, throwable, groupIdentifier)
        }

        override fun log(
            tag: String,
            throwable: Throwable?,
            message: () -> String,
        ) = Unit
    }

    private data class TrackedEvent(
        val name: String,
        val params: Map<String, String>,
    )
    private data class ReportedError(
        val message: String,
        val throwable: Throwable,
        val groupIdentifier: String?,
    )
}
