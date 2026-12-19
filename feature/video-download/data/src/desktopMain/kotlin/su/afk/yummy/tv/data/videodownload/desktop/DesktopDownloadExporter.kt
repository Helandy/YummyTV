package su.afk.yummy.tv.data.videodownload.desktop

import java.io.File
import java.net.URI
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.DownloadExportRepository

internal class DesktopDownloadExporter(private val downloads: DesktopDownloadRepository) : DownloadExportRepository {
    /** Copy completed downloads without overwriting existing files. */
    override suspend fun export(ids: List<String>, directory: String): Int = withContext(Dispatchers.IO) {
        val path = if (directory.startsWith("file:")) File(URI(directory)) else File(directory)
        ids.distinct().count { id ->
            ensureActive()
            runCatching {
                val task = downloads.tasks.value.first { it.id == id && it.status == DownloadStatus.Done }
                val source = File(URI(checkNotNull(downloads.open(id))))
                val title = task.title.filter { it.isLetterOrDigit() || it in " .-_" }.take(44).trim('.', ' ')
                val target = File(path, "$title-${source.name}")
                Files.copy(source.toPath(), target.toPath())
            }.isSuccess
        }
    }
}
