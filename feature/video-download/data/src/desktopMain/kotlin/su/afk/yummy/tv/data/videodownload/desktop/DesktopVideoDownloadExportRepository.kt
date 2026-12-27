package su.afk.yummy.tv.data.videodownload.desktop

import java.io.File
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.model.VideoExportSource
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.repository.DownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository

internal class DesktopVideoDownloadExportRepository(
    private val settingsStore: SettingsStore,
    private val exporter: DownloadExportRepository,
) : VideoDownloadExportRepository {

    override fun observeDestination(): Flow<VideoExportDestination?> =
        settingsStore.videoExportDirectoryName.map { name ->
            name.takeIf { it.isNotBlank() }?.let { display ->
                VideoExportDestination(
                    uri = File(display).toURI().toASCIIString(),
                    displayName = display,
                )
            }
        }

    override suspend fun selectDestination(uri: String): VideoExportDestination {
        val display = uri.trim()
        val resolvedUri = if (display.startsWith("file:")) display else File(display).toURI().toASCIIString()
        settingsStore.setVideoExportDirectory(resolvedUri, display)
        return VideoExportDestination(uri = resolvedUri, displayName = display)
    }

    override suspend fun isDestinationWritable(uri: String): Boolean = withContext(Dispatchers.IO) {
        val dir = resolveFile(uri)
        dir != null && dir.isDirectory && dir.canWrite()
    }

    override suspend fun exportedFileExists(uri: String): Boolean = withContext(Dispatchers.IO) {
        val file = resolveFile(uri)
        file != null && file.isFile
    }

    override suspend fun enqueue(
        downloadIds: List<Long>,
        destination: VideoExportDestination,
        source: VideoExportSource,
    ) = withContext(Dispatchers.IO) {
        val dir = resolveFile(destination.uri) ?: return@withContext
        runCatching { exporter.export(downloadIds, dir.absolutePath) }
        Unit
    }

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

    private fun resolveFile(uriOrPath: String): File? = runCatching {
        if (uriOrPath.startsWith("file:")) File(URI.create(uriOrPath)) else File(uriOrPath)
    }.getOrNull()
}
