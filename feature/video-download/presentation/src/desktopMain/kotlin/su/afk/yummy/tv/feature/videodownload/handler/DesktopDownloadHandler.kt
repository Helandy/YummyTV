package su.afk.yummy.tv.feature.videodownload.handler

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.DownloadExportRepository

class DesktopDownloadHandler(
    private val downloads: DesktopDownloadRepository,
    private val preferences: SettingsStore,
    private val exporter: DownloadExportRepository,
    private val scope: CoroutineScope,
) {
    val downloadTasks = downloads.tasks

    init {
        scope.launch {
            var completed = downloadTasks.value.filter { it.status == DownloadStatus.Done }.map { it.id }.toSet()
            downloadTasks.collect { tasks ->
                val next = tasks.filter { it.status == DownloadStatus.Done }.map { it.id }.toSet()
                val added = next - completed
                completed = next
                if (added.isNotEmpty() && preferences.videoExportAutoEnabled.first()) {
                    val folder = preferences.videoExportDirectoryUri.first()
                    if (folder.startsWith("file:")) runSuspendCatching { exportDownloads(added.toList(), folder) }
                }
            }
        }
    }

    suspend fun exportDownloads(
        ids: List<Long>,
        path: String,
        anotherCopy: Boolean = false,
    ) = exporter.export(ids, path, anotherCopy)
}
