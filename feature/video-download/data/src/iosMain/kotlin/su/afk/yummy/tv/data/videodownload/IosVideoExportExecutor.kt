@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.data.videodownload

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.use
import platform.Foundation.NSURL
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadEntry
import su.afk.yummy.tv.core.storage.videodownload.VideoDownloadStorage
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

internal class IosVideoExportExecutor(private val store: VideoDownloadStorage) {
    private val fileSystem: FileSystem = FileSystem.SYSTEM

    suspend fun execute(
        downloadId: Long,
        destinationDirUri: String,
    ) = withContext(Dispatchers.IO) {
        val entry = store.getById(downloadId) ?: return@withContext
        val sourcePath = IosVideoDownloadPaths.resolveLocalPath(entry.streamUrl).toPath()
        if (!fileSystem.exists(sourcePath)) {
            updateEntry(downloadId) {
                it.copy(
                    exportStatus = VideoExportStatus.Failed.name,
                    exportErrorMessage = "Downloaded file not found",
                    updatedAt = nowMs(),
                )
            }
            return@withContext
        }

        updateEntry(downloadId) {
            it.copy(
                exportStatus = VideoExportStatus.Copying.name,
                exportProgress = 0f,
                exportDirectoryUri = destinationDirUri,
                exportErrorMessage = null,
                updatedAt = nowMs(),
            )
        }

        val destDirUrl = if (destinationDirUri.startsWith("file://")) {
            NSURL.URLWithString(destinationDirUri) ?: NSURL.fileURLWithPath(destinationDirUri.removePrefix("file://"))
        } else {
            NSURL.fileURLWithPath(destinationDirUri)
        }
        val accessed = destDirUrl.startAccessingSecurityScopedResource()
        try {
            val destDirPath = (destDirUrl.path ?: error("Invalid destination directory")).toPath()
            val safeTitle = sanitizeFileName("${entry.animeTitle} - ${entry.episode}")
            val isHls = sourcePath.name.endsWith(".m3u8", ignoreCase = true)
            val ext = if (isHls) "ts" else sourcePath.name.substringAfterLast('.', "mp4")
            val targetPath = uniqueTargetPath(destDirPath, safeTitle, ext)

            if (isHls) {
                exportHlsAsTs(downloadId, sourcePath, targetPath)
            } else {
                copyFile(downloadId, sourcePath, targetPath)
            }

            val exportedUri = IosVideoDownloadPaths.toFileUri(targetPath)
            updateEntry(downloadId) {
                it.copy(
                    exportStatus = VideoExportStatus.Exported.name,
                    exportProgress = 1f,
                    exportedFileUri = exportedUri,
                    exportErrorMessage = null,
                    updatedAt = nowMs(),
                )
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            updateEntry(downloadId) {
                it.copy(
                    exportStatus = VideoExportStatus.Failed.name,
                    exportErrorMessage = error.message?.take(200) ?: "Export failed",
                    updatedAt = nowMs(),
                )
            }
        } finally {
            if (accessed) destDirUrl.stopAccessingSecurityScopedResource()
        }
    }

    private suspend fun copyFile(
        downloadId: Long,
        source: Path,
        target: Path,
    ) {
        val total = (fileSystem.metadata(source).size ?: 1L).coerceAtLeast(1L)
        var copied = 0L
        fileSystem.source(source).buffer().use { input ->
            fileSystem.sink(target).buffer().use { output ->
                val buf = ByteArray(IO_BUFFER_SIZE)
                while (true) {
                    kotlin.coroutines.coroutineContext.ensureActive()
                    val read = input.read(buf)
                    if (read < 0) break
                    output.write(buf, 0, read)
                    copied += read
                    updateEntry(downloadId) {
                        it.copy(
                            exportProgress = (copied.toFloat() / total.toFloat()).coerceIn(0f, 0.99f),
                            updatedAt = nowMs(),
                        )
                    }
                }
                output.flush()
            }
        }
    }

    private suspend fun exportHlsAsTs(
        downloadId: Long,
        playlistPath: Path,
        target: Path,
    ) {
        val parent = playlistPath.parent ?: error("Invalid playlist parent")
        val segments = fileSystem.read(playlistPath) { readUtf8() }
            .lines()
            .map(String::trim)
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { parent / it }
            .filter { fileSystem.exists(it) }
        if (segments.isEmpty()) error("No HLS segments found for export")

        fileSystem.sink(target).buffer().use { output ->
            segments.forEachIndexed { index, seg ->
                kotlin.coroutines.coroutineContext.ensureActive()
                fileSystem.source(seg).buffer().use { input ->
                    output.writeAll(input)
                }
                updateEntry(downloadId) {
                    it.copy(
                        exportProgress = ((index + 1).toFloat() / segments.size.toFloat()).coerceIn(0f, 0.99f),
                        updatedAt = nowMs(),
                    )
                }
            }
            output.flush()
        }
    }

    private fun uniqueTargetPath(
        dir: Path,
        baseName: String,
        ext: String,
    ): Path {
        val candidate = dir / "$baseName.$ext"
        if (!fileSystem.exists(candidate)) return candidate
        return dir / "${baseName}_${nowMs()}.$ext"
    }

    private fun sanitizeFileName(raw: String): String = raw.filter { it.isLetterOrDigit() || it in " .-_" }
        .trim('.', ' ')
        .take(64)
        .ifBlank { "episode" }

    private suspend fun updateEntry(
        id: Long,
        transform: (VideoDownloadEntry) -> VideoDownloadEntry,
    ) {
        val current = store.getById(id) ?: return
        store.update(transform(current))
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val IO_BUFFER_SIZE = 128 * 1024
    }
}
