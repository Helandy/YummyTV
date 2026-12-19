package su.afk.yummy.tv.feature.main.desktop.navigation

import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.key
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.feature.faq.FaqViewModel
import su.afk.yummy.tv.feature.faq.desktop.FaqDesktopScreen
import su.afk.yummy.tv.feature.glossary.GlossaryViewModel
import su.afk.yummy.tv.feature.glossary.desktop.GlossaryDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.pages.desktop.SitePagesDesktopScreen
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.schedule.desktop.ScheduleDesktopScreen
import su.afk.yummy.tv.feature.videodownload.DesktopDownloadsViewModel
import su.afk.yummy.tv.feature.videodownload.DownloadQueueViewModel
import su.afk.yummy.tv.feature.videodownload.desktop.DownloadsDesktopScreen
import su.afk.yummy.tv.feature.watchlater.WatchLaterViewModel
import su.afk.yummy.tv.feature.watchlater.desktop.WatchLaterDesktopScreen

@Composable
internal fun SitePagesRoute(koin: Koin) {
    key(koin) {
        val sitePagesVm = desktopViewModel { koin.get<SitePagesViewModel>() }
        val pagesState by sitePagesVm.state.collectAsState()
        SitePagesDesktopScreen(state = pagesState, onEvent = sitePagesVm::setEvent)
    }
}

@Composable
internal fun GlossaryRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel {
            koin.get<GlossaryViewModel>()
        }
        val glossaryState by presenter.state.collectAsState()
        GlossaryDesktopScreen(state = glossaryState, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun FaqRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<FaqViewModel>() }
        FaqDesktopScreen(onEvent = presenter::setEvent)
    }
}

@Composable
internal fun WatchLaterRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<WatchLaterViewModel>() }
        val state by presenter.state.collectAsState()
        WatchLaterDesktopScreen(state = state, onEvent = presenter::setEvent)
    }
}

@Composable
internal fun DownloadsRoute(controller: DesktopAppController, koin: Koin, transfers: DesktopDownloadsViewModel) {
    key(koin) {
        val downloadsScope = rememberCoroutineScope()
        val presenter = desktopViewModel {
            koin.get<DownloadQueueViewModel<String, DownloadTask>> { parametersOf(downloadsScope) }
        }
        val state by presenter.state.collectAsState()
        DownloadsDesktopScreen(
            onExport = transfers::exportDownloads,
            onDetails = { controller.openDetails(DesktopAnimeDestination(it, "")) },
            onLater = { controller.selectSection(Section.WatchLater) },
            state = state,
            effect = presenter.effect,
            onEvent = presenter::onEvent,
            onOpen = controller::openLocalFile,
        )
    }
}

@Composable
internal fun ScheduleRoute(koin: Koin) {
    key(koin) {
        val presenter = desktopViewModel { koin.get<ScheduleViewModel>() }
        val state by presenter.state.collectAsState()
        ScheduleDesktopScreen(
            state = state,
            effect = presenter.effect,
            onEvent = presenter::setEvent,
        )
    }
}
