package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerDecoderCapabilityEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerListenerEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressPollingEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerQualityAdaptationEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSeekController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSegmentSkipper
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVideoEnhancementOverloadEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeEffect
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerActiveSkip
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerAutoSkipEffect
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerEndPromptCountdownEffect
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.pip.MobilePlayerPipSession
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerPipEffect
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun MobilePlayerRuntimeEffects(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    streamUrl: String,
    masterUrl: String?,
    player: Player,
    activity: Activity?,
    pipSession: MobilePlayerPipSession,
    progress: PlayerPlaybackProgressState,
    reporter: PlayerProgressReporter,
    skipUi: PlayerSkipUiState,
    skipper: PlayerSegmentSkipper,
    activeSkip: PlayerActiveSkip?,
    stepSeekToast: PlayerStepSeekToastState,
    endFlow: PlayerEndFlowState,
    episodeEnd: PlayerEpisodeEndController,
    seekController: PlayerSeekController,
    overlay: MobilePlayerOverlayController,
    gestures: MobilePlayerGestureController,
    videoTransform: MobileVideoTransform,
    transformScopeKey: String,
    effectiveSpeed: Float,
    playbackShouldPlay: Boolean,
    tutorialBlocksPlayback: Boolean,
    isInPictureInPictureMode: Boolean,
    advancedVolumeEnabled: Boolean,
    playerVolumeLevel: Float,
    episodesHandleVisible: Boolean,
    episodesExpanded: Boolean,
    onEpisodesExpandedChange: (Boolean) -> Unit,
    onWantsPlayChanged: (Boolean) -> Unit,
    onCloseTrackSheet: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    PlayerDecoderCapabilityEffect(player = player, onEvent = onEvent)

    PlayerVideoEnhancementOverloadEffect(
        player = player,
        enabled = state.videoEnhancementMode != VideoEnhancementMode.OFF &&
            !state.keepVideoEnhancementOnFrameDrops,
        disableOn1080p = state.disableVideoEnhancementOn1080p,
        onEvent = onEvent,
    )

    PlayerQualityAdaptationEffect(
        streamUrl = streamUrl,
        player = player,
        enabled = ui.adaptiveQuality,
        qualities = ui.qualityLabels,
        activeQuality = ui.activeQuality,
        ceilingHeight = ui.adaptiveCeilingHeight,
        masterUrl = masterUrl,
        onEvent = onEvent,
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
        autoHide = { schedule -> if (schedule) overlay.scheduleHide() else overlay.cancelHide() },
        onEpisodeEnd = episodeEnd::onEpisodeEnd,
        onEvent = onEvent,
    )
    MobilePlayerPipEffect(
        player = player,
        activity = activity,
        pipSession = pipSession,
        seekController = seekController,
    )

    LaunchedEffect(isInPictureInPictureMode) {
        if (isInPictureInPictureMode) {
            overlay.visible = false
            endFlow.hideAll()
            gestures.resetForPictureInPicture()
            onCloseTrackSheet()
            overlay.cancelHide()
            stepSeekToast.clear()
        }
    }

    LaunchedEffect(transformScopeKey) {
        gestures.endTransformGesture()
        gestures.liveVideoTransform = videoTransform
    }

    LaunchedEffect(ui.activeIframeUrl) {
        onCloseTrackSheet()
    }

    PlayerEndPromptCountdownEffect(
        promptState = endFlow.nextEpisodePrompt,
        contentKey = ui.activeIframeUrl,
        onPromptStateChange = { endFlow.nextEpisodePrompt = it },
        onFinished = episodeEnd::playNextEpisode,
    )

    LaunchedEffect(episodesHandleVisible, overlay.visible, isInPictureInPictureMode) {
        if (!episodesHandleVisible || !overlay.visible || isInPictureInPictureMode) onEpisodesExpandedChange(false)
    }

    BackHandler(enabled = episodesExpanded && !isInPictureInPictureMode) {
        onEpisodesExpandedChange(false)
        overlay.show()
    }

    BackHandler(enabled = endFlow.anyVisible && !isInPictureInPictureMode) {
        endFlow.dismissNextEpisode()
        endFlow.finalEpisodeActionPrompt = null
        endFlow.nextEpisodeUnavailable = null
        overlay.show()
    }

    LaunchedEffect(videoTransform) {
        if (!gestures.transformGestureActive) {
            gestures.liveVideoTransform = videoTransform
        }
    }

    LaunchedEffect(player, effectiveSpeed, playbackShouldPlay) {
        player.setPlaybackSpeed(effectiveSpeed)
        player.playWhenReady = playbackShouldPlay
        pipSession.setPlaying(playbackShouldPlay, activity)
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
        episodeKey = ui.activeIframeUrl,
        onPositionAtEnd = episodeEnd::onEpisodeEnd,
    )

    PlayerAutoSkipEffect(
        activeSkip = activeSkip,
        autoSkipOpeningsEndings = state.autoSkipOpeningsEndings,
        delaySeconds = state.autoSkipDelaySeconds,
        isPlaying = playbackShouldPlay,
        skipUi = skipUi,
        onSkipActiveSegment = { skipper.skip(reportSelection = false) },
        onActivated = {
            // Кнопка пропуска живёт только с панелью: открываем её на время отсчёта.
            if (!isInPictureInPictureMode && !tutorialBlocksPlayback) {
                overlay.visible = true
                overlay.cancelHide()
            }
        },
        onManualWindow = { delay(5.seconds) },
        onCompleted = { overlay.scheduleHide() },
    )
}
