package su.afk.yummy.tv.feature.schedule.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.schedule.IDesktopScheduleEntry
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.schedule.ui.desktop.ScheduleDesktopScreen
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleDestination

class ScheduleDesktopNavRegistrar : IDesktopScheduleEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<ScheduleDestination> {
                val presenter = appViewModel<ScheduleViewModel>()
                val state by presenter.state.collectAsState()
                ScheduleDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
        }
}
