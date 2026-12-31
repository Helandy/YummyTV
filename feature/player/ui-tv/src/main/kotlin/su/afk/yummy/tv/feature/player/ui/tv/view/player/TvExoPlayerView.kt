package su.afk.yummy.tv.feature.player.ui.tv.view.player

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBlackBackdrop
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerKeepScreenOnEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerLifecycleEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerMediaItemEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSpeedOptions
import su.afk.yummy.tv.feature.player.ui.common.android.model.rememberPlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberDelayedRecoveryIndicator
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerAutoHideController
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerBufferingState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerCompletionTracker
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerMediaReadyState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerPlaybackKey
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSeekController
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSegmentSkipper
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSystemVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerTrackMenu
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.rememberRenderedQuality
import su.afk.yummy.tv.feature.player.ui.common.android.service.rememberPlayerPlaybackSessionClient
import su.afk.yummy.tv.feature.player.ui.common.android.utils.toProgressSource
import su.afk.yummy.tv.feature.player.ui.tv.model.PanelReturnFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.PlayerControlFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerExitState
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanel
import su.afk.yummy.tv.feature.player.ui.tv.model.rememberTvPlayerFocusRequesters
import su.afk.yummy.tv.feature.player.ui.tv.model.rememberTvPlayerPanelsState
import su.afk.yummy.tv.feature.player.ui.tv.model.rememberTvPlayerVolumeKeysState
import su.afk.yummy.tv.feature.player.ui.tv.view.player.exo.TvExoPlayerPanelsSection
import su.afk.yummy.tv.feature.player.ui.tv.view.player.exo.TvExoPlayerRuntimeEffects
import su.afk.yummy.tv.feature.player.ui.tv.view.player.exo.TvExoPlayerStatusOverlays
import su.afk.yummy.tv.feature.player.ui.tv.view.player.exo.TvExoPlayerVideoLayer
import su.afk.yummy.tv.feature.player.ui.tv.view.player.exo.handleTvPlayerVolumeKeyEvent
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

