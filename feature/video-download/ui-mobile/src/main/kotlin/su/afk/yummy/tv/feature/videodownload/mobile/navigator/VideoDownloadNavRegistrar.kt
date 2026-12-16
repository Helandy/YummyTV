package su.afk.yummy.tv.feature.videodownload.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.videodownload.IMobileVideoDownloadEntry
import su.afk.yummy.tv.feature.videodownload.VideoDownloadViewModel
import su.afk.yummy.tv.feature.videodownload.mobile.VideoDownloadMobileScreen
import su.afk.yummy.tv.feature.videodownload.navigator.VideoDownloadDestination

class VideoDownloadNavRegistrar() : IMobileVideoDownloadEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<VideoDownloadDestination> {
                val viewModel = appViewModel<VideoDownloadViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    VideoDownloadMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
