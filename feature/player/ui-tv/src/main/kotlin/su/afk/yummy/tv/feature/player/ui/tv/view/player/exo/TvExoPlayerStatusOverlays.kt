package su.afk.yummy.tv.feature.player.ui.tv.view.player.exo

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSeekController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.model.StepSeekDirection
import su.afk.yummy.tv.feature.player.ui.common.android.toastIcon
import su.afk.yummy.tv.feature.player.ui.tv.model.PanelReturnFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerExitState
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerFocusRequesters
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanel
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanelsState
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerVolumeKeysState
import su.afk.yummy.tv.feature.player.ui.tv.view.TvPlayerRecoveryHint
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerEndPrompts
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerEpisodesStrip
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerHiddenKeyOverlay
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerInfoBar
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerInlineToast
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerNameBadge
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerSkipSnackbar

@Composable
internal fun BoxScope.TvExoPlayerStatusOverlays(
    state: PlayerState.State,
    playback: PlayerPlaybackUiState,
    panels: TvPlayerPanelsState,
    prompts: PlayerEndFlowState,
    focus: TvPlayerFocusRequesters,
    skipUi: PlayerSkipUiState,
    stepSeekToast: PlayerStepSeekToastState,
    volumeKeys: TvPlayerVolumeKeysState,
    exitState: TvPlayerExitState,
    controllerVisible: Boolean,
    recoveryHintVisible: Boolean,
    seekController: PlayerSeekController,
    episodeEnd: PlayerEpisodeEndController,
    onTogglePanel: (TvPlayerPanel, PanelReturnFocusTarget) -> Unit,
    onExitPanelDown: (PanelReturnFocusTarget) -> Unit,
    onCloseNextEpisodeUnavailable: () -> Unit,
    onPlayerEvent: (PlayerState.Event) -> Unit,
    onInteraction: () -> Unit,
) {
    if (recoveryHintVisible) {
        TvPlayerRecoveryHint(
            onChangePlayer = if (playback.canChangePlayer) {
                { onTogglePanel(TvPlayerPanel.Balancer, PanelReturnFocusTarget.Balancer) }
            } else {
                null
            },
            onChangeDubbing = if (playback.canChangeDubbing) {
                { onTogglePanel(TvPlayerPanel.Dubbing, PanelReturnFocusTarget.Dubbing) }
            } else {
                null
            },
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 100.dp),
        )
    }

    if (!controllerVisible) {
        TvPlayerHiddenKeyOverlay(
            focusRequester = focus.overlay,
            onSeekBackward = { seekController.stepSeek(StepSeekDirection.Backward) },
            onSeekForward = { seekController.stepSeek(StepSeekDirection.Forward) },
            onInteraction = onInteraction,
        )
    }

    TvPlayerInfoBar(
        visible = controllerVisible,
        animeTitle = state.animeTitle,
        episode = playback.activeEpisode,
        dubbing = playback.activeDubbingLabel,
        modifier = Modifier.align(Alignment.TopStart),
    )

    TvPlayerNameBadge(
        visible = controllerVisible,
        playerName = playback.activeBalancerLabel,
        isDownloaded = playback.isDownloaded,
        episodeFlags = playback.activeEpisodeFlags,
        modifier = Modifier.align(Alignment.TopEnd),
    )

    TvPlayerSkipSnackbar(
        text = skipUi.snackbarText,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = if (controllerVisible) 136.dp else 36.dp),
    )

    TvPlayerEndPrompts(
        prompts = prompts,
        focus = focus,
        hasNextEpisode = playback.hasNextEpisode,
        activeEpisode = playback.activeEpisode,
        onPlayNextEpisode = episodeEnd::playNextEpisode,
        onSelectNextEpisodeSource = { option ->
            prompts.nextEpisodeUnavailable = null
            onPlayerEvent(PlayerState.Event.NextEpisodeSourceSelected(option.selection))
        },
        onCloseNextEpisodeUnavailable = onCloseNextEpisodeUnavailable,
        onWatchAgain = {
            episodeEnd.watchAgain(seekController::restartFromBeginning)
            onInteraction()
        },
        onRateTitle = episodeEnd::rateTitle,
        onManageSubscriptions = episodeEnd::manageSubscriptions,
        onExit = {
            exitState.request()
            prompts.hideAll()
            onPlayerEvent(PlayerState.Event.Back)
        },
        onInteraction = onInteraction,
    )

    TvPlayerInlineToast(
        text = stepSeekToast.text,
        icon = stepSeekToast.direction.toastIcon,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = if (controllerVisible) 136.dp else 36.dp),
    )

    TvPlayerInlineToast(
        text = volumeKeys.indicatorText,
        icon = Icons.AutoMirrored.Filled.VolumeUp,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 48.dp),
    )

    TvPlayerEpisodesStrip(
        visible = panels.isOpen(TvPlayerPanel.Episodes),
        episodes = playback.episodes,
        currentEpisodeIndex = playback.currentEpisodeIndex,
        selectedFocusRequester = focus.selectedEpisodes,
        animeId = state.animeId,
        posterUrl = state.posterUrl,
        modifier = Modifier.align(Alignment.BottomCenter),
        onEpisodeSelected = { number ->
            panels.close(PanelReturnFocusTarget.Episodes)
            onPlayerEvent(PlayerState.Event.EpisodeSelected(number))
            onInteraction()
        },
        onExitUp = { onExitPanelDown(PanelReturnFocusTarget.Episodes) },
    )
}
