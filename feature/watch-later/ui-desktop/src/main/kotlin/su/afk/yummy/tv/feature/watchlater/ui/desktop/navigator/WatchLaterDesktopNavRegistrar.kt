package su.afk.yummy.tv.feature.watchlater.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.watchlater.IDesktopWatchLaterEntry
import su.afk.yummy.tv.feature.watchlater.WatchLaterViewModel
import su.afk.yummy.tv.feature.watchlater.ui.desktop.WatchLaterDesktopScreen
import su.afk.yummy.tv.feature.watchlater.navigator.WatchLaterDestination

class WatchLaterDesktopNavRegistrar : IDesktopWatchLaterEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<WatchLaterDestination> {
                val presenter = appViewModel<WatchLaterViewModel>()
                val state by presenter.state.collectAsState()
                WatchLaterDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
        }
}
