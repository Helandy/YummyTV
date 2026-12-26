package su.afk.yummy.tv.di.feature.videodownload.data

import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import org.koin.core.qualifier.named
import org.koin.dsl.module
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
            stoppedMessage = { "Экспорт прерван" },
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
            stoppedMessage = { "Загрузка прервана" },
            removeCachedResources = IosVideoDownloadPaths::removeCachedResources,
        )
    }
}
