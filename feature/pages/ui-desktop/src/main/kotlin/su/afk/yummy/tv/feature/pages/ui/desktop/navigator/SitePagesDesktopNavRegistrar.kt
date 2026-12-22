package su.afk.yummy.tv.feature.pages.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.pages.IDesktopSitePagesEntry
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.pages.ui.desktop.SitePagesDesktopScreen
import su.afk.yummy.tv.feature.pages.navigator.SitePagesDestination

class SitePagesDesktopNavRegistrar : IDesktopSitePagesEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<SitePagesDestination> {
                val presenter = appViewModel<SitePagesViewModel>()
                val state by presenter.state.collectAsState()
                SitePagesDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
        }
}
