package su.afk.yummy.tv.data.videodownload.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.data.videodownload.mapper.storageName
import su.afk.yummy.tv.data.videodownload.mapper.toDomain
import su.afk.yummy.tv.data.videodownload.mapper.toEntry
import su.afk.yummy.tv.data.videodownload.mapper.toVideoDownloadHeadersJson
import su.afk.yummy.tv.data.videodownload.mapper.toVideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadCacheKeyScheme
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRestartStream
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

class DefaultVideoDownloadRepository internal constructor(
    private val store: VideoDownloadStorage,
    private val settings: VideoDownloadSettingsStore,
    private val work: VideoWorkScheduler,
    private val showPaused: (VideoDownloadItem) -> Unit,
    private val dismissNotification: (Long) -> Unit,
    private val reportEnqueued: (VideoDownloadItem, Boolean) -> Unit,
    private val scheme: (VideoDownloadRequest) -> VideoDownloadCacheKeyScheme,
    private val stoppedMessage: () -> String,
    private val removeCachedResources: (String) -> Unit,
) : VideoDownloadRepository {
    private val orphanReconciliationMutex = Mutex()
    private val enqueueMutex = Mutex()

    override fun observeDownloads(): Flow<List<VideoDownloadItem>> =
        store.observeDownloads()
            .onStart { reconcileOrphanedDownloads() }
            .map { entries ->
                entries.map { it.toDomain() }.visibleAfterLatestEpisodeDeletion()
            }
            .distinctUntilChanged()

    override fun observeStatuses(animeId: Int): Flow<Map<String, VideoDownloadItem>> =
        store.observeDownloadsForAnime(animeId)
            .onStart { reconcileOrphanedDownloads() }
            .map { entries ->
                entries.map { it.toDomain() }
                    .visibleAfterLatestEpisodeDeletion()
                    .groupBy { it.statusKey }
                    .mapValues { (_, group) -> group.maxBy { it.createdAt } }
            }
            .distinctUntilChanged()

    override suspend fun getDownload(id: Long): VideoDownloadItem? =
        store.getById(id)?.toDomain()

    override suspend fun submit(request: VideoDownloadRequest) {
        enqueue(request)
    }

    override suspend fun clearError(id: Long) {
        updateStatus(id = id, status = VideoDownloadStatus.Failed, errorMessage = null)
    }

    override suspend fun enqueue(request: VideoDownloadRequest): VideoDownloadItem =
        enqueueMutex.withLock { enqueueLocked(request) }

    private suspend fun enqueueLocked(request: VideoDownloadRequest): VideoDownloadItem {
        val duplicate = store.findEpisodeDownload(
            animeId = request.animeId,
            episode = request.episode,
        )
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        if (duplicate != null) {
            val duplicateStatus = duplicate.status.toVideoDownloadStatus()
            if (
                duplicateStatus == VideoDownloadStatus.Failed ||
                duplicateStatus == VideoDownloadStatus.Deleted
            ) {
                store.update(
                    request.toEntry(now, request.cacheKeyScheme()).copy(
                        id = duplicate.id,
                        cacheKey = duplicate.cacheKey,
                        progress = duplicate.progress,
                        bytesDownloaded = duplicate.bytesDownloaded,
                        totalBytes = duplicate.totalBytes,
                        createdAt = duplicate.createdAt,
                    )
                )
                scheduleWorker(
                    id = duplicate.id,
                    replace = true,
                    forceStreamRefresh = true,
                )
                return (
                    store.getById(duplicate.id)?.toDomain()
                        ?: error("Restarted video download is missing: ${duplicate.id}")
                    ).also { reportEnqueued(it, true) }
            }
            return duplicate.toDomain()
        }

        val id = store.insert(request.toEntry(now, request.cacheKeyScheme()))
        scheduleWorker(id)
        return (
            store.getById(id)?.toDomain()
                ?: error("Inserted video download is missing: $id")
            ).also { reportEnqueued(it, false) }
    }

    override suspend fun pause(id: Long) {
        work.cancel(uniqueWorkName(id))
        val entry = store.getById(id) ?: return
        val status = entry.status.toVideoDownloadStatus()
        if (status != VideoDownloadStatus.Queued && status != VideoDownloadStatus.Downloading) {
            return
        }
        store.update(
            entry.copy(
                status = VideoDownloadStatus.Paused.storageName(),
                errorMessage = null,
                updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
        )
        store.getById(id)?.toDomain()?.let(showPaused)
    }

    override suspend fun pauseAll() {
        visibleDownloads()
            .filter { it.status.canPause }
            .forEach { pause(it.id) }
    }

    override suspend fun resumeAll() {
        // Старые записи первыми: очередь возобновляется в порядке постановки
        visibleDownloads()
            .filter { it.status == VideoDownloadStatus.Paused }
            .sortedBy { it.createdAt }
            .forEach { restart(it.id) }
    }

    override suspend fun setWifiOnly(enabled: Boolean) {
        if (settings.videoDownloadWifiOnly.first() == enabled) return
        settings.setVideoDownloadWifiOnly(enabled)
        reapplyNetworkConstraint()
    }

    override suspend fun cancelOrDelete(id: Long) {
        val entry = store.getById(id) ?: return
        val episodeDownloads = store.getEpisodeDownloads(
            animeId = entry.animeId,
            episode = entry.episode,
        )
        episodeDownloads.forEach { download ->
            work.cancel(uniqueWorkName(download.id))
            work.cancel(DefaultVideoDownloadExportRepository.uniqueWorkName(download.id))
        }
        withContext(Dispatchers.IO) {
            episodeDownloads.map { it.cacheKey }.distinct().forEach(removeCachedResources)
        }
        store.markEpisodeDeleted(
            animeId = entry.animeId,
            episode = entry.episode,
            updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
        )
        episodeDownloads.forEach { download -> dismissNotification(download.id) }
        // Никакой глобальной чистки кэша: ключи загрузок схемы Legacy лежат под сырыми URL и
        // неотличимы от чужих, поэтому такой проход сносил данные всех остальных серий.
        // Осиротевшее подберёт LegacyStreamingCachePruner на старте, когда Legacy не останется.
    }

    override suspend fun restart(id: Long, stream: VideoDownloadRestartStream?) {
        val entry = store.getById(id) ?: return
        val qualityLabel = stream?.qualityLabel ?: entry.qualityLabel
        // cacheKeyScheme сознательно не пересчитывается: сюда же приходит возобновление с паузы,
        // а смена схемы обесценила бы уже скачанные сегменты. Схема фиксируется только в enqueue.
        store.update(
            entry.copy(
                videoId = stream?.videoId ?: entry.videoId,
                playerName = stream?.playerName ?: entry.playerName,
                playerId = if (stream != null) stream.playerId else entry.playerId,
                dubbing = stream?.dubbing ?: entry.dubbing,
                iframeUrl = stream?.iframeUrl ?: entry.iframeUrl,
                qualityLabel = qualityLabel,
                streamUrl = stream?.url ?: entry.streamUrl,
                headersJson = stream?.headers?.toVideoDownloadHeadersJson() ?: entry.headersJson,
                status = VideoDownloadStatus.Queued.storageName(),
                errorMessage = null,
                updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
        )
        dismissNotification(id)
        scheduleWorker(
            id = id,
            replace = true,
            forceStreamRefresh = true,
        )
    }

    override suspend fun updatePreparedStream(id: Long, stream: VideoDownloadRestartStream) {
        val entry = store.getById(id) ?: return
        store.update(
            entry.copy(
                videoId = stream.videoId,
                playerName = stream.playerName,
                playerId = stream.playerId,
                dubbing = stream.dubbing,
                iframeUrl = stream.iframeUrl,
                qualityLabel = stream.qualityLabel,
                streamUrl = stream.url,
                headersJson = stream.headers.toVideoDownloadHeadersJson(),
                errorMessage = null,
                updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
        )
    }

    override suspend fun updateStatus(
        id: Long,
        status: VideoDownloadStatus,
        progress: Float?,
        bytesDownloaded: Long?,
        totalBytes: Long?,
        errorMessage: String?,
    ) {
        val entry = store.getById(id) ?: return
        val applied = store.updateStatusUnlessFrozen(
            id = id,
            status = status.storageName(),
            progress = progress,
            bytesDownloaded = bytesDownloaded,
            totalBytes = totalBytes,
            errorMessage = errorMessage,
            updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
        )
        if (!applied) return
        if (status == VideoDownloadStatus.Downloaded) {
            store.markOtherFailedEpisodeDownloadsDeleted(
                animeId = entry.animeId,
                episode = entry.episode,
                keepId = id,
                updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
        }
    }

    private fun VideoDownloadRequest.cacheKeyScheme() = scheme(this)

    private suspend fun visibleDownloads(): List<VideoDownloadItem> =
        store.observeDownloads().first().map { it.toDomain() }.visibleAfterLatestEpisodeDeletion()

    /**
     * Переносит незавершённые загрузки под актуальное сетевое ограничение: констрейнт воркера
     * фиксируется при постановке, поэтому уже стоящие в очереди и идущие загрузки пересоздаются.
     * Прогресс не теряется: сегменты лежат в кэше, а остановка воркера статус не меняет.
     */
    private suspend fun reapplyNetworkConstraint() = enqueueMutex.withLock {
        store.getUnfinishedDownloads().forEach { entry ->
            scheduleWorker(entry.id, replace = true)
            if (entry.status != VideoDownloadStatus.Queued.storageName()) {
                store.getById(entry.id)?.let { latest ->
                    store.update(
                        latest.copy(
                            status = VideoDownloadStatus.Queued.storageName(),
                            updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                        )
                    )
                }
            }
        }
    }

    private suspend fun scheduleWorker(
        id: Long,
        replace: Boolean = false,
        forceStreamRefresh: Boolean = false,
    ) {
        work.scheduleDownload(id, replace, forceStreamRefresh, settings.videoDownloadWifiOnly.first())
    }

    private suspend fun reconcileOrphanedDownloads() = orphanReconciliationMutex.withLock {
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        store.getUnfinishedDownloads()
            .filter { now - it.updatedAt >= ORPHAN_GRACE_PERIOD_MS }
            .forEach { entry ->
                val active = runSuspendCatching { work.isActive(uniqueWorkName(entry.id)) }
                    .getOrNull() ?: return@forEach
                if (active) return@forEach

                val latestEntry = store.getById(entry.id) ?: return@forEach
                if (latestEntry.status !in UNFINISHED_STORAGE_STATUSES) return@forEach
                store.update(
                    latestEntry.copy(
                        status = VideoDownloadStatus.Failed.storageName(),
                        errorMessage = stoppedMessage(),
                        updatedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                    )
                )
                dismissNotification(entry.id)
            }
    }

    companion object {
        private const val ORPHAN_GRACE_PERIOD_MS = 60_000L
        private val UNFINISHED_STORAGE_STATUSES = setOf(
            VideoDownloadStatus.Resolving.storageName(),
            VideoDownloadStatus.Queued.storageName(),
            VideoDownloadStatus.Downloading.storageName(),
        )

        fun uniqueWorkName(id: Long): String = "video_download_$id"
    }
}

private val VideoDownloadItem.statusKey: String
    get() = listOf(animeId.toString(), videoId.toString(), iframeUrl).joinToString("|")

private fun List<VideoDownloadItem>.visibleAfterLatestEpisodeDeletion(): List<VideoDownloadItem> =
    groupBy { it.animeId to it.episode }
        .values
        .flatMap { episodeDownloads ->
            val deletedAt = episodeDownloads
                .filter { it.status == VideoDownloadStatus.Deleted }
                .maxOfOrNull { it.updatedAt }
            episodeDownloads.filter { item ->
                item.status != VideoDownloadStatus.Deleted &&
                    (deletedAt == null || item.updatedAt > deletedAt)
            }
        }
        // порядок задаёт момент добавления: прогресс параллельных загрузок не должен тасовать список
        .sortedWith(
            compareByDescending<VideoDownloadItem> { it.createdAt }.thenByDescending { it.id },
        )
