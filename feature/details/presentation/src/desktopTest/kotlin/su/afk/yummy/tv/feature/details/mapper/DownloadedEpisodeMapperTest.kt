package su.afk.yummy.tv.feature.details.mapper

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.feature.details.episodes.EpisodesState.EpisodeDownloadUiStatus
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadStatusKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DownloadedEpisodeMapperTest {
    private val video = AnimeVideo(4, "1", "Voice", "MP4", null, "https://example.test/a.mp4", null)
    private val sources = listOf(video, video.copy(id = 5, player = "Other"), video.copy(id = 6, dubbing = "Dub"))
    private val old =
        DownloadTask(-1L, "Title", false, DownloadStatus.Done, animeId = 7, episode = "01", dubbing = "Voice")

    @Test
    fun legacyFileMatchesNormalizedEpisodeAndDubbingOnlyWithinTitle() {
        assertTrue(listOf(old).episodeStatuses(8, sources).isEmpty())
        val result = listOf(old).episodeStatuses(7, sources)
        assertEquals(sources.take(2).map { it.toDownloadStatusKey() }.toSet(), result.keys)
        assertEquals(-1L, result.getValue(video.toDownloadStatusKey()).downloadId)
    }

    @Test
    fun newTransfersTrackTheSelectedSourceAndLatestProgress() {
        val task = old.copy(id = 2L, videoId = 4, status = DownloadStatus.Running, bytes = 5, total = 10)
        val state = listOf(
            task,
            task.copy(id = 1L, status = DownloadStatus.Failed),
        ).episodeStatuses(7, sources).values.single()
        assertEquals(2L, state.downloadId)
        assertEquals(EpisodeDownloadUiStatus.Downloading, state.status)
        assertEquals(0.5f, state.progress)
    }
}
