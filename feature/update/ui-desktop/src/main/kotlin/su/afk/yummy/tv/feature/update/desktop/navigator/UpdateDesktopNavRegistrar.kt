package su.afk.yummy.tv.feature.update.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.settings.ReleaseHistoryViewModel
import su.afk.yummy.tv.feature.update.desktop.UpdateDesktopScreen
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class UpdateDesktopNavRegistrar : IUpdateEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<UpdateDestination> { dest ->
                val history = appViewModel<ReleaseHistoryViewModel>()
                val status by history.state.collectAsState()
                val check by history.update.collectAsState()
                UpdateDesktopScreen(
                    destination = dest,
                    status = status,
                    check = check,
                    onCheck = history::checkVersion,
                    onLoad = history::load,
                    onBack = nav::back,
                )
            }
        }
}
