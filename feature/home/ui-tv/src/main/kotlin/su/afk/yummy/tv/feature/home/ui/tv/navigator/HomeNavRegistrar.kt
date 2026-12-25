package su.afk.yummy.tv.feature.home.ui.tv.navigator

import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.navigator.ContinueWatchingLaunchDestination
import su.afk.yummy.tv.feature.home.ui.tv.launch.ContinueWatchingLaunchTvScreen
import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.home.ui.tv.HomeTvScreen
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.ITvHomeEntry
import su.afk.yummy.tv.feature.home.navigator.HomeDestination

class HomeNavRegistrar() : ITvHomeEntry {

    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<HomeDestination> { _ ->
                val viewModel = appViewModel<HomeViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    HomeTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<ContinueWatchingLaunchDestination> { dest ->
                val viewModel = appViewModel<ContinueWatchingLaunchViewModel, ContinueWatchingLaunchViewModelFactory>(
                    key = "tv-continue-launch-$dest",
                    creationCallback = { factory -> factory.create(dest) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ContinueWatchingLaunchTvScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
