package su.afk.yummy.tv.feature.update.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.core.parameter.parametersOf
import su.afk.yummy.tv.core.di.appViewModelWithParams
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.settings.ReleaseHistoryViewModel
import su.afk.yummy.tv.feature.update.ui.desktop.UpdateDesktopScreen
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class UpdateDesktopNavRegistrar : IUpdateEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<UpdateDestination> { dest ->
                val history = appViewModelWithParams<ReleaseHistoryViewModel> { parametersOf(dest) }
                val state by history.state.collectAsState()
                UpdateDesktopScreen(state, history.effect, history::onEvent)
            }
        }
}
