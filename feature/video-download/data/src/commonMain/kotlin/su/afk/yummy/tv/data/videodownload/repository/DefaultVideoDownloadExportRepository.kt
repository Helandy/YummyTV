package su.afk.yummy.tv.data.videodownload.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.settings.VideoExportSettingsStore
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.data.videodownload.mapper.toDomain
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.model.VideoExportSource
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository

class DefaultVideoDownloadExportRepository internal constructor(
    private val settingsStore: VideoExportSettingsStore,
    private val store: VideoDownloadStorage,
    private val files: VideoExportFiles,
    private val work: VideoWorkScheduler,
    private val onSelected: () -> Unit,
    private val onEnqueued: (Int, VideoExportSource, VideoDownloadItem?) -> Unit,
    private val onCancelled: () -> Unit,
    private val onAccessLost: () -> Unit,
    private val stoppedMessage: () -> String,
) : VideoDownloadExportRepository {
    private val orphanReconciliationMutex = Mutex()

    override fun observeDestination(): Flow<VideoExportDestination?> =
        combine(
            settingsStore.videoExportDirectoryUri,
            settingsStore.videoExportDirectoryName,
        ) { uri, name ->
            uri.takeIf(String::isNotBlank)?.let {
                VideoExportDestination(
                    uri = it,
                    displayName = name.ifBlank { files.fallbackName(it) },
                )
            }
        }.onStart { reconcileOrphanedExports() }

    override suspend fun selectDestination(uri: String): VideoExportDestination {
        val name = files.select(uri, settingsStore.videoExportDirectoryUri.first())
        settingsStore.setVideoExportDirectory(uri, name)
        onSelected()
        return VideoExportDestination(uri, name)
    }

    override suspend fun isDestinationWritable(uri: String) = files.isDestinationWritable(uri)

    override suspend fun exportedFileExists(uri: String) = files.exportedFileExists(uri)

    override suspend fun enqueue(
        downloadIds: List<Long>,
        destination: VideoExportDestination,
        source: VideoExportSource,
    ) {
        var enqueuedCount = 0
        var firstItem: VideoDownloadItem? = null
        downloadIds.distinct().forEach { id ->
            val entry = store.getById(id) ?: return@forEach
            if (entry.status != "Downloaded") return@forEach
            enqueuedCount += 1
            if (firstItem == null) firstItem = entry.toDomain()
            updateState(
                downloadId = id,
                status = VideoExportStatus.Queued,
                progress = 0f,
                destinationUri = destination.uri,
            )
            work.scheduleExport(id, destination.uri)
        }
        if (enqueuedCount > 0) onEnqueued(enqueuedCount, source, firstItem)
    }

    override suspend fun enqueueAutoExportIfEnabled(downloadId: Long) {
        if (!settingsStore.videoExportAutoEnabled.first()) return
        val uri = settingsStore.videoExportDirectoryUri.first()
        if (uri.isBlank()) return
        if (!isDestinationWritable(uri)) {
            onAccessLost()
            return
        }
        val name = settingsStore.videoExportDirectoryName.first()
            .ifBlank { files.fallbackName(uri) }
        enqueue(
            downloadIds = listOf(downloadId),
            destination = VideoExportDestination(uri, name),
            source = VideoExportSource.Auto,
        )
    }

    override suspend fun cancel(downloadId: Long) {
        work.cancel(uniqueWorkName(downloadId))
        onCancelled()
        updateState(
            downloadId = downloadId,
            status = VideoExportStatus.Idle,
            progress = 0f,
        )
    }

    override suspend fun updateState(
        downloadId: Long,
        status: VideoExportStatus,
        progress: Float?,
        destinationUri: String?,
        exportedFileUri: String?,
        errorMessage: String?,
    ) {
        val entry = store.getById(downloadId) ?: return
        store.update(
            entry.copy(
                exportStatus = status.name,
                exportProgress = progress?.coerceIn(0f, 1f) ?: entry.exportProgress,
                exportDirectoryUri = destinationUri ?: entry.exportDirectoryUri,
                exportedFileUri = if (status == VideoExportStatus.Exported) {
                    exportedFileUri
                } else {
                    null
                },
                exportErrorMessage = errorMessage,
                updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
        )
    }

    private suspend fun reconcileOrphanedExports() = orphanReconciliationMutex.withLock {
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        store.getUnfinishedExports()
            .filter { now - it.updatedAt >= ORPHAN_GRACE_PERIOD_MS }
            .forEach { entry ->
                val active = runSuspendCatching { work.isActive(uniqueWorkName(entry.id)) }
                    .getOrNull() ?: return@forEach
                if (active) return@forEach
                updateState(
                    downloadId = entry.id,
                    status = VideoExportStatus.Failed,
                    errorMessage = stoppedMessage(),
                )
            }
    }

    companion object {
        private const val ORPHAN_GRACE_PERIOD_MS = 60_000L
        fun uniqueWorkName(id: Long): String = "video_export_$id"
        fun workTag(id: Long): String = "video_export_tag_$id"
    }
}
