package su.afk.yummy.tv.di.feature.videodownload.data

import java.io.File
import kotlinx.coroutines.flow.first
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.data.videodownload.desktop.DesktopDownloadExporter
import su.afk.yummy.tv.data.videodownload.desktop.DesktopEpisodeDownloadRepository
import su.afk.yummy.tv.data.videodownload.desktop.DesktopVideoExportDestinationRepository
import su.afk.yummy.tv.data.videodownload.desktop.DownloadDirectories
import su.afk.yummy.tv.data.videodownload.desktop.DownloadDirectoryRegistry
import su.afk.yummy.tv.data.videodownload.desktop.DownloadManager
import su.afk.yummy.tv.data.videodownload.desktop.usesWifi
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.DownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.DownloadNetworkPolicyRepository
import su.afk.yummy.tv.domain.videodownload.repository.EpisodeDownloadRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoExportDestinationRepository
import su.afk.yummy.tv.domain.videodownload.usecase.CancelOrDeleteVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoDownloadErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.EnqueueVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.FindDownloadedEpisodeUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PrepareVideoDownloadQualityOptionsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SetVideoDownloadWifiOnlyUseCase

fun desktopDownloadDataModule(directory: File? = null) = module {
    factory<VideoExportDestinationRepository> { DesktopVideoExportDestinationRepository(get()) }
    factory<DownloadNetworkPolicyRepository> {
        val settings = get<VideoDownloadSettingsStore>()
        DownloadNetworkPolicyRepository(settings::setVideoDownloadWifiOnly)
    }
    factory { PrepareVideoDownloadQualityOptionsUseCase() }
    factory { EnqueueVideoDownloadUseCase(get()) }
    factory { CancelOrDeleteVideoDownloadUseCase(get()) }
    factory { ClearVideoDownloadErrorUseCase(get()) }
    factory { ObserveVideoExportDestinationUseCase(get()) }
    factory { SelectVideoExportDestinationUseCase(get()) }
    factory { SetVideoDownloadWifiOnlyUseCase(get()) }
    factory<EpisodeDownloadRepository> { DesktopEpisodeDownloadRepository(get()) }
    single<DownloadExportRepository> { DesktopDownloadExporter(get()) }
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
