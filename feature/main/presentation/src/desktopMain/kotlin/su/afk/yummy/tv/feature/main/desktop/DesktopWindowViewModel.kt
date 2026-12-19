package su.afk.yummy.tv.feature.main.desktop

import su.afk.yummy.tv.core.model.settings.VideoDownloadPreset
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.file.Files
import java.net.URI
import java.io.File
import androidx.lifecycle.ViewModel
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository

/** Настройки окна и действия, доступные из разных разделов Desktop. */
class DesktopWindowViewModel(
    private val settings: ClientSettingsRepository,
    private val downloads: DesktopDownloadRepository,
    private val preferences: SettingsStore,
) : ViewModel() {
    val options = settings.state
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
                    if (folder.startsWith("file:")) runSuspendCatching { exportDownloads(added.toList(), File(URI(folder)).path) }
                }
            }
        }
    }

    /** Copy completed downloads without overwriting existing files. */
    suspend fun exportDownloads(ids: List<String>, path: String): Int = withContext(Dispatchers.IO) {
        ids.count { id ->
            ensureActive()
            runCatching {
                val task = downloads.tasks.value.first { it.id == id }
                val source = File(URI(checkNotNull(downloads.open(id))))
                val title = task.title.filter { it.isLetterOrDigit() || it in " .-_" }.take(44).trim('.',' ')
                val target = File(path, "$title-${source.name}")
                Files.copy(source.toPath(), target.toPath())
            }.isSuccess
        }
    }

    fun rememberSource(id: Int, dubbing: String, player: String) {
        viewModelScope.launch { preferences.setVideoDownloadPreset(id, VideoDownloadPreset(dubbing, player)) }
    }

    fun changeTheme(theme: String) {
        settings.update { copy(theme = theme) }
    }

    fun enqueueEpisode(animeId: Int, title: String, episode: String, dubbing: String, url: String, maxHeight: Int?) {
        downloads.enqueue("$title - $episode", url, animeId, episode, dubbing, maxHeight)
    }
}
