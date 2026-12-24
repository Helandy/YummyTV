package su.afk.yummy.tv.feature.schedule.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.schedule.IMobileScheduleEntry
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.schedule.ui.mobile.ScheduleMobileScreen
import su.afk.yummy.tv.feature.schedule.navigator.ScheduleDestination

class ScheduleNavRegistrar() : IMobileScheduleEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<ScheduleDestination> {
                val viewModel = appViewModel<ScheduleViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ScheduleMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
