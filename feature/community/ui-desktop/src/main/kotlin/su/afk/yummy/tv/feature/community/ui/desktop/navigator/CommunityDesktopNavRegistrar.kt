package su.afk.yummy.tv.feature.community.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.community.CommunityViewModel
import su.afk.yummy.tv.feature.community.IDesktopCommunityEntry
import su.afk.yummy.tv.feature.community.ui.desktop.CommunityDesktopScreen
import su.afk.yummy.tv.feature.community.navigator.CommunityDestination

class CommunityDesktopNavRegistrar : IDesktopCommunityEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommunityDestination> {
                val presenter = appViewModel<CommunityViewModel>()
                val state by presenter.state.collectAsState()
                CommunityDesktopScreen(state = state, onEvent = presenter::setEvent)
            }
        }
}
