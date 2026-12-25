package su.afk.yummy.tv.feature.home.ui.mobile.navigator

import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModel
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchViewModelFactory
import su.afk.yummy.tv.feature.home.navigator.ContinueWatchingLaunchDestination
import su.afk.yummy.tv.feature.home.ui.mobile.launch.ContinueWatchingLaunchMobileScreen
import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.IMobileHomeEntry
import su.afk.yummy.tv.feature.home.ui.mobile.HomeMobileScreen
import su.afk.yummy.tv.feature.home.navigator.HomeDestination
import su.afk.yummy.tv.feature.home.navigator.HomeRecommendationsDestination
import su.afk.yummy.tv.feature.home.ui.mobile.recommendations.HomeRecommendationsMobileScreen
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel

class HomeNavRegistrar() : IMobileHomeEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<HomeDestination> {
                val viewModel = appViewModel<HomeViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    HomeMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<HomeRecommendationsDestination> {
                val viewModel = appViewModel<HomeRecommendationsViewModel>()
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    HomeRecommendationsMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
            entry<ContinueWatchingLaunchDestination> { dest ->
                val viewModel = appViewModel<ContinueWatchingLaunchViewModel, ContinueWatchingLaunchViewModelFactory>(
                    key = "mobile-continue-launch-$dest",
                    creationCallback = { factory -> factory.create(dest) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    ContinueWatchingLaunchMobileScreen(state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
