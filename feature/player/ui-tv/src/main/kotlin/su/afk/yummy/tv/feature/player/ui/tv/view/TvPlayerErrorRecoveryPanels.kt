package su.afk.yummy.tv.feature.player.ui.tv.view

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.ui.tv.model.PlayerControlFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvDubbingSelectionPanel
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerSelectionPanel

@Composable
internal fun BoxScope.TvPlayerErrorRecoveryPanels(
    uiState: PlayerPlaybackUiState,
    showBalancerPanel: Boolean,
    showQualityPanel: Boolean,
    showDubbingPanel: Boolean,
    onDismissBalancerPanel: () -> Unit,
    onDismissQualityPanel: () -> Unit,
    onDismissDubbingPanel: () -> Unit,
    onPendingControlFocusTarget: (PlayerControlFocusTarget) -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    val selectedErrorBalancerFocusRequester = remember { FocusRequester() }
    val selectedErrorDubbingFocusRequester = remember { FocusRequester() }
    val selectedErrorQualityFocusRequester = remember { FocusRequester() }

    LaunchedEffect(showBalancerPanel, uiState.canChangePlayer) {
        if (showBalancerPanel && uiState.canChangePlayer) {
            requestFocusUntilTimeout(selectedErrorBalancerFocusRequester)
        }
    }
    LaunchedEffect(showDubbingPanel, uiState.canChangeDubbing) {
        if (showDubbingPanel && uiState.canChangeDubbing) {
            requestFocusUntilTimeout(selectedErrorDubbingFocusRequester)
        }
    }
    LaunchedEffect(showQualityPanel, uiState.canChangeQuality) {
        if (showQualityPanel && uiState.canChangeQuality) {
            requestFocusUntilTimeout(selectedErrorQualityFocusRequester)
        }
    }

    TvPlayerSelectionPanel(
        visible = showBalancerPanel && uiState.canChangePlayer,
        title = stringResource(R.string.player_name_prefix),
        items = uiState.balancerNames,
        selectedIndex = uiState.currentBalancerIndex,
        selectedFocusRequester = selectedErrorBalancerFocusRequester,
        enabledItems = uiState.balancerAvailability,
        disabledItemMeta = stringResource(R.string.player_episode_unavailable),
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = 48.dp, bottom = 72.dp),
        itemMeta = { index ->
            stringResource(
                if (uiState.balancerExternal.getOrElse(index) { false }) {
                    R.string.player_balancer_external_meta
                } else {
                    R.string.player_balancer_meta
                },
            )
        },
        onItemSelected = { index ->
            onDismissBalancerPanel()
            onPendingControlFocusTarget(PlayerControlFocusTarget.Balancer)
            onEvent(PlayerState.Event.BalancerSelected(index, uiState.errorResumePositionMs))
        },
        onExitDown = onDismissBalancerPanel,
    )

    TvPlayerSelectionPanel(
        visible = showQualityPanel && uiState.canChangeQuality,
        title = stringResource(R.string.player_quality_title),
        items = uiState.qualityLabels,
        selectedIndex = uiState.qualityLabels.indexOf(uiState.activeQuality),
        selectedFocusRequester = selectedErrorQualityFocusRequester,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 48.dp, bottom = 72.dp),
        itemMeta = { stringResource(R.string.player_quality_meta) },
        onItemSelected = { index ->
            onDismissQualityPanel()
            uiState.qualityLabels.getOrNull(index)?.let { quality ->
                onEvent(PlayerState.Event.ChangeQualityAfterError(quality, uiState.errorResumePositionMs))
            }
        },
        onExitDown = onDismissQualityPanel,
    )

    TvDubbingSelectionPanel(
        visible = showDubbingPanel && uiState.canChangeDubbing,
        playback = uiState,
        selectedFocusRequester = selectedErrorDubbingFocusRequester,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 48.dp, bottom = 72.dp),
        onItemSelected = { index ->
            onDismissDubbingPanel()
            onPendingControlFocusTarget(PlayerControlFocusTarget.Dubbing)
            onEvent(PlayerState.Event.DubbingSelected(index, uiState.errorResumePositionMs))
        },
        onExitDown = onDismissDubbingPanel,
    )
}
