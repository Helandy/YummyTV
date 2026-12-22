package su.afk.yummy.tv.feature.player.ui.tv.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.player.ITvPlayerEntry
import su.afk.yummy.tv.feature.player.ui.tv.PlayerTvScreen
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.player.navigator.PLAYER_CONTENT_KEY
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination

class PlayerNavRegistrar() : ITvPlayerEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PlayerDestination>(clazzContentKey = { PLAYER_CONTENT_KEY }) { dest ->
                val viewModel = appViewModel<PlayerViewModel, PlayerViewModel.Factory>(
                    key = PLAYER_CONTENT_KEY,
                    creationCallback = { factory -> factory.create(dest) },
                )
                ScreenNavigator(viewModel) { state, effect, onEvent ->
                    PlayerTvScreen(dest = dest, state = state, effect = effect, onEvent = onEvent)
                }
            }
        }
}
