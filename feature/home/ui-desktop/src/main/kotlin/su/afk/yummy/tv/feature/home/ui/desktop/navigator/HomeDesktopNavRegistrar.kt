package su.afk.yummy.tv.feature.home.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.IDesktopHomeEntry
import su.afk.yummy.tv.feature.home.ui.desktop.HomeDesktopScreen
import su.afk.yummy.tv.feature.home.ui.desktop.launch.ContinueWatchingLaunchDesktopScreen
import su.afk.yummy.tv.feature.home.ui.desktop.recommendations.HomeRecommendationsDesktopScreen
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.navigator.ContinueWatchingLaunchDestination
import su.afk.yummy.tv.feature.home.navigator.HomeDestination
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel

class HomeDesktopNavRegistrar : IDesktopHomeEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<HomeDestination> {
                val presenter = appViewModel<HomeViewModel>()
                val state by presenter.state.collectAsState()
                HomeDesktopScreen(
                    state = state,
                    effect = presenter.effect,
                    onEvent = presenter::setEvent,
                )
            }
            entry<HomeRecommendationsDestination> {
                val presenter = appViewModel<HomeRecommendationsViewModel>()
                val state by presenter.state.collectAsState()
                HomeRecommendationsDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
            entry<ContinueWatchingLaunchDestination> { dest ->
                val presenter = appViewModel<ContinueWatchingLaunchViewModel, ContinueWatchingLaunchViewModelFactory>(
                    key = "desktop-continue-launch-$dest",
                    creationCallback = { it.create(dest) },
                )
                val state by presenter.state.collectAsState()
                ContinueWatchingLaunchDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
        }
}
