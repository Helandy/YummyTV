package su.afk.yummy.tv.feature.playersetup.ui.tv.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.playersetup.PlayerSetupViewModel
import su.afk.yummy.tv.feature.playersetup.navigator.ITvPlayerSetupEntry
import su.afk.yummy.tv.feature.playersetup.navigator.PlayerSetupDestination
import su.afk.yummy.tv.feature.playersetup.ui.tv.PlayerSetupTvScreen

class PlayerSetupTvNavRegistrar() : ITvPlayerSetupEntry {

    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PlayerSetupDestination> {
                val viewModel = appViewModel<PlayerSetupViewModel>()

                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    PlayerSetupTvScreen(state, effect, onEvent)
                }
            }
        }
}
