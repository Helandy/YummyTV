package su.afk.yummy.tv.feature.videodownload.di

import kotlinx.coroutines.CoroutineScope
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.feature.videodownload.handler.DesktopDownloadHandler
import su.afk.yummy.tv.feature.videodownload.DownloadQueueActions
import su.afk.yummy.tv.feature.videodownload.DownloadQueueViewModel

fun desktopDownloadPresentationModule() = module {
    single { DesktopDownloadHandler(get(), get(), get(), get(named("IoApplicationScope"))) }
    factory { (scope: CoroutineScope?) ->
        val queue = get<DesktopDownloadRepository>()
        DownloadQueueViewModel(
            repository = DownloadQueueActions<String>(queue::pause, queue::resume, queue::delete),
            scope = scope,
            idOf = DownloadTask::id,
            tasks = queue.tasks,
            enqueue = { title, url -> queue.enqueue(title, url) },
            open = queue::open,
            export = get<DesktopDownloadHandler>()::exportDownloads,
        )
    }
}
