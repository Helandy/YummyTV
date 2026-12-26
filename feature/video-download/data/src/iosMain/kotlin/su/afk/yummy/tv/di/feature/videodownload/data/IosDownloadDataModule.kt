package su.afk.yummy.tv.di.feature.videodownload.data

import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import su.afk.yummy.tv.data.videodownload.IosVideoDownloadExecutor
import su.afk.yummy.tv.data.videodownload.IosVideoDownloadPaths
import su.afk.yummy.tv.data.videodownload.IosVideoExportExecutor
import su.afk.yummy.tv.data.videodownload.IosVideoExportFiles
import su.afk.yummy.tv.data.videodownload.IosVideoWorkScheduler
import su.afk.yummy.tv.data.videodownload.repository.DefaultVideoDownloadExportRepository
import su.afk.yummy.tv.data.videodownload.repository.DefaultVideoDownloadRepository
import su.afk.yummy.tv.data.videodownload.repository.VideoExportFiles
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadCacheKeyScheme
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository

val iosDownloadDataModule = module {
    single<VideoExportFiles> { IosVideoExportFiles() }
    single {
        IosVideoDownloadExecutor(
            store = get(),
            httpClient = get<HttpClient>(named("PlayerResolveClient")),
            connectivity = get(),
        )
    }
    single { IosVideoExportExecutor(store = get()) }
    single {
        IosVideoWorkScheduler(
            scope = get<CoroutineScope>(named("IoApplicationScope")),
            downloadExecutor = get(),
            exportExecutor = get(),
        )
    }
    single<VideoDownloadExportRepository> {
        DefaultVideoDownloadExportRepository(
            settingsStore = get(),
            store = get(),
            files = get(),
            work = get<IosVideoWorkScheduler>(),
            onSelected = {},
            onEnqueued = { _, _, _ -> },
            onCancelled = {},
            onAccessLost = {},
            stoppedMessage = { iosExportStoppedMessage() },
        )
    }
    single<VideoDownloadRepository> {
        val scheduler = get<IosVideoWorkScheduler>()
        val exportRepo = get<VideoDownloadExportRepository>()
        scheduler.onDownloadCompleted = { downloadId ->
            runCatching { exportRepo.enqueueAutoExportIfEnabled(downloadId) }
        }
        DefaultVideoDownloadRepository(
            store = get(),
            settings = get(),
            work = scheduler,
            showPaused = {},
            dismissNotification = {},
            reportEnqueued = { _, _ -> },
            scheme = { VideoDownloadCacheKeyScheme.Namespaced },
            stoppedMessage = { iosDownloadStoppedMessage() },
            removeCachedResources = IosVideoDownloadPaths::removeCachedResources,
        )
    }
}

private fun iosPreferredLanguage(): String =
    (NSLocale.preferredLanguages.firstOrNull() as? String)?.lowercase().orEmpty()

private fun iosDownloadStoppedMessage(): String = when {
    iosPreferredLanguage().startsWith("uk") -> "Завантаження зупинилося. Натисніть, щоб перезапустити."
    iosPreferredLanguage().startsWith("ru") -> "Загрузка остановилась. Нажмите, чтобы перезапустить."
    else -> "Download stopped. Tap to restart it."
}

private fun iosExportStoppedMessage(): String = when {
    iosPreferredLanguage().startsWith("uk") -> "Експорт MP4 зупинився. Повторіть спробу."
    iosPreferredLanguage().startsWith("ru") -> "Экспорт MP4 остановился. Повторите попытку."
    else -> "MP4 export stopped. Try again."
}
