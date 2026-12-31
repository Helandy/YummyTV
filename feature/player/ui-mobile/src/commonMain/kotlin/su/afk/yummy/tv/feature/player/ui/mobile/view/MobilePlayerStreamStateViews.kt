package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.YummyPlayerLoadingIndicator
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.mapper.loadingTextRes
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_balancer_error_title
import su.afk.yummy.tv.feature.player.resources.player_change_dubbing
import su.afk.yummy.tv.feature.player.resources.player_change_player
import su.afk.yummy.tv.feature.player.resources.player_change_quality
import su.afk.yummy.tv.feature.player.resources.player_quoted_message
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerResolveLogView
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes

@Composable
internal fun MobilePlayerStreamErrorView(
    uiState: PlayerPlaybackUiState,
    title: String,
    isKodikBlocked: Boolean,
    onRetry: () -> Unit,
    onOpenQualitySheet: () -> Unit,
    onOpenBalancerSheet: () -> Unit,
    onOpenDubbingSheet: () -> Unit,
    onBack: () -> Unit,
) {
    val heading = uiState.errorBalancerLabel?.let {
        stringResource(Res.string.player_balancer_error_title, it)
    }
    val secondaryLabel = if (uiState.canChangePlayer) stringResource(Res.string.player_change_player) else null
    val secondaryAction = if (uiState.canChangePlayer) onOpenBalancerSheet else null
    val tertiaryLabel = if (uiState.canChangeDubbing) stringResource(Res.string.player_change_dubbing) else null
    val tertiaryAction = if (uiState.canChangeDubbing) onOpenDubbingSheet else null

    if (isKodikBlocked) {
        MobilePlayerMessage(
            heading = heading,
            title = stringResource(Res.string.player_quoted_message, title),
            secondaryActionLabel = secondaryLabel,
            onSecondaryAction = secondaryAction,
            tertiaryActionLabel = tertiaryLabel,
            onTertiaryAction = tertiaryAction,
            onBack = onBack,
        )
    } else {
        MobilePlayerMessage(
            heading = heading,
            title = title,
            actionLabel = if (uiState.canChangeQuality) {
                stringResource(Res.string.player_change_quality)
            } else {
                stringResource(CoreRes.string.common_retry)
            },
            onAction = if (uiState.canChangeQuality) onOpenQualitySheet else onRetry,
            secondaryActionLabel = secondaryLabel,
            onSecondaryAction = secondaryAction,
            tertiaryActionLabel = tertiaryLabel,
            onTertiaryAction = tertiaryAction,
            onBack = onBack,
        )
    }
}

@Composable
internal fun MobilePlayerStreamLoadingView(
    state: PlayerState.State,
    uiState: PlayerPlaybackUiState,
    onOpenBalancerSheet: () -> Unit,
    onOpenDubbingSheet: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                YummyPlayerLoadingIndicator(size = 32.dp)
                Text(stringResource(state.resolveStatus.loadingTextRes()), color = Color.White)
            }
            if (state.showResolveLog) {
                PlayerResolveLogView(state.resolveLog, modifier = Modifier.padding(horizontal = 24.dp))
            }
            if (state.showChangePlayerHint && (uiState.canChangePlayer || uiState.canChangeDubbing)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (uiState.canChangePlayer) {
                        OutlinedButton(onClick = onOpenBalancerSheet) {
                            Text(stringResource(Res.string.player_change_player))
                        }
                    }
                    if (uiState.canChangeDubbing) {
                        OutlinedButton(onClick = onOpenDubbingSheet) {
                            Text(stringResource(Res.string.player_change_dubbing))
                        }
                    }
                }
            }
        }
    }
}
