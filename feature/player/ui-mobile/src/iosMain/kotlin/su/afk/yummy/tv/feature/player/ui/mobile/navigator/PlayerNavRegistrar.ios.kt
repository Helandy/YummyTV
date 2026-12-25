package su.afk.yummy.tv.feature.player.ui.mobile.navigator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.ui.mobile.PlayerMobileScreen

@Composable
internal actual fun PlayerDestinationEntry(
    dest: PlayerDestination,
    nav: INavigationManager,
) {
    val viewModel = appViewModel<PlayerViewModel, PlayerViewModel.Factory> { factory ->
        factory.create(dest)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayerMobileScreen(
        dest = dest,
        state = state,
        effect = viewModel.effect,
        onEvent = viewModel::setEvent,
    )
}
