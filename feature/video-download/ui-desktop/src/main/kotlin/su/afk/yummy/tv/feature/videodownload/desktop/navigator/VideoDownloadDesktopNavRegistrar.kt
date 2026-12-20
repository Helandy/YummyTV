package su.afk.yummy.tv.feature.videodownload.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.di.appViewModelWithParams
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.feature.details.navigator.DetailsDestination
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.DownloadQueueViewModel
import su.afk.yummy.tv.feature.videodownload.IDesktopVideoDownloadEntry
import su.afk.yummy.tv.feature.videodownload.desktop.DownloadsDesktopScreen
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination

class VideoDownloadDesktopNavRegistrar : IDesktopVideoDownloadEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<VideoDownloadDestination> {
                val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
                val playerNavigator = remember(koin) { koin.get<IPlayerNavigator>() }
                val presenter = appViewModelWithParams<DownloadQueueViewModel<String, DownloadTask>> {
                    parametersOf(null)
                }
                val state by presenter.state.collectAsState()
                DownloadsDesktopScreen(
                    onExport = presenter::exportDownloads,
                    onDetails = { animeId -> nav.navigate(DetailsDestination(animeId)) },
                    onLater = { nav.switchRoot(RootTab.WATCH_LATER) },
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::onEvent,
                    onOpen = { uri -> nav.navigate(playerNavigator.getLocalFilePlayerDest(uri, "")) },
                )
            }
        }
}
