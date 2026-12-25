package su.afk.yummy.tv.feature.player.ui.common.android

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_no_connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.mapper.toPlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState

@Composable
fun rememberPlayerPlaybackUiState(
    state: PlayerState.State,
    playerNamePrefix: String,
): PlayerPlaybackUiState {
    val connectionErrorMessage = stringResource(Res.string.player_no_connection)
    return remember(state, playerNamePrefix, connectionErrorMessage) {
        state.toPlayerPlaybackUiState(playerNamePrefix, connectionErrorMessage)
    }
}
