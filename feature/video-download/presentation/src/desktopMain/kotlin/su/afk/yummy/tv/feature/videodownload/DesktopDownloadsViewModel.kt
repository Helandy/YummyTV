package su.afk.yummy.tv.feature.videodownload

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.settings.VideoDownloadPreset
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.DownloadExportRepository

class DesktopDownloadsViewModel(
    private val downloads: DesktopDownloadRepository,
    private val preferences: SettingsStore,
    private val exporter: DownloadExportRepository,
) : ViewModel() {
    val downloadTasks = downloads.tasks

    init {
        viewModelScope.launch {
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

    suspend fun exportDownloads(ids: List<String>, path: String, anotherCopy: Boolean = false) = exporter.export(ids, path, anotherCopy)

    fun clearSource(id: Int) {
        viewModelScope.launch { preferences.setVideoDownloadPreset(id, null) }
    }

    suspend fun heights(video: String) = downloads.heights(video)
    fun delete(id: String) = downloads.delete(id)

    fun source(id: Int) = preferences.videoDownloadPreset(id)

    private fun rememberSource(id: Int, dubbing: String, player: String) {
        viewModelScope.launch { preferences.setVideoDownloadPreset(id, VideoDownloadPreset(dubbing, player)) }
    }

    fun enqueueEpisode(animeId: Int, title: String, episode: String, dubbing: String, player: String, url: String, maxHeight: Int?) {
        rememberSource(animeId, dubbing, player)
        downloads.enqueue("$title - $episode", url, animeId, episode, dubbing, maxHeight)
    }
}
