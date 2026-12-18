package su.afk.yummy.tv.di.feature.videodownload.data

import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.data.videodownload.desktop.DownloadManager
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.domain.videodownload.usecase.FindDownloadedEpisodeUseCase
import java.io.File

fun desktopDownloadDataModule(directory: File? = null) = module {
    factory { FindDownloadedEpisodeUseCase(queue = get()) }
    single<DesktopDownloadRepository> {
        DownloadManager(directory ?: File(get<ClientSettingsRepository>().state.value.downloadFolder))
    } onClose { (it as? AutoCloseable)?.close() }
}
