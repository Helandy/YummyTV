package su.afk.yummy.tv.di.feature.videodownload.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.dsl.module
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRestartStream
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.model.VideoExportSource
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

private object IosNoOpVideoDownloadRepository : VideoDownloadRepository {
    override fun observeDownloads(): Flow<List<VideoDownloadItem>> = flowOf(emptyList())
    override fun observeStatuses(animeId: Int): Flow<Map<String, VideoDownloadItem>> = flowOf(emptyMap())
    override suspend fun getDownload(id: Long): VideoDownloadItem? = null
    override suspend fun enqueue(request: VideoDownloadRequest): VideoDownloadItem =
        error("Offline downloads are not supported on iOS yet")
    override suspend fun submit(request: VideoDownloadRequest) = Unit
    override suspend fun pause(id: Long) = Unit
    override suspend fun pauseAll() = Unit
    override suspend fun resumeAll() = Unit
    override suspend fun restart(id: Long, stream: VideoDownloadRestartStream?) = Unit
    override suspend fun cancelOrDelete(id: Long) = Unit
    override suspend fun clearError(id: Long) = Unit
    override suspend fun setWifiOnly(enabled: Boolean) = Unit
    override suspend fun updatePreparedStream(id: Long, stream: VideoDownloadRestartStream) = Unit
    override suspend fun updateStatus(
        id: Long,
        status: VideoDownloadStatus,
        progress: Float?,
        bytesDownloaded: Long?,
        totalBytes: Long?,
        errorMessage: String?,
    ) = Unit
}

private object IosNoOpVideoDownloadExportRepository : VideoDownloadExportRepository {
    override fun observeDestination(): Flow<VideoExportDestination?> = flowOf(null)
    override suspend fun selectDestination(uri: String): VideoExportDestination =
        VideoExportDestination(uri = uri, displayName = uri)
    override suspend fun isDestinationWritable(uri: String): Boolean = false
    override suspend fun exportedFileExists(uri: String): Boolean = false
    override suspend fun enqueue(
        downloadIds: List<Long>,
        destination: VideoExportDestination,
        source: VideoExportSource,
    ) = Unit
    override suspend fun enqueueAutoExportIfEnabled(downloadId: Long) = Unit
    override suspend fun cancel(downloadId: Long) = Unit
    override suspend fun updateState(
        downloadId: Long,
        status: VideoExportStatus,
        progress: Float?,
        destinationUri: String?,
        exportedFileUri: String?,
        errorMessage: String?,
    ) = Unit
}

val iosDownloadDataModule = module {
    single<VideoDownloadRepository> { IosNoOpVideoDownloadRepository }
    single<VideoDownloadExportRepository> { IosNoOpVideoDownloadExportRepository }
}
