package su.afk.yummy.tv.feature.player.ui.tv.view.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBlackBackdrop
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBufferingIndicator
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerDecoderCapabilityEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerDiagnosticsOverlay
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerKeepScreenOnEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerLifecycleEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerListenerEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerMediaItemEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressPollingEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerQualityAdaptationEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSpeedOptions
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSubtitleOverlay
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerTrackOption
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVideoEnhancementOverloadEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeEffect
import su.afk.yummy.tv.feature.player.ui.common.android.model.StepSeekDirection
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
import su.afk.yummy.tv.feature.player.ui.common.android.service.rememberPlayerPlaybackSessionClient
import su.afk.yummy.tv.feature.player.ui.common.android.toastIcon
import su.afk.yummy.tv.feature.player.ui.common.android.utils.toProgressSource
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerEndPromptCountdownEffect
import su.afk.yummy.tv.feature.player.ui.tv.model.PanelReturnFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.PlayerControlFocusTarget
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.tv.model.TvOpenSubtitlesActions
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerExitState
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanel
import su.afk.yummy.tv.feature.player.ui.tv.model.rememberTvPlayerFocusRequesters
import su.afk.yummy.tv.feature.player.ui.tv.model.rememberTvPlayerPanelsState
import su.afk.yummy.tv.feature.player.ui.tv.model.rememberTvPlayerVolumeKeysState
import su.afk.yummy.tv.feature.player.ui.tv.utils.tvPlayerContentScale
import su.afk.yummy.tv.feature.player.ui.tv.view.TvPlayerRecoveryHint
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import su.afk.yummy.tv.feature.player.ui.common.android.rememberRenderedQuality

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
            prompts.nextEpisodeUnavailable = nextEpisodeUnavailable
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
    val autoHide = rememberPlayerAutoHideController(
        hideDelay = state.controlsAutoHideSeconds.seconds,
        canHide = { !panels.isAnyOpen && !prompts.anyVisible && !recoveryHintVisible },
        onHide = { controllerVisible = false },
    )

    // Заявка авто-скипа на фокус «Пропустить»; исполняет и снимает TvPlayerFocusEffects.
    var skipFocusRequested by remember { mutableStateOf(false) }

    fun onInteraction() {
        controllerVisible = true
        when {
            panels.isAnyOpen || prompts.anyVisible || recoveryHintVisible -> autoHide.cancel()
            wantsPlay -> autoHide.schedule()
            else -> autoHide.cancel()
        }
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

    fun togglePanel(panel: TvPlayerPanel, returnFocusTarget: PanelReturnFocusTarget) {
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
    PlayerDecoderCapabilityEffect(player = player, onEvent = onPlayerEvent)

    PlayerVideoEnhancementOverloadEffect(
        player = player,
        enabled = state.videoEnhancementMode != VideoEnhancementMode.OFF &&
            !state.keepVideoEnhancementOnFrameDrops,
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
            if (!tutorialBlocksPlayback) wantsPlay = it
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
        onSkipFocusHandled = { skipFocusRequested = false },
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
        onRequestSkipFocus = { skipFocusRequested = true },
        onControllerVisibleChange = { controllerVisible = it },
        onSkipActiveSegment = { reportSelection -> skipActiveSegment(reportSelection) },
    )

    PlayerEndPromptCountdownEffect(
        promptState = prompts.nextEpisodePrompt,
        contentKey = episodeKey,
        onPromptStateChange = { prompts.nextEpisodePrompt = it },
        onFinished = episodeEnd::playNextEpisode,
    )

    BackHandler(enabled = panels.isAnyOpen || prompts.anyVisible || controllerVisible) {
        if (panels.isAnyOpen || prompts.anyVisible) {
            if (prompts.nextEpisodeUnavailable != null) closeNextEpisodeUnavailable()
            prompts.dismissNextEpisode()
            prompts.finalEpisodeActionPrompt = null
            panels.close(
                returnFocusTarget = when (panels.activePanel) {
                    TvPlayerPanel.Quality -> PanelReturnFocusTarget.Quality
                    TvPlayerPanel.Dubbing -> PanelReturnFocusTarget.Dubbing
                    TvPlayerPanel.Balancer -> PanelReturnFocusTarget.Balancer
                    TvPlayerPanel.Episodes -> PanelReturnFocusTarget.Episodes
                    TvPlayerPanel.PlayerSettings -> PanelReturnFocusTarget.PlayerSettings
                    TvPlayerPanel.Alloha -> PanelReturnFocusTarget.Alloha
                    null -> null
                },
            )
        } else {
            autoHide.cancel()
            controllerVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("player_view")
            .onPreviewKeyEvent { event ->
                // «Продвинутая» громкость меняет внутренний уровень плеера (±1%, 0–200%),
                // иначе — системную (если включён перехват). Без обеих настроек кнопки
                // уходят системе — поведение по умолчанию не меняем.
                if (!advancedVolumeEnabled && !state.tvPlayerVolumeKeysEnabled) {
                    return@onPreviewKeyEvent false
                }
                if (event.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent event.key == Key.VolumeUp ||
                        event.key == Key.VolumeDown
                }
                val up = when (event.key) {
                    Key.VolumeUp -> true
                    Key.VolumeDown -> false
                    else -> return@onPreviewKeyEvent false
                }
                if (advancedVolumeEnabled) {
                    volumeKeys.show(volumeController.stepBy(if (up) 1 else -1))
                } else {
                    val fraction = systemVolume.stepBy(if (up) 0.01f else -0.01f)
                    volumeKeys.show((fraction * 100f).roundToInt())
                }
                true
            },
    ) {
        // При выходе убираем SurfaceView из иерархии сразу: пока экран плеера доживает переход
        // назад, его слой с последним кадром иначе висит поверх возвращаемого экрана.
        if (!exitState.requested) {
            ContentFrame(
                player = player,
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                contentScale = tvPlayerContentScale(state.resizeMode, state.zoomLevel),
                keepContentOnReset = state.isPlaybackRecovering,
                shutter = {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties { canFocus = false },
            )
        }

        PlayerSubtitleOverlay(
            player = player,
            style = state.subtitleStyle,
            modifier = Modifier.fillMaxSize(),
        )

        if (state.showVideoDiagnostics) {
            PlayerDiagnosticsOverlay(
                player = player,
                fontSize = 15.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 96.dp, end = 8.dp),
            )
        }

        TvPlayerPointerOverlay(
            enabled = !panels.isAnyOpen && !prompts.anyVisible && !recoveryHintVisible,
            onClick = {
                if (controllerVisible) {
                    autoHide.cancel()
                    controllerVisible = false
                } else {
                    onInteraction()
                }
            },
        )

        PlayerBufferingIndicator(
            visible = isBuffering || showRecoveryIndicator,
            modifier = Modifier.align(Alignment.Center),
        )

        if (recoveryHintVisible) {
            TvPlayerRecoveryHint(
                onChangePlayer = if (playback.canChangePlayer) {
                    { togglePanel(TvPlayerPanel.Balancer, PanelReturnFocusTarget.Balancer) }
                } else {
                    null
                },
                onChangeDubbing = if (playback.canChangeDubbing) {
                    { togglePanel(TvPlayerPanel.Dubbing, PanelReturnFocusTarget.Dubbing) }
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
                onInteraction = ::onInteraction,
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
            onNextEpisode = {
                onPlayerEvent(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls))
            },
            onRateTitle = episodeEnd::rateTitle,
            onToggleQuality = {
                togglePanel(TvPlayerPanel.Quality, PanelReturnFocusTarget.Quality)
            },
            onToggleDubbing = {
                togglePanel(TvPlayerPanel.Dubbing, PanelReturnFocusTarget.Dubbing)
            },
            onToggleBalancer = {
                togglePanel(TvPlayerPanel.Balancer, PanelReturnFocusTarget.Balancer)
            },
            onToggleEpisodes = {
                togglePanel(TvPlayerPanel.Episodes, PanelReturnFocusTarget.Episodes)
            },
            onTogglePlayerSettings = {
                togglePanel(TvPlayerPanel.PlayerSettings, PanelReturnFocusTarget.PlayerSettings)
            },
            onToggleAlloha = {
                togglePanel(TvPlayerPanel.Alloha, PanelReturnFocusTarget.Alloha)
            },
        )

        TvPlayerPanelsHost(
            panels = panels,
            focus = focus,
            playback = playback,
            servers = state.servers?.streams?.keys?.toList().orEmpty(),
            selectedServer = state.servers?.selected,
            qualities = playback.qualityLabels,
            activeQuality = activeQuality,
            speeds = speeds,
            activeSpeed = activeSpeed,
            resizeMode = state.resizeMode,
            zoomLevel = state.zoomLevel,
            volumePercent = playerVolumePercent,
            showVolume = advancedVolumeEnabled,
            subtitleStyle = state.subtitleStyle,
            subtitleSyncOffsetMs = state.subtitleSyncOffsetMs,
            activeExternalSubtitleId = state.activeExternalSubtitle?.id,
            openSubtitlesAvailable = state.openSubtitlesAvailable,
            openSubtitles = state.openSubtitles,
            openSubtitlesActions = TvOpenSubtitlesActions(
                onOpened = { onPlayerEvent(PlayerState.Event.OpenSubtitlesSheetOpened) },
                onLanguageChange = { onPlayerEvent(PlayerState.Event.OpenSubtitlesLanguageChanged(it)) },
                onQueryChange = { onPlayerEvent(PlayerState.Event.OpenSubtitlesQueryChanged(it)) },
                onSeasonChange = { onPlayerEvent(PlayerState.Event.OpenSubtitlesSeasonChanged(it)) },
                onEpisodeChange = { onPlayerEvent(PlayerState.Event.OpenSubtitlesEpisodeChanged(it)) },
                onMediaTypeChange = { onPlayerEvent(PlayerState.Event.OpenSubtitlesMediaTypeChanged(it)) },
                onCandidateSelected = { onPlayerEvent(PlayerState.Event.OpenSubtitlesCandidateSelected(it)) },
                onSearchSubmit = { onPlayerEvent(PlayerState.Event.OpenSubtitlesSearchSubmitted) },
                onItemSelected = { item ->
                    onPlayerEvent(
                        PlayerState.Event.OpenSubtitlesTrackSelected(
                            item = item,
                            currentPosMs = player.currentPosition.coerceAtLeast(0L),
                        ),
                    )
                    onInteraction()
                },
            ),
            showStabilization = state.volumeStabilizationSupported,
            stabilizationEnabled = state.volumeStabilizationEnabled,
            videoEnhancementMode = state.videoEnhancementMode,
            showAdaptiveQuality = playback.qualityLabels.size > 1,
            adaptiveQualityEnabled = playback.adaptiveQuality,
            audioTrackNames = trackMenu.audioOptions.map(PlayerTrackOption::label),
            selectedAudioTrackIndex = trackMenu.selectedAudioIndex,
            // Пустой список прячет секцию дорожек: «Выкл» в опциях есть всегда, даже без субтитров.
            subtitleTrackNames = if (trackMenu.showSubtitleChoice) {
                trackMenu.subtitleOptions.map(PlayerTrackOption::label)
            } else {
                emptyList()
            },
            selectedSubtitleTrackIndex = trackMenu.selectedSubtitleIndex,
            onServerSelected = { server ->
                val position = player.currentPosition.coerceAtLeast(0L)
                reporter.saveProgress(position, progress.duration)
                onPlayerEvent(PlayerState.Event.ServerSelected(server, position))
                panels.close(PanelReturnFocusTarget.Quality)
                onInteraction()
            },
            onQualitySelected = { idx ->
                val position = player.currentPosition.coerceAtLeast(0L)
                reporter.saveProgress(position, progress.duration)
                onPlayerEvent(PlayerState.Event.QualitySelected(playback.qualityLabels[idx], position))
                panels.close(PanelReturnFocusTarget.Quality)
                onInteraction()
            },
            onDubbingSelected = { idx ->
                onDubbingSelected(idx, player.currentPosition)
                panels.close(PanelReturnFocusTarget.Dubbing)
                onInteraction()
            },
            onBalancerSelected = { idx ->
                onBalancerSelected(idx, player.currentPosition)
                panels.close(PanelReturnFocusTarget.Balancer)
                onInteraction()
            },
            onSpeedSelected = { idx ->
                onPlayerEvent(PlayerState.Event.SpeedSelected(speeds[idx]))
                onInteraction()
            },
            onResizeModeSelected = { mode ->
                onPlayerEvent(PlayerState.Event.ResizeModeSelected(mode))
                onInteraction()
            },
            onZoomLevelSelected = { level ->
                if (level != state.zoomLevel || state.resizeMode != PlayerResizeMode.ZOOM) {
                    onPlayerEvent(PlayerState.Event.ZoomLevelSelected(level))
                }
                onInteraction()
            },
            onVolumeChange = { volumeController.setPercent(it) },
            onSubtitleStyleChange = { onPlayerEvent(PlayerState.Event.SubtitleStyleChanged(it)) },
            onSubtitleSyncOffsetChange = {
                onPlayerEvent(PlayerState.Event.SubtitleSyncOffsetChanged(it))
                onInteraction()
            },
            onStabilizationChange = { onPlayerEvent(PlayerState.Event.VolumeStabilizationToggled(it)) },
            onVideoEnhancementModeChange = { onPlayerEvent(PlayerState.Event.VideoEnhancementModeSelected(it)) },
            onAdaptiveQualityChange = { onPlayerEvent(PlayerState.Event.AdaptiveQualityToggled(it)) },
            onAudioTrackSelected = { idx ->
                trackMenu.selectAudio(idx, player.currentPosition.coerceAtLeast(0L), onPlayerEvent)
                panels.close(PanelReturnFocusTarget.Alloha)
                onInteraction()
            },
            onSubtitleTrackSelected = { idx ->
                // Панель не закрываем: рядом настройки оформления, их удобно крутить на живых сабах.
                trackMenu.selectSubtitle(idx, player.currentPosition.coerceAtLeast(0L), onPlayerEvent)
                onInteraction()
            },
            onExitPanelDown = ::exitPanelDown,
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
            onCloseNextEpisodeUnavailable = ::closeNextEpisodeUnavailable,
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
            onInteraction = ::onInteraction,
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
            onExitUp = { exitPanelDown(PanelReturnFocusTarget.Episodes) },
        )
    }
}
