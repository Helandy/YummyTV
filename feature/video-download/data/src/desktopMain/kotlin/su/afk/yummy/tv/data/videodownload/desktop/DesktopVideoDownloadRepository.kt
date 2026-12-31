package su.afk.yummy.tv.data.videodownload.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.data.videodownload.desktop.mapper.toVideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRestartStream
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

internal class DesktopVideoDownloadRepository(
    private val queue: DesktopDownloadRepository,
    private val settingsStore: VideoDownloadSettingsStore,
) : VideoDownloadRepository {

    override fun observeDownloads(): Flow<List<VideoDownloadItem>> = queue.tasks.map { list ->
        list.map { task -> task.toVideoDownloadItem(queue.open(task.id)) }
    }

    override fun observeStatuses(animeId: Int): Flow<Map<String, VideoDownloadItem>> = observeDownloads().map { items ->
        items.asSequence()
            .filter { it.animeId == animeId }
            .associateBy { "${it.episode.episodeGroupKey()}|${it.dubbing.lowercase()}" }
    }

    override suspend fun getDownload(id: Long): VideoDownloadItem? = queue.tasks.value.firstOrNull {
        it.id == id
    }?.let { task ->
        task.toVideoDownloadItem(queue.open(task.id))
    }

    override suspend fun enqueue(request: VideoDownloadRequest): VideoDownloadItem = withContext(Dispatchers.IO) {
        submit(request)
        val created = queue.tasks.value.lastOrNull {
            it.animeId == request.animeId && it.episode == request.episode
        } ?: queue.tasks.value.last()
        created.toVideoDownloadItem(queue.open(created.id))
    }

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

    override suspend fun pause(id: Long) = withContext(Dispatchers.IO) {
        queue.pause(id)
    }

    override suspend fun pauseAll() = withContext(Dispatchers.IO) {
        queue.tasks.value
            .filter { it.status == DownloadStatus.Running || it.status == DownloadStatus.Queued }
            .forEach { queue.pause(it.id) }
    }

    override suspend fun resumeAll() = withContext(Dispatchers.IO) {
        queue.tasks.value
            .filter { it.status == DownloadStatus.Paused || it.status == DownloadStatus.Failed }
            .forEach { queue.resume(it.id) }
    }

    override suspend fun restart(
        id: Long,
        stream: VideoDownloadRestartStream?,
    ) = withContext(Dispatchers.IO) {
        queue.resume(id)
    }

    override suspend fun updatePreparedStream(
        id: Long,
        stream: VideoDownloadRestartStream,
    ) = Unit

    override suspend fun updateStatus(
        id: Long,
        status: VideoDownloadStatus,
        progress: Float?,
        bytesDownloaded: Long?,
        totalBytes: Long?,
        errorMessage: String?,
    ) = Unit

    override suspend fun cancelOrDelete(id: Long) = withContext(Dispatchers.IO) {
        queue.delete(id)
        check(queue.tasks.value.none { it.id == id })
    }

    override suspend fun clearError(id: Long) = Unit

    override suspend fun setWifiOnly(enabled: Boolean) {
        settingsStore.setVideoDownloadWifiOnly(enabled)
    }
}
