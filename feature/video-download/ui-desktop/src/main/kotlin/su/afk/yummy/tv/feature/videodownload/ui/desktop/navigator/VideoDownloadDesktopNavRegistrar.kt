package su.afk.yummy.tv.feature.videodownload.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.videodownload.IDesktopVideoDownloadEntry
import su.afk.yummy.tv.feature.videodownload.VideoDownloadViewModel
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination
import su.afk.yummy.tv.feature.videodownload.ui.desktop.VideoDownloadDesktopScreen

class VideoDownloadDesktopNavRegistrar : IDesktopVideoDownloadEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<VideoDownloadDestination> {
                val viewModel = appViewModel<VideoDownloadViewModel>()
                val state by viewModel.state.collectAsState()
                VideoDownloadDesktopScreen(
                    state = state,
                    effect = viewModel.effect,
                    onEvent = viewModel::setEvent,
                )
            }
        }
}
