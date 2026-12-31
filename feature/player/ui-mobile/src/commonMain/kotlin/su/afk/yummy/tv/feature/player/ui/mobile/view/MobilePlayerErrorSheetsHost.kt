package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState

@Composable
internal fun MobilePlayerErrorSheetsHost(
    uiState: PlayerPlaybackUiState,
    showBalancerSheet: Boolean,
    showQualitySheet: Boolean,
    showDubbingSheet: Boolean,
    onDismissBalancerSheet: () -> Unit,
    onDismissQualitySheet: () -> Unit,
    onDismissDubbingSheet: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    if (showBalancerSheet && uiState.canChangePlayer) {
        MobilePlayerBalancerSheet(
            balancerNames = uiState.balancerNames,
            balancerAvailability = uiState.balancerAvailability,
            selectedIndex = uiState.currentBalancerIndex,
            balancerExternal = uiState.balancerExternal,
            onBalancerSelected = { index ->
                onDismissBalancerSheet()
                onEvent(PlayerState.Event.BalancerSelected(index, uiState.errorResumePositionMs))
            },
            onDismiss = onDismissBalancerSheet,
        )
    }
    if (showQualitySheet && uiState.canChangeQuality) {
        MobilePlayerQualitySheet(
            qualities = uiState.qualityLabels,
            activeQuality = uiState.activeQuality,
            onQualitySelected = { quality ->
                onDismissQualitySheet()
                onEvent(PlayerState.Event.ChangeQualityAfterError(quality, uiState.errorResumePositionMs))
            },
            onDismiss = onDismissQualitySheet,
        )
    }
    if (showDubbingSheet && uiState.canChangeDubbing) {
        MobilePlayerDubbingSheet(
            playback = uiState,
            onDubbingSelected = { index ->
                onDismissDubbingSheet()
                onEvent(PlayerState.Event.DubbingSelected(index, uiState.errorResumePositionMs))
            },
            onDismiss = onDismissDubbingSheet,
        )
    }
}
