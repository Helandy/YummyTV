package su.afk.yummy.tv.data.videodownload.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.EpisodeDownloadRepository

internal class DesktopEpisodeDownloadRepository(
    private val queue: DesktopDownloadRepository,
) : EpisodeDownloadRepository {
    override suspend fun submit(request: VideoDownloadRequest) = withContext(Dispatchers.IO) {
        queue.enqueue(
            title = "${request.animeTitle} - ${request.episode}",
            url = request.quality.url,
            animeId = request.animeId,
            episode = request.episode,
            dubbing = request.dubbing,
            maxHeight = request.quality.label.removeSuffix("p").toIntOrNull(),
            videoId = request.videoId,
            playerName = request.playerName,
        )
    }

    override suspend fun cancelOrDelete(id: Long) = withContext(Dispatchers.IO) {
        queue.delete(id)
        check(queue.tasks.value.none { it.id == id })
    }

    // Desktop stores a retryable status without a separate error message.
    override suspend fun clearError(id: Long) = Unit
}
