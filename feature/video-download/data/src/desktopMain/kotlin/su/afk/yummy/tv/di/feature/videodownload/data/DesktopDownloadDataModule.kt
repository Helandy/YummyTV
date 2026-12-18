package su.afk.yummy.tv.di.feature.videodownload.data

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
        if (directory != null) {
            // Explicit directories are used by tests and isolated consumers.
            su.afk.yummy.tv.data.videodownload.desktop.DownloadManager(directory)
        } else {
            DownloadDirectories(
                selectedDirectory = { File(settings.state.value.downloadFolder) },
                registry = DownloadDirectoryRegistry(File(System.getProperty("user.home"), ".yummytv/download-directories.properties")),
            )
        }
    } onClose { (it as? AutoCloseable)?.close() }
}
