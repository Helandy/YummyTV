package su.afk.yummy.tv.data.videodownload.desktop

import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.videodownload.model.VideoExportDestination
import su.afk.yummy.tv.domain.videodownload.repository.VideoExportDestinationRepository

internal class DesktopVideoExportDestinationRepository(
    private val settingsStore: SettingsStore,
) : VideoExportDestinationRepository {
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
}
