package su.afk.yummy.tv.data.videodownload.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.DownloadExportRepository
import java.io.File
import java.net.URI
import java.nio.file.Files

internal class DesktopDownloadExporter(private val downloads: DesktopDownloadRepository) : DownloadExportRepository {
    /** Copy completed downloads without overwriting existing files. */
    override suspend fun export(
        ids: List<Long>,
        directory: String,
        anotherCopy: Boolean,
    ): Int = withContext(Dispatchers.IO) {
        val path = if (directory.startsWith("file:")) File(URI(directory)) else File(directory)
        ids.distinct().count { id ->
            ensureActive()
            runCatching {
                val task = downloads.tasks.value.first { it.id == id && it.status == DownloadStatus.Done }
                val source = File(URI(checkNotNull(downloads.open(id))))
                val title = task.title.filter { it.isLetterOrDigit() || it in " .-_" }.take(44).trim('.', ' ')
                val target = File(path, "$title-${source.name}")
                val destination = if (anotherCopy && target.exists()) {
                    File(path, "${target.nameWithoutExtension}-${System.currentTimeMillis()}.${target.extension}")
                } else {
                    target
                }
                val temp = Files.createTempFile(path.toPath(), ".yummy-", ".part")
                try {
                    source.inputStream().use { input ->
                        Files.newOutputStream(temp).use { output ->
                            val buffer = ByteArray(128 * 1024)
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    ensureActive()
                    Files.move(temp, destination.toPath())
                } finally {
                    Files.deleteIfExists(temp)
                }
            }.isSuccess
        }
    }
}
