package su.afk.yummy.tv.feature.videodownload.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.DownloadQueueActions
import su.afk.yummy.tv.feature.videodownload.DownloadQueueViewModel
import su.afk.yummy.tv.feature.videodownload.handler.DesktopDownloadHandler

fun desktopDownloadPresentationModule() = module {
    single { DesktopDownloadHandler(get(), get(), get(), get(named("IoApplicationScope"))) }
    factory {
        val queue = get<DesktopDownloadRepository>()
        val nav = get<INavigationManager>()
        val details = get<IDetailsNavigator>()
        val player = get<IPlayerNavigator>()
        DownloadQueueViewModel(
            repository = DownloadQueueActions(queue::pause, queue::resume, queue::delete),
            tasks = queue.tasks,
            enqueue = { title, url -> queue.enqueue(title, url) },
            open = queue::open,
            openMedia = { nav.navigate(player.getLocalFilePlayerDest(it, "")) },
            openDetails = { nav.navigate(details.getDetailsDest(it)) },
            openLater = { nav.switchRoot(RootTab.WATCH_LATER) },
            export = get<DesktopDownloadHandler>()::exportDownloads,
        )
    }
}
