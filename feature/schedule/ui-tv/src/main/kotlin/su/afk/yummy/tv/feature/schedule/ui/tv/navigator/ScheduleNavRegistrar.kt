package su.afk.yummy.tv.feature.schedule.ui.tv.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.schedule.ITvScheduleEntry
import su.afk.yummy.tv.feature.schedule.ui.tv.ScheduleTvScreen
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleDestination

class ScheduleNavRegistrar() : ITvScheduleEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<ScheduleDestination> {
                val viewModel = appViewModel<ScheduleViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ScheduleTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
