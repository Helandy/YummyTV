package su.afk.yummy.tv.di.feature.videodownload.data

import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.data.videodownload.desktop.usesWifi
import su.afk.yummy.tv.data.videodownload.desktop.DownloadManager
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.data.videodownload.desktop.DownloadDirectories
import su.afk.yummy.tv.data.videodownload.desktop.DownloadDirectoryRegistry
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.usecase.FindDownloadedEpisodeUseCase
import java.io.File

fun desktopDownloadDataModule(directory: File? = null) = module {
    factory { FindDownloadedEpisodeUseCase(queue = get()) }
    single<DesktopDownloadRepository> {
        val settings = get<ClientSettingsRepository>()
        val network = get<VideoDownloadSettingsStore>()
        fun create(folder: File) = DownloadManager(folder) { link -> !network.videoDownloadWifiOnly.first() || usesWifi(link) }
        if (directory != null) {
            // Explicit directories are used by tests and isolated consumers.
            create(directory)
        } else {
            DownloadDirectories(
                createManager = ::create,
                selectedDirectory = { File(settings.state.value.downloadFolder) },
                registry = DownloadDirectoryRegistry(File(System.getProperty("user.home"), ".yummytv/download-directories.properties")),
            )
        }
    } onClose { (it as? AutoCloseable)?.close() }
}
