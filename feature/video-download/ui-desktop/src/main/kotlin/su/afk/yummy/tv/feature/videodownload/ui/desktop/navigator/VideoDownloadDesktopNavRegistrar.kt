package su.afk.yummy.tv.feature.videodownload.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.videodownload.DownloadQueueViewModel
import su.afk.yummy.tv.feature.videodownload.IDesktopVideoDownloadEntry
import su.afk.yummy.tv.feature.videodownload.ui.desktop.VideoDownloadDesktopScreen
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination

class VideoDownloadDesktopNavRegistrar : IDesktopVideoDownloadEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<VideoDownloadDestination> {
                val presenter = appViewModel<DownloadQueueViewModel>()
                val state by presenter.state.collectAsState()
                VideoDownloadDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::onEvent,
                )
            }
        }
}
