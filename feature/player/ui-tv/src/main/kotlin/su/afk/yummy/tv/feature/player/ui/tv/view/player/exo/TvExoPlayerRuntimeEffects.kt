package su.afk.yummy.tv.feature.player.ui.tv.view.player.exo

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.media3.common.Player
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerAutoHideController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerDecoderCapabilityEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerListenerEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressPollingEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerQualityAdaptationEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVideoEnhancementOverloadEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeEffect
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerActiveSkip
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerEndPromptCountdownEffect
import su.afk.yummy.tv.feature.player.ui.tv.model.PlayerControlFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerFocusRequesters
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanelsState
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerAutoSkipEffect
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerFocusEffects

@Composable
internal fun TvExoPlayerRuntimeEffects(
    state: PlayerState.State,
    playback: PlayerPlaybackUiState,
    streamUrl: String,
    episodeKey: String,
    masterUrl: String?,
    player: Player,
    progress: PlayerPlaybackProgressState,
    reporter: PlayerProgressReporter,
    skipUi: PlayerSkipUiState,
    stepSeekToast: PlayerStepSeekToastState,
    focus: TvPlayerFocusRequesters,
    panels: TvPlayerPanelsState,
    prompts: PlayerEndFlowState,
    autoHide: PlayerAutoHideController,
    episodeEnd: PlayerEpisodeEndController,
    activeSkip: PlayerActiveSkip?,
    isMediaReady: Boolean,
    activeSpeed: Float,
    advancedVolumeEnabled: Boolean,
    playerVolumeLevel: Float,
    playbackShouldPlay: Boolean,
    tutorialBlocksPlayback: Boolean,
    controllerVisible: Boolean,
    recoveryHintVisible: Boolean,
    restoreControlFocusTarget: PlayerControlFocusTarget?,
    skipFocusRequested: Boolean,
    onWantsPlayChanged: (Boolean) -> Unit,
    onControllerVisibleChange: (Boolean) -> Unit,
    onRequestSkipFocus: () -> Unit,
    onSkipFocusHandled: () -> Unit,
    onSkipActiveSegment: (Boolean) -> Unit,
    onControlFocusRestored: () -> Unit,
    onCloseNextEpisodeUnavailable: () -> Unit,
    onPlayerEvent: (PlayerState.Event) -> Unit,
) {
    PlayerDecoderCapabilityEffect(player = player, onEvent = onPlayerEvent)

    PlayerVideoEnhancementOverloadEffect(
        player = player,
        enabled = state.videoEnhancementMode != VideoEnhancementMode.OFF &&
            !state.keepVideoEnhancementOnFrameDrops,
        disableOn1080p = state.disableVideoEnhancementOn1080p,
        onEvent = onPlayerEvent,
    )

    PlayerQualityAdaptationEffect(
        streamUrl = streamUrl,
        player = player,
        enabled = playback.adaptiveQuality,
        qualities = playback.qualityLabels,
        activeQuality = playback.activeQuality,
        ceilingHeight = playback.adaptiveCeilingHeight,
        masterUrl = masterUrl,
        onEvent = onPlayerEvent,
    )

    PlayerListenerEffect(
        player = player,
        skipUi = skipUi,
        stepSeekToast = stepSeekToast,
        fallbackDurationMs = { progress.duration },
        wantsPlay = { playbackShouldPlay },
        onWantsPlayChanged = {
            if (!tutorialBlocksPlayback) onWantsPlayChanged(it)
        },
        autoHide = { schedule -> if (schedule) autoHide.schedule() else autoHide.cancel() },
        onEpisodeEnd = episodeEnd::onEpisodeEnd,
        onEvent = onPlayerEvent,
    )

    LaunchedEffect(player, activeSpeed) {
        player.setPlaybackSpeed(activeSpeed)
    }

    PlayerVolumeEffect(
        player = player,
        advancedVolumeEnabled = advancedVolumeEnabled,
        volumeLevel = playerVolumeLevel,
    )

    PlayerProgressPollingEffect(
        player = player,
        progress = progress,
        reporter = reporter,
        episodeKey = episodeKey,
        onPositionAtEnd = episodeEnd::onEpisodeEnd,
    )

    TvPlayerFocusEffects(
        focus = focus,
        panels = panels,
        prompts = prompts,
        controllerVisible = controllerVisible,
        recoveryHintVisible = recoveryHintVisible,
        tutorialActive = state.tvControlsTutorialReady && state.showTvControlsTutorial,
        restoreControlFocusTarget = restoreControlFocusTarget,
        skipFocusRequested = skipFocusRequested,
        onSkipFocusHandled = onSkipFocusHandled,
        onControlFocusRestored = onControlFocusRestored,
    )

    TvPlayerAutoSkipEffect(
        activeSkip = activeSkip,
        isMediaReady = isMediaReady,
        autoSkipOpeningsEndings = state.autoSkipOpeningsEndings,
        delaySeconds = state.autoSkipDelaySeconds,
        isPlaying = playbackShouldPlay,
        skipUi = skipUi,
        autoHide = autoHide,
        onRequestSkipFocus = onRequestSkipFocus,
        onControllerVisibleChange = onControllerVisibleChange,
        onSkipActiveSegment = onSkipActiveSegment,
    )

    PlayerEndPromptCountdownEffect(
        promptState = prompts.nextEpisodePrompt,
        contentKey = episodeKey,
        onPromptStateChange = { prompts.nextEpisodePrompt = it },
        onFinished = episodeEnd::playNextEpisode,
    )

    BackHandler(enabled = panels.isAnyOpen || prompts.anyVisible || controllerVisible) {
        if (panels.isAnyOpen || prompts.anyVisible) {
            if (prompts.nextEpisodeUnavailable != null) onCloseNextEpisodeUnavailable()
            prompts.dismissNextEpisode()
            prompts.finalEpisodeActionPrompt = null
            panels.close(returnFocusTarget = panels.activePanel.toReturnFocusTarget())
        } else {
            autoHide.cancel()
            onControllerVisibleChange(false)
        }
    }
}