@OptIn(UnstableApi::class)
@Composable
internal fun TvExoPlayerView(
    state: PlayerState.State,
    playback: PlayerPlaybackUiState,
    streamUrl: String,
    restoreControlFocusTarget: PlayerControlFocusTarget?,
    exitState: TvPlayerExitState,
    tutorialBlocksPlayback: Boolean = false,
    nextEpisodeUnavailable: PlayerNextEpisodeUnavailable? = null,
    onNextEpisodeUnavailableShown: () -> Unit = {},
    onControlFocusRestored: () -> Unit,
    onDubbingSelected: (dubbingIndex: Int, currentPositionMs: Long) -> Unit,
    onBalancerSelected: (balancerIndex: Int, currentPositionMs: Long) -> Unit,
    onPlayerEvent: (PlayerState.Event) -> Unit,
) {
    val episodeKey = playback.activeIframeUrl
    val speeds = PlayerSpeedOptions.values
    val activeQuality = playback.activeQuality
    val activeSpeed = state.selectedSpeed.coerceAtLeast(0.1f)
    var wantsPlay by remember { mutableStateOf(true) }
    val playbackShouldPlay = wantsPlay && !tutorialBlocksPlayback
    val progress = rememberPlayerPlaybackProgressState()
    // Буфер нового стрима/серии считается с нуля (позиция приходит из polling-цикла).
    LaunchedEffect(streamUrl, episodeKey) { progress.bufferedProgress = 0f }
    var controllerVisible by remember { mutableStateOf(true) }
    val panels = rememberTvPlayerPanelsState()
    val prompts = rememberPlayerEndFlowState(episodeKey, streamUrl)
    LaunchedEffect(nextEpisodeUnavailable) {
        if (nextEpisodeUnavailable != null) {
            prompts.onNextEpisodeUnavailable(nextEpisodeUnavailable, playback)
            onNextEpisodeUnavailableShown()
        }
    }
    val skipUi = rememberPlayerSkipUiState(episodeKey)
    val stepSeekToast = rememberPlayerStepSeekToastState(
        streamUrl = streamUrl,
        toastDuration = TV_PLAYER_INLINE_TOAST_DURATION,
    )
    val focus = rememberTvPlayerFocusRequesters()
    val systemVolume = rememberPlayerSystemVolumeController()
    val volumeController = rememberPlayerVolumeController()
    val advancedVolumeEnabled = state.advancedPlayerVolumeEnabled
    val playerVolumeLevel by volumeController.volume.collectAsStateWithLifecycle()
    val playerVolumePercent = (playerVolumeLevel * 100f).roundToInt()
    val volumeKeys = rememberTvPlayerVolumeKeysState(
        indicatorDuration = TV_PLAYER_INLINE_TOAST_DURATION,
    )
    // Пока виден хинт восстановления, оверлей нельзя автоскрывать:
    // иначе фокус уйдёт на скрытый key-оверлей и кнопки хинта станут недостижимы
    val recoveryHintVisible = playback.showRecoveryHint
    val overlaysBlockingAutoHide = panels.isAnyOpen || prompts.anyVisible || recoveryHintVisible
    val autoHide = rememberPlayerAutoHideController(
        hideDelay = state.controlsAutoHideSeconds.seconds,
        canHide = { !overlaysBlockingAutoHide },
        onHide = { controllerVisible = false },
    )

    // Заявка авто-скипа на фокус «Пропустить»; исполняет и снимает TvPlayerFocusEffects.
    var skipFocusRequested by remember { mutableStateOf(false) }

    fun onInteraction() {
        controllerVisible = true
        if (!overlaysBlockingAutoHide && wantsPlay) autoHide.schedule() else autoHide.cancel()
    }

    LaunchedEffect(recoveryHintVisible) {
        if (recoveryHintVisible) autoHide.cancel()
    }

    val currentUrl = playback.playbackUrl

    val playbackSession = rememberPlayerPlaybackSessionClient()
    val player = playbackSession.player
    val isBuffering = rememberPlayerBufferingState(player)
    val showRecoveryIndicator = rememberDelayedRecoveryIndicator(state.isPlaybackRecovering)
    val playbackKey = rememberPlayerPlaybackKey(state, currentUrl)
    val isMediaReady = rememberPlayerMediaReadyState(player, playbackKey)

    val progressSource = remember(
        episodeKey,
        playback.activeEpisode,
        playback.activeVideoId,
        playback.activeBalancerName,
        playback.activeDubbing,
        playback.activeScreenshotUrl,
    ) {
        playback.toProgressSource()
    }
    val reporter = rememberPlayerProgressReporter(
        source = { progressSource },
        onEvent = onPlayerEvent,
    )

    // На ТВ уход в фон означает уход с плеера: выгружаем уже на ON_STOP.
    PlayerLifecycleEffect(
        player = player,
        reporter = reporter,
        fallbackDurationMs = { progress.duration },
        wantsPlay = { playbackShouldPlay },
        keepPlayingOnPause = { false },
        keepPlayingOnLeave = { false },
        releaseOnStop = true,
        onPaused = prompts::onPaused,
        // Отключаемся от сервиса сразу: в свёрнутом приложении экран плеера не уходит из
        // композиции, и привязанный контроллер держал бы сервис с плеером в памяти до возврата.
        onRelease = { playbackSession.stopPlaybackAndService(releaseConnection = true) },
    )

    PlayerMediaItemEffect(
        player = player,
        playbackKey = playbackKey,
        state = state,
        playback = playback,
        shouldPlay = { playbackShouldPlay },
    )

    if (player == null) {
        PlayerBlackBackdrop()
        return
    }

    PlayerKeepScreenOnEffect(
        player = player,
        ended = prompts.ended,
    )

    val trackMenu = rememberPlayerTrackMenu(player, state)

    // Туториал блокирует воспроизведение, не трогая wantsPlay: после закрытия видео стартует само.
    LaunchedEffect(player, playbackShouldPlay) {
        player.playWhenReady = playbackShouldPlay
    }

    LaunchedEffect(exitState.requested) {
        if (exitState.requested) {
            prompts.hideAll()
            autoHide.cancel()
            player.pause()
        }
    }
    val completionTracker = rememberPlayerCompletionTracker(
        contentKey = episodeKey,
        streamUrl = streamUrl,
        reporter = reporter,
        onEvent = onPlayerEvent,
    )

    val episodeEnd = PlayerEpisodeEndController(
        endFlow = prompts,
        completionTracker = completionTracker,
        reporter = reporter,
        progress = progress,
        playback = playback,
        autoPlayNextEpisode = state.autoPlayNextEpisode,
        nextEpisodeDelaySeconds = state.nextEpisodeSwitchDelaySeconds,
        onEvent = onPlayerEvent,
        isPromptSuppressed = { exitState.requested },
        onPromptShown = {
            controllerVisible = true
            panels.close()
            autoHide.cancel()
        },
        blocksActions = { exitState.requested },
        onActionStarted = { panels.close() },
    )

    val seekController = rememberPlayerSeekController(
        player = player,
        progress = progress,
        reporter = reporter,
        stepSeekToast = stepSeekToast,
        onEpisodeEnd = episodeEnd::onEpisodeEnd,
        onLeftEnd = prompts::onLeftEnd,
    )

    fun togglePanel(
        panel: TvPlayerPanel,
        returnFocusTarget: PanelReturnFocusTarget,
    ) {
        val opened = panels.toggle(panel)
        if (!opened) panels.pendingReturnFocusTarget = returnFocusTarget
        if (opened) autoHide.cancel() else onInteraction()
    }

    fun exitPanelDown(returnFocusTarget: PanelReturnFocusTarget) {
        panels.close(returnFocusTarget)
        onInteraction()
    }

    /** Диалог «серии нет» закрыт без перехода — фокус обратно на кнопку «следующая». */
    fun closeNextEpisodeUnavailable() {
        prompts.nextEpisodeUnavailable = null
        panels.pendingReturnFocusTarget = PanelReturnFocusTarget.NextEpisode
        onInteraction()
    }

    val skipper = rememberPlayerSegmentSkipper(
        player = player,
        skipUi = skipUi,
        seekController = seekController,
        progress = progress,
        isMediaReady = isMediaReady,
        skips = playback.activeSkips,
        onEvent = onPlayerEvent,
    )
    val activeSkip = skipper.activeSkip

    fun skipActiveSegment(reportSelection: Boolean = true) {
        if (skipper.activeSkip == null) return
        skipUi.highlightedSkipKey = null
        skipper.skip(reportSelection)
        onInteraction()
    }

    val masterUrl = playback.playbackUrl.takeIf { playback.videoHeightCap != null }
    val renderedQuality = rememberRenderedQuality(player, masterUrl, playback.activeQuality)

    TvExoPlayerRuntimeEffects(
        state = state,
        playback = playback,
        streamUrl = streamUrl,
        episodeKey = episodeKey,
        masterUrl = masterUrl,
        player = player,
        progress = progress,
        reporter = reporter,
        skipUi = skipUi,
        stepSeekToast = stepSeekToast,
        focus = focus,
        panels = panels,
        prompts = prompts,
        autoHide = autoHide,
        episodeEnd = episodeEnd,
        activeSkip = activeSkip,
        isMediaReady = isMediaReady,
        activeSpeed = activeSpeed,
        advancedVolumeEnabled = advancedVolumeEnabled,
        playerVolumeLevel = playerVolumeLevel,
        playbackShouldPlay = playbackShouldPlay,
        tutorialBlocksPlayback = tutorialBlocksPlayback,
        controllerVisible = controllerVisible,
        recoveryHintVisible = recoveryHintVisible,
        restoreControlFocusTarget = restoreControlFocusTarget,
        skipFocusRequested = skipFocusRequested,
        onWantsPlayChanged = { wantsPlay = it },
        onControllerVisibleChange = { controllerVisible = it },
        onRequestSkipFocus = { skipFocusRequested = true },
        onSkipFocusHandled = { skipFocusRequested = false },
        onSkipActiveSegment = ::skipActiveSegment,
        onControlFocusRestored = onControlFocusRestored,
        onCloseNextEpisodeUnavailable = ::closeNextEpisodeUnavailable,
        onPlayerEvent = onPlayerEvent,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("player_view")
            .onPreviewKeyEvent { event ->
                handleTvPlayerVolumeKeyEvent(
                    event = event,
                    advancedVolumeEnabled = advancedVolumeEnabled,
                    volumeKeysEnabled = state.tvPlayerVolumeKeysEnabled,
                    volumeController = volumeController,
                    systemVolume = systemVolume,
                    volumeKeys = volumeKeys,
                )
            },
    ) {
        TvExoPlayerVideoLayer(
            state = state,
            player = player,
            exitRequested = exitState.requested,
            pointerEnabled = !overlaysBlockingAutoHide,
            controllerVisible = controllerVisible,
            bufferingVisible = isBuffering || showRecoveryIndicator,
            onHideController = {
                autoHide.cancel()
                controllerVisible = false
            },
            onInteraction = ::onInteraction,
        )

        TvPlayerControlsOverlay(
            visible = controllerVisible,
            hidden = panels.isOpen(TvPlayerPanel.Episodes) && playback.episodes.isNotEmpty(),
            focus = focus,
            progress = progress,
            wantsPlay = playbackShouldPlay,
            playback = playback,
            animeTitle = state.animeTitle,
            activeSkip = activeSkip,
            autoSkipRemainingSeconds = skipUi.autoSkipRemainingSeconds(activeSkip?.key),
            autoSkipProgress = skipUi.autoSkipProgress(activeSkip?.key),
            showOpeningOnTimeline = state.showOpeningOnTimeline,
            highlightedSkipKey = skipUi.highlightedSkipKey,
            qualityCount = playback.qualityLabels.size,
            currentQualityLabel = renderedQuality.orEmpty(),
            adaptiveQuality = playback.adaptiveQuality,
            showAllohaButton = trackMenu.showAudioChoice,
            onPlayPause = { if (wantsPlay) player.pause() else player.play() },
            onSeekTo = seekController::seekTo,
            onInteraction = ::onInteraction,
            onSkipActiveSegment = { skipActiveSegment() },
            onStayAutoSkip = {
                activeSkip?.let { skipUi.cancelAutoSkip(it.key) }
                onInteraction()
            },
            onPrevEpisode = { onPlayerEvent(PlayerState.Event.PrevEpisode) },
            onNextEpisode = episodeEnd::requestNextEpisodeFromControls,
            onRateTitle = episodeEnd::rateTitle,
            onToggleQuality = { togglePanel(TvPlayerPanel.Quality, PanelReturnFocusTarget.Quality) },
            onToggleDubbing = { togglePanel(TvPlayerPanel.Dubbing, PanelReturnFocusTarget.Dubbing) },
            onToggleBalancer = { togglePanel(TvPlayerPanel.Balancer, PanelReturnFocusTarget.Balancer) },
            onToggleEpisodes = { togglePanel(TvPlayerPanel.Episodes, PanelReturnFocusTarget.Episodes) },
            onTogglePlayerSettings = {
                togglePanel(TvPlayerPanel.PlayerSettings, PanelReturnFocusTarget.PlayerSettings)
            },
            onToggleAlloha = { togglePanel(TvPlayerPanel.Alloha, PanelReturnFocusTarget.Alloha) },
        )

        TvExoPlayerPanelsSection(
            state = state,
            playback = playback,
            player = player,
            panels = panels,
            focus = focus,
            progress = progress,
            reporter = reporter,
            trackMenu = trackMenu,
            volumeController = volumeController,
            speeds = speeds,
            activeQuality = activeQuality,
            activeSpeed = activeSpeed,
            playerVolumePercent = playerVolumePercent,
            advancedVolumeEnabled = advancedVolumeEnabled,
            onDubbingSelected = onDubbingSelected,
            onBalancerSelected = onBalancerSelected,
            onPlayerEvent = onPlayerEvent,
            onInteraction = ::onInteraction,
            onExitPanelDown = ::exitPanelDown,
        )

        TvExoPlayerStatusOverlays(
            state = state,
            playback = playback,
            panels = panels,
            prompts = prompts,
            focus = focus,
            skipUi = skipUi,
            stepSeekToast = stepSeekToast,
            volumeKeys = volumeKeys,
            exitState = exitState,
            controllerVisible = controllerVisible,
            recoveryHintVisible = recoveryHintVisible,
            seekController = seekController,
            episodeEnd = episodeEnd,
            onTogglePanel = ::togglePanel,
            onExitPanelDown = ::exitPanelDown,
            onCloseNextEpisodeUnavailable = ::closeNextEpisodeUnavailable,
            onPlayerEvent = onPlayerEvent,
            onInteraction = ::onInteraction,
        )
    }
}
