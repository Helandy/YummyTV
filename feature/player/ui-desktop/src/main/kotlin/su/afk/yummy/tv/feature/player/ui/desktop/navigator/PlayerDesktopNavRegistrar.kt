package su.afk.yummy.tv.feature.player.ui.desktop.navigator

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.mp.KoinPlatform
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.player.IDesktopPlayerEntry
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.navigator.PLAYER_CONTENT_KEY
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.ui.desktop.PlayerDesktopScreen

class PlayerDesktopNavRegistrar : IDesktopPlayerEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<PlayerDestination>(clazzContentKey = { PLAYER_CONTENT_KEY }) { dest ->
                val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
                val engine = remember(koin) { koin.get<PlaybackEngine>() }
                val viewModel = appViewModel<PlayerViewModel, PlayerViewModel.Factory> { factory ->
                    factory.create(dest)
                }
                var initializedDest by remember(viewModel) { mutableStateOf(dest) }
                LaunchedEffect(viewModel, dest) {
                    if (dest != initializedDest) {
                        initializedDest = dest
                        viewModel.setEvent(PlayerState.Event.NavigateToDestination(dest))
                    }
                }
                val state by viewModel.state.collectAsState()
                PlayerDesktopScreen(
                    state = state,
                    effect = viewModel.effect,
                    onEvent = viewModel::setEvent,
                    engine = engine,
                )
            }
        }
}
