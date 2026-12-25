package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.utils.cast.CastSupport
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
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSubtitleOverlay
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerTrackOption
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVideoEnhancementOverloadEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeEffect
import su.afk.yummy.tv.feature.player.ui.common.android.model.StepSeekDirection
import su.afk.yummy.tv.feature.player.ui.common.android.model.rememberPlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberDelayedRecoveryIndicator
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerBufferingState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerCompletionTracker
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerMediaReadyState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerPlaybackKey
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSeekController
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSegmentSkipper
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSleepTimer
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSystemVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerTrackMenu
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.service.rememberPlayerMediaController
import su.afk.yummy.tv.feature.player.ui.common.android.utils.hasOtherSource
import su.afk.yummy.tv.feature.player.ui.common.android.utils.isVisible
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerContentScale
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerFinalEpisodePrimaryLabel
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerFinalEpisodePromptSubtitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerFinalEpisodePromptTitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodePromptTitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailablePrimaryLabel
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailableSecondaryLabel
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailableSubtitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerNextEpisodeUnavailableTitle
import su.afk.yummy.tv.feature.player.ui.common.android.utils.toProgressSource
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerAutoSkipEffect
import su.afk.yummy.tv.feature.player.ui.common.android.view.PlayerEndPromptCountdownEffect
import su.afk.yummy.tv.feature.player.ui.mobile.cast.MobileCastingIndicator
import su.afk.yummy.tv.feature.player.ui.mobile.cast.rememberMobileCastConnectionState
import su.afk.yummy.tv.feature.player.ui.mobile.cast.stopCasting
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerKeyAction
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuActions
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuModel
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVerticalGestureZone
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberMobilePlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberMobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.pip.MobilePlayerPipController
import su.afk.yummy.tv.feature.player.ui.mobile.utils.gestureIcon
import su.afk.yummy.tv.feature.player.ui.mobile.utils.toGesturePercentText
import su.afk.yummy.tv.feature.player.ui.mobile.utils.toMobilePlayerKeyAction
import su.afk.yummy.tv.feature.player.ui.mobile.view.tutorial.MobilePlayerGestureTutorial
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.presentation.R
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import su.afk.yummy.tv.feature.player.ui.common.android.rememberRenderedQuality

/** Высота горизонтальной ленты серий: карточка 16:9 шириной 150dp, подпись и отступ. */
private val EPISODES_STRIP_HEIGHT = 128.dp

@OptIn(UnstableApi::class)
@Composable
internal fun MobileNativePlayerAndroid(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    streamUrl: String,
    videoTransform: MobileVideoTransform,
    onVideoTransformChanged: (MobileVideoTransform) -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
    nextEpisodeUnavailable: PlayerNextEpisodeUnavailable? = null,
    onNextEpisodeUnavailableShown: () -> Unit = {},
    episodesExpanded: Boolean,
    onEpisodesExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { MobilePlayerPipController.findActivity(context) }
    val supportsPictureInPicture = remember(context) { MobilePlayerPipController.canEnter(context) }
    val isInPictureInPictureMode = MobilePlayerPipController.isInPictureInPictureMode
    val tutorialBlocksPlayback = state.mobileTutorialBlocksPlayback
    // Кнопка «Серии» в ряду управления раскрывает горизонтальную ленту поверх видео в обоих режимах.
    val episodesHandleVisible = ui.episodes.isNotEmpty()
    val episodesStripVisible = episodesHandleVisible && episodesExpanded
    val overlayExtraBottom = if (episodesStripVisible) EPISODES_STRIP_HEIGHT else 0.dp
    val tutorialVisible =
        state.mobileGestureTutorialReady &&
            state.showMobileGestureTutorial &&
            !isInPictureInPictureMode
    val pipSession = remember { MobilePlayerPipController.createSession() }
    val selectedSpeed = state.selectedSpeed
    // Новая серия/стрим начинают со значений из state (позиция возобновления).
    val progress = rememberPlayerPlaybackProgressState(
        ui.activeIframeUrl,
        streamUrl,
        initialPositionMs = state.playbackPositionMs.takeIf { it > 0L } ?: state.resumeFromMs,
        initialDurationMs = state.playbackDurationMs,
    )
    var trackSheetOpen by remember { mutableStateOf(false) }
    // Шторка настроек дорожек открывается на том табе, который юзер выбрал в прошлый раз,
    // пока открыт этот экран плеера (и переживает поворот). Недоступный таб шторка сама
    // откатит на первый.
    var settingsTrackTab by rememberSaveable { mutableStateOf(MobilePlayerTrackSettingsTab.Dubbing) }
    var settingsMenuOpen by remember { mutableStateOf(false) }
    // Страница, на которой открыть меню: шестерёнка - главный список, кнопка скорости - сразу «Скорость».
    var settingsMenuPage by remember { mutableStateOf(MobilePlayerSettingsPage.Root) }
    var orientationSheetOpen by remember { mutableStateOf(false) }
    var wantsPlay by remember { mutableStateOf(true) }
    // Замок управления: гасит жесты и панели, чтобы свайп к статус-бару не перематывал видео.
    var locked by rememberSaveable { mutableStateOf(false) }
    var unlockTouchToken by remember { mutableIntStateOf(0) }
    var unlockVisible by remember { mutableStateOf(false) }
    LaunchedEffect(unlockVisible, unlockTouchToken) {
        if (unlockVisible) {
            delay(MOBILE_PLAYER_UNLOCK_VISIBLE_DURATION)
            unlockVisible = false
        }
    }
    LaunchedEffect(locked) {
        if (!locked) unlockVisible = false
    }
    val endFlow = rememberPlayerEndFlowState(ui.activeIframeUrl, streamUrl)
    LaunchedEffect(nextEpisodeUnavailable) {
        if (nextEpisodeUnavailable != null) {
            endFlow.nextEpisodeUnavailable = nextEpisodeUnavailable
            onNextEpisodeUnavailableShown()
        }
    }
    val skipUi = rememberPlayerSkipUiState(ui.activeIframeUrl)
    val currentUrl = ui.playbackUrl
    val playbackConfigKey = rememberPlayerPlaybackKey(state, currentUrl)
    val mediaController = rememberPlayerMediaController()
    val castSupported = remember(context) { CastSupport.isSupported(context) }
    val castConnection = rememberMobileCastConnectionState()
    // Пока идёт Cast-сессия, локальный экран остаётся как есть (таймлайн/контролы видны) - сворачивать
    // в PiP незачем: видео и так уходит на приёмник, а не рендерится в локальном окне.
    SideEffect {
        pipSession.setEnabled(
            state.pictureInPictureEnabled && !tutorialBlocksPlayback && !castConnection.isCasting,
        )
    }
    val systemVolume = rememberPlayerSystemVolumeController()
    val volumeController = rememberPlayerVolumeController()
    val advancedVolumeEnabled = state.advancedPlayerVolumeEnabled
    val playerVolumeLevel by volumeController.volume.collectAsStateWithLifecycle()
    val playerVolumePercent = (playerVolumeLevel * 100f).roundToInt()

    val stepSeekToast = rememberPlayerStepSeekToastState(
        streamUrl = streamUrl,
        toastDuration = MOBILE_PLAYER_SEEK_TOAST_DURATION,
    )
    // Пока виден хинт восстановления, оверлей не автоскрываем:
    // кнопки «Сменить плеер/озвучку» и контролы должны оставаться на экране
    val recoveryHintVisible = ui.showRecoveryHint && !isInPictureInPictureMode
    val overlay = rememberMobilePlayerOverlayController(
        hideDelay = state.controlsAutoHideSeconds.seconds,
        canHide = {
            wantsPlay &&
                !trackSheetOpen &&
                !settingsMenuOpen &&
                !orientationSheetOpen &&
                !episodesExpanded &&
                !progress.isSeeking &&
                !recoveryHintVisible &&
                !tutorialBlocksPlayback &&
                !castConnection.isCasting
        },
        wantsPlay = { wantsPlay },
        isPromptVisible = { endFlow.anyVisible },
    )

    LaunchedEffect(recoveryHintVisible) {
        if (recoveryHintVisible) {
            overlay.cancelHide()
            overlay.visible = true
        }
    }

    // Видео-области при касте всё равно нет (кадры уходят на приёмник) - таймлайн и контролы
    // не должны прятаться сами по себе, иначе экран останется пустым без единой подсказки.
    LaunchedEffect(castConnection.isCasting) {
        if (castConnection.isCasting) {
            overlay.cancelHide()
            overlay.visible = true
        }
    }
    val gestures = rememberMobilePlayerGestureController(
        activity = activity,
        initialTransform = videoTransform,
        volumeLevelProvider = {
            if (advancedVolumeEnabled) {
                volumeController.volume.value
            } else {
                systemVolume.currentFraction()
            }
        },
        onVolumeChanged = { level ->
            if (advancedVolumeEnabled) {
                volumeController.setPercent((level * 100f).roundToInt())
            } else {
                systemVolume.setFraction(level)
            }
        },
        onGestureStart = { overlay.cancelHide() },
        onVideoTransformChanged = onVideoTransformChanged,
    )
    val effectiveSpeed = if (gestures.isSpeedBoosted) MOBILE_PLAYER_SPEED_BOOST else selectedSpeed
    val playbackShouldPlay = wantsPlay && !tutorialBlocksPlayback
    val transformScopeKey = remember(state.animeId, state.animeTitle, ui.activeBalancerName) {
        "${state.animeId}|${state.animeTitle}|${ui.activeBalancerName}"
    }

    DisposableEffect(pipSession) {
        MobilePlayerPipController.registerSession(pipSession)
        onDispose {
            MobilePlayerPipController.unregisterSession(pipSession)
        }
    }

    val player = mediaController
    PlayerKeepScreenOnEffect(
        player = player,
        ended = endFlow.ended,
    )

    val isBuffering = rememberPlayerBufferingState(player)
    val showRecoveryIndicator = rememberDelayedRecoveryIndicator(state.isPlaybackRecovering)
    val isMediaReady = rememberPlayerMediaReadyState(player, playbackConfigKey)

    PlayerMediaItemEffect(
        player = player,
        playbackKey = playbackConfigKey,
        state = state,
        playback = ui,
        shouldPlay = { playbackShouldPlay },
    )

    if (player == null) {
        PlayerBlackBackdrop()
        return
    }

    val trackMenu = rememberPlayerTrackMenu(player, state)
    val sleepTimer = rememberPlayerSleepTimer(player = player, onElapsed = { overlay.show() })

    LaunchedEffect(tutorialBlocksPlayback, isInPictureInPictureMode, player) {
        if (tutorialBlocksPlayback) {
            player.pause()
            overlay.visible = false
            overlay.cancelHide()
            trackSheetOpen = false
            endFlow.hideAll()
            gestures.resetForPictureInPicture()
        }
    }

    val progressSource = remember(player, ui) {
        ui.toProgressSource()
    }
    // Позицию в progress пишут общий поллинг и перемотка, репортер только отчитывается во VM.
    val reporter = rememberPlayerProgressReporter(
        source = { progressSource },
        onEvent = onEvent,
    )
    val completionTracker = rememberPlayerCompletionTracker(
        contentKey = ui.activeIframeUrl,
        streamUrl = streamUrl,
        reporter = reporter,
        onEvent = onEvent,
    )

    val episodeEnd = PlayerEpisodeEndController(
        endFlow = endFlow,
        completionTracker = completionTracker,
        reporter = reporter,
        progress = progress,
        playback = ui,
        autoPlayNextEpisode = state.autoPlayNextEpisode,
        nextEpisodeDelaySeconds = state.nextEpisodeSwitchDelaySeconds,
        onEvent = onEvent,
        isPromptSuppressed = { isInPictureInPictureMode },
        onPromptShown = {
            overlay.visible = false
            trackSheetOpen = false
            overlay.cancelHide()
        },
    )

    val seekController = rememberPlayerSeekController(
        player = player,
        progress = progress,
        reporter = reporter,
        stepSeekToast = stepSeekToast,
        onEpisodeEnd = episodeEnd::onEpisodeEnd,
        onLeftEnd = endFlow::onLeftEnd,
    )

    fun watchAgain() {
        episodeEnd.watchAgain(seekController::restartFromBeginning)
        overlay.show()
    }

    fun exitPlayer() {
        endFlow.hideAll()
        onEvent(PlayerState.Event.Back)
    }

    // Объявлен раньше PlayerListenerEffect и MobilePlayerPipEffect, поэтому освобождается после них:
    // clearMediaItems()/stop() идут уже без слушателя, иначе пустой плейлист выглядит концом серии.
    PlayerLifecycleEffect(
        player = player,
        reporter = reporter,
        fallbackDurationMs = { progress.duration },
        wantsPlay = { playbackShouldPlay },
        // Каст продолжает играть на приёмнике независимо от PiP - фон телефона тут ни при чём.
        keepPlayingOnPause = {
            pipSession.shouldKeepPlayingOnPause() || castConnection.isCasting
        },
        keepPlayingOnLeave = pipSession::shouldKeepPlayingOnPause,
        releaseOnStop = false,
        onPaused = endFlow::onPaused,
        onRelease = {
            player.clearMediaItems()
            player.stop()
        },
    )

    val masterUrl = ui.playbackUrl.takeIf { ui.videoHeightCap != null }
    val renderedQuality = rememberRenderedQuality(player, masterUrl, ui.activeQuality)
    PlayerDecoderCapabilityEffect(player = player, onEvent = onEvent)

    PlayerVideoEnhancementOverloadEffect(
        player = player,
        enabled = state.videoEnhancementMode != VideoEnhancementMode.OFF &&
            !state.keepVideoEnhancementOnFrameDrops,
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
            if (!tutorialBlocksPlayback) wantsPlay = it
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
            trackSheetOpen = false
            overlay.cancelHide()
            stepSeekToast.clear()
        }
    }

    LaunchedEffect(transformScopeKey) {
        gestures.endTransformGesture()
        gestures.liveVideoTransform = videoTransform
    }

    LaunchedEffect(ui.activeIframeUrl) {
        trackSheetOpen = false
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

    val skipper = rememberPlayerSegmentSkipper(
        player = player,
        skipUi = skipUi,
        seekController = seekController,
        progress = progress,
        isMediaReady = isMediaReady,
        skips = ui.activeSkips,
        onEvent = onEvent,
    )
    val activeSkip = skipper.activeSkip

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

    // Корень держит фокус, чтобы клавиатура управляла плеером без предварительного клика.
    val keyboardFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { keyboardFocusRequester.requestFocus() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("player_view")
            .background(Color.Black)
            .onSizeChanged { gestures.playerSize = it }
            .focusRequester(keyboardFocusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (isInPictureInPictureMode || tutorialBlocksPlayback) return@onKeyEvent false
                when (event.toMobilePlayerKeyAction()) {
                    MobilePlayerKeyAction.PlayPause -> {
                        if (wantsPlay) player.pause() else player.play()
                    }

                    MobilePlayerKeyAction.SeekBackward ->
                        seekController.stepSeek(StepSeekDirection.Backward)

                    MobilePlayerKeyAction.SeekForward ->
                        seekController.stepSeek(StepSeekDirection.Forward)

                    null -> return@onKeyEvent false
                }
                overlay.show()
                true
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            ContentFrame(
                player = player,
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                contentScale = playerContentScale(state.resizeMode, state.zoomLevel),
                keepContentOnReset = state.isPlaybackRecovering,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // В PiP кадр целиком: сдвиг зума посчитан в пикселях полноэкранного плеера
                        // и в маленьком окне увёл бы картинку за край.
                        if (isInPictureInPictureMode) return@graphicsLayer
                        scaleX = gestures.liveVideoTransform.scale
                        scaleY = gestures.liveVideoTransform.scale
                        translationX = gestures.liveVideoTransform.offset.x
                        translationY = gestures.liveVideoTransform.offset.y
                    },
                shutter = {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                    )
                },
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
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 96.dp, end = 8.dp),
            )
        }

        MobilePlayerGestureLayer(
            enabled = !isInPictureInPictureMode && !tutorialBlocksPlayback,
            locked = locked,
            onTap = {
                if (locked) {
                    unlockVisible = true
                    unlockTouchToken++
                } else if (!castConnection.isCasting) {
                    overlay.toggle()
                }
            },
            onDoubleTap = seekController::stepSeek,
            onTransformStart = gestures::startTransformGesture,
            onTransform = gestures::applyVideoTransform,
            onTransformEnd = gestures::finishTransformGesture,
            onVerticalDragStart = gestures::startVerticalGesture,
            onVerticalDrag = gestures::applyVerticalGesture,
            onVerticalDragEnd = gestures::endVerticalGesture,
            onLongPressStart = gestures::startSpeedBoost,
            onLongPressEnd = gestures::endSpeedBoost,
        )

        MobilePlayerTopBar(
            title = state.animeTitle,
            episode = ui.activeEpisode,
            dubbing = ui.activeDubbingLabel,
            playerName = ui.activeBalancerLabel,
            isDownloaded = ui.isDownloaded,
            episodeFlags = ui.activeEpisodeFlags,
            onBack = {
                if (activity == null || !MobilePlayerPipController.enterOnBack(activity)) {
                    onEvent(PlayerState.Event.Back)
                }
            },
            visible = overlay.visible && !locked && !isInPictureInPictureMode && !tutorialBlocksPlayback,
        )

        if (overlay.visible && !locked && !isInPictureInPictureMode && !tutorialBlocksPlayback) {
            MobilePlayerCenterControls(
                wantsPlay = wantsPlay,
                hasPrevEpisode = ui.hasPrevEpisode,
                onPlayPause = {
                    if (wantsPlay) player.pause() else player.play()
                    overlay.show()
                },
                onPrevEpisode = { onEvent(PlayerState.Event.PrevEpisode) },
                onNextEpisode = {
                    endFlow.hideAll()
                    onEvent(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls))
                },
                loading = isBuffering || showRecoveryIndicator,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Поверх жестов и кнопок: иначе тёмная подложка play/pause гасит индикатор.
        PlayerBufferingIndicator(
            visible = isBuffering || showRecoveryIndicator,
            modifier = Modifier.align(Alignment.Center),
        )

        MobilePlayerOverlay(
            modifier = Modifier.align(Alignment.BottomCenter),
            visible = overlay.visible && !locked && !isInPictureInPictureMode && !tutorialBlocksPlayback,
            progress = progress,
            openingStartMs = ui.activeSkips.opening?.startMs?.takeIf { state.showOpeningOnTimeline },
            openingEndMs = ui.activeSkips.opening?.endMs?.takeIf { state.showOpeningOnTimeline },
            onSeekChange = { value ->
                progress.isSeeking = true
                progress.seekProgress = value
                overlay.visible = true
                overlay.cancelHide()
            },
            onSeekFinished = {
                val duration = progress.duration
                if (duration > 0) {
                    val newPosition = (progress.seekProgress * duration).toLong().coerceIn(0L, duration)
                    seekController.seekTo(newPosition)
                }
                progress.isSeeking = false
                overlay.show()
            },
            showQuality = ui.qualityLabels.isNotEmpty(),
            onQuality = {
                endFlow.hideAll()
                settingsMenuPage = MobilePlayerSettingsPage.Quality
                settingsMenuOpen = true
                overlay.visible = true
                overlay.cancelHide()
            },
            onSpeed = {
                endFlow.hideAll()
                settingsMenuPage = MobilePlayerSettingsPage.Speed
                settingsMenuOpen = true
                overlay.visible = true
                overlay.cancelHide()
            },
            onDubbing = {
                endFlow.hideAll()
                trackSheetOpen = true
                overlay.visible = true
                overlay.cancelHide()
            },
            onOrientation = {
                orientationSheetOpen = true
                overlay.cancelHide()
            },
            onLock = {
                locked = true
                overlay.cancelHide()
                overlay.visible = false
            },
            onSettings = {
                endFlow.hideAll()
                settingsMenuPage = MobilePlayerSettingsPage.Root
                settingsMenuOpen = true
                overlay.visible = true
                overlay.cancelHide()
            },
            episodesAvailable = episodesHandleVisible,
            episodesExpanded = episodesExpanded,
            episodesStripVisible = episodesStripVisible,
            onEpisodesExpandedChange = { expanded ->
                onEpisodesExpandedChange(expanded)
                if (expanded) overlay.cancelHide() else overlay.show()
            },
            episodesStrip = {
                MobilePlayerEpisodesStrip(
                    episodes = ui.episodes,
                    currentEpisodeIndex = ui.currentEpisodeIndex,
                    animeId = state.animeId,
                    posterUrl = state.posterUrl,
                    onEpisodeSelected = { number ->
                        onEpisodesExpandedChange(false)
                        onEvent(PlayerState.Event.EpisodeSelected(number))
                        overlay.show()
                    },
                )
            },
        )

        // State без делегата: значение читается только в offset {} (фаза раскладки). Чтение через `by`
        // в композиции перекомпоновывало бы весь MobileNativePlayer на каждом кадре 220-мс анимации,
        // что давало микро-лаг при открытии/закрытии ленты серий.
        val skipButtonBottomPadding = animateDpAsState(
            targetValue = if (overlay.visible && !isInPictureInPictureMode) {
                132.dp + (if (episodesStripVisible) EPISODES_STRIP_HEIGHT else 0.dp)
            } else {
                36.dp
            },
            animationSpec = tween(durationMillis = 220),
            label = "skipButtonBottomPadding",
        )

        MobilePlayerSkipButton(
            skip = activeSkip.takeUnless {
                isInPictureInPictureMode || tutorialBlocksPlayback || !overlay.visible || locked
            },
            countdownSeconds = skipUi.autoSkipRemainingSeconds(activeSkip?.key),
            countdownProgress = skipUi.autoSkipProgress(activeSkip?.key),
            onStay = {
                activeSkip?.let { skipUi.cancelAutoSkip(it.key) }
                if (overlay.visible) overlay.show()
            },
            onClick = {
                skipper.skip(reportSelection = true)
                // Панель не открываем принудительно, но не даём ей скрыться по таймеру.
                if (overlay.visible) overlay.show()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 18.dp)
                .offset { IntOffset(0, -skipButtonBottomPadding.value.roundToPx()) },
        )

        MobilePlayerSeekRipple(
            text = stepSeekToast.text.takeUnless {
                isInPictureInPictureMode || tutorialBlocksPlayback
            },
            direction = stepSeekToast.direction,
        )

        MobilePlayerSkipToast(
            // Тосты делят одну позицию, поэтому перемотка имеет приоритет.
            text = skipUi.snackbarText?.takeIf {
                stepSeekToast.text == null &&
                    !isInPictureInPictureMode &&
                    !tutorialBlocksPlayback
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (overlay.visible && !isInPictureInPictureMode) 128.dp + overlayExtraBottom else 36.dp),
        )

        MobilePlayerZoomIndicator(
            visible = gestures.transformGestureActive &&
                !isInPictureInPictureMode &&
                !tutorialBlocksPlayback,
            scale = gestures.liveVideoTransform.scale,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp),
        )

        MobilePlayerGestureIndicator(
            visible = gestures.brightnessGestureActive &&
                !isInPictureInPictureMode &&
                !tutorialBlocksPlayback,
            icon = MobileVerticalGestureZone.Brightness.gestureIcon,
            percentText = gestures.brightnessLevel.toGesturePercentText(),
            modifier = Modifier
                .align(Alignment.Center),
        )

        MobilePlayerGestureIndicator(
            visible = gestures.volumeGestureActive &&
                !isInPictureInPictureMode &&
                !tutorialBlocksPlayback,
            icon = MobileVerticalGestureZone.Volume.gestureIcon,
            percentText = gestures.volumeLevel.toGesturePercentText(),
            modifier = Modifier
                .align(Alignment.Center),
        )

        MobilePlayerSpeedBoostIndicator(
            visible = gestures.isSpeedBoosted &&
                !isInPictureInPictureMode &&
                !tutorialBlocksPlayback,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp),
        )

        if (recoveryHintVisible && !tutorialBlocksPlayback) {
            MobilePlayerRecoveryHint(
                onChangePlayer = if (ui.canChangePlayer) {
                    {
                        settingsTrackTab = MobilePlayerTrackSettingsTab.Player
                        trackSheetOpen = true
                        overlay.cancelHide()
                    }
                } else {
                    null
                },
                onChangeDubbing = if (ui.canChangeDubbing) {
                    {
                        settingsTrackTab = MobilePlayerTrackSettingsTab.Dubbing
                        trackSheetOpen = true
                        overlay.cancelHide()
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 80.dp),
            )
        }

        if (endFlow.nextEpisodePrompt.isVisible &&
            ui.hasNextEpisode &&
            !isInPictureInPictureMode &&
            !tutorialBlocksPlayback
        ) {
            MobilePlayerEndPrompt(
                title = playerNextEpisodePromptTitle(endFlow.nextEpisodePrompt),
                primaryLabel = stringResource(R.string.player_watch_next),
                secondaryLabel = stringResource(R.string.player_watch_again),
                onPrimary = episodeEnd::playNextEpisode,
                onSecondary = ::watchAgain,
                tertiaryLabel = stringResource(R.string.player_exit),
                onTertiary = ::exitPlayer,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        val finalAction = endFlow.finalEpisodeActionPrompt
        if (finalAction != null && !isInPictureInPictureMode && !tutorialBlocksPlayback) {
            val managesSubscriptions = finalAction == PlayerFinalEpisodeAction.ManageSubscriptions
            MobilePlayerEndPrompt(
                title = playerFinalEpisodePromptTitle(finalAction, ui.activeEpisode),
                subtitle = playerFinalEpisodePromptSubtitle(finalAction),
                primaryLabel = playerFinalEpisodePrimaryLabel(finalAction),
                secondaryLabel = stringResource(R.string.player_watch_again),
                onPrimary = {
                    if (managesSubscriptions) {
                        episodeEnd.manageSubscriptions()
                    } else {
                        episodeEnd.rateTitle()
                    }
                },
                onSecondary = ::watchAgain,
                tertiaryLabel = stringResource(R.string.player_exit),
                onTertiary = ::exitPlayer,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        val unavailable = endFlow.nextEpisodeUnavailable
        if (
            unavailable != null &&
            unavailable.hasOtherSource &&
            !isInPictureInPictureMode &&
            !tutorialBlocksPlayback
        ) {
            MobilePlayerNextEpisodeSourcesPrompt(
                title = playerNextEpisodeUnavailableTitle(unavailable),
                subtitle = playerNextEpisodeUnavailableSubtitle(unavailable),
                options = unavailable.options,
                onSelect = { option ->
                    endFlow.nextEpisodeUnavailable = null
                    onEvent(PlayerState.Event.NextEpisodeSourceSelected(option.selection))
                },
                onCancel = { endFlow.nextEpisodeUnavailable = null },
                modifier = Modifier.align(Alignment.Center),
            )
        } else if (unavailable != null && !isInPictureInPictureMode && !tutorialBlocksPlayback) {
            MobilePlayerEndPrompt(
                title = playerNextEpisodeUnavailableTitle(unavailable),
                subtitle = playerNextEpisodeUnavailableSubtitle(unavailable),
                primaryLabel = playerNextEpisodeUnavailablePrimaryLabel(unavailable),
                secondaryLabel = playerNextEpisodeUnavailableSecondaryLabel(unavailable),
                onPrimary = {
                    endFlow.nextEpisodeUnavailable = null
                    if (unavailable.canSubscribe) episodeEnd.manageSubscriptions()
                },
                onSecondary = { endFlow.nextEpisodeUnavailable = null },
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (settingsMenuOpen && !isInPictureInPictureMode && !tutorialBlocksPlayback) {
            MobilePlayerSettingsMenuSheet(
                model = MobilePlayerSettingsMenuModel(
                    servers = state.servers?.streams?.keys?.toList().orEmpty(),
                    selectedServer = state.servers?.selected,
                    qualities = ui.qualityLabels,
                    selectedQuality = renderedQuality,
                    adaptiveQuality = ui.adaptiveQuality,
                    adaptiveLimitQuality = ui.adaptiveLimitLabel,
                    adaptiveLimitBest = ui.adaptiveLimitBest,
                    speed = selectedSpeed,
                    audioTrackNames = trackMenu.audioOptions.map(PlayerTrackOption::label),
                    selectedAudioTrackIndex = trackMenu.selectedAudioIndex,
                    showAudioTracks = trackMenu.showAudioChoice,
                    subtitleTrackNames = trackMenu.subtitleOptions.map(PlayerTrackOption::label),
                    selectedSubtitleTrackIndex = trackMenu.selectedSubtitleIndex,
                    showSubtitleTracks = trackMenu.showSubtitleChoice,
                    subtitleStyle = state.subtitleStyle,
                    subtitleSyncOffsetMs = state.subtitleSyncOffsetMs,
                    activeExternalSubtitleId = state.activeExternalSubtitle?.id,
                    openSubtitlesAvailable = state.openSubtitlesAvailable,
                    openSubtitles = state.openSubtitles,
                    resizeMode = state.resizeMode,
                    autoBrightness = gestures.autoBrightness,
                    showVolume = advancedVolumeEnabled,
                    volumePercent = playerVolumePercent,
                    showStabilization = state.volumeStabilizationSupported,
                    stabilizationEnabled = state.volumeStabilizationEnabled,
                    videoEnhancementMode = state.videoEnhancementMode,
                    sleepTimerMinutes = sleepTimer.selectedMinutes,
                    showDetails = state.animeId > 0,
                    showPictureInPicture = state.pictureInPictureEnabled &&
                        supportsPictureInPicture &&
                        !castConnection.isCasting,
                    showCast = castSupported,
                ),
                actions = MobilePlayerSettingsMenuActions(
                    onServerSelected = { server ->
                        val position = player.currentPosition.coerceAtLeast(0L)
                        reporter.saveProgress(position, progress.duration)
                        onEvent(PlayerState.Event.ServerSelected(server, position))
                    },
                    onQualitySelected = { quality ->
                        val position = player.currentPosition.coerceAtLeast(0)
                        reporter.saveProgress(position, progress.duration)
                        onEvent(PlayerState.Event.QualitySelected(quality, position))
                    },
                    onAdaptiveQualityChange = { onEvent(PlayerState.Event.AdaptiveQualityToggled(it)) },
                    onAdaptiveLimitSelected = { quality ->
                        onEvent(
                            PlayerState.Event.AdaptiveQualityLimitSelected(
                                quality,
                                player.currentPosition.coerceAtLeast(0),
                            ),
                        )
                    },
                    onAdaptiveLimitBestSelected = { onEvent(PlayerState.Event.AdaptiveQualityLimitBestSelected) },
                    onSpeedSelected = { onEvent(PlayerState.Event.SpeedSelected(it)) },
                    onAudioTrackSelected = { index ->
                        trackMenu.selectAudio(index, player.currentPosition.coerceAtLeast(0L), onEvent)
                    },
                    onSubtitleTrackSelected = { index ->
                        trackMenu.selectSubtitle(index, player.currentPosition.coerceAtLeast(0L), onEvent)
                    },
                    onSubtitleStyleChange = { onEvent(PlayerState.Event.SubtitleStyleChanged(it)) },
                    onSubtitleSyncOffsetChange = { onEvent(PlayerState.Event.SubtitleSyncOffsetChanged(it)) },
                    onOpenSubtitlesOpened = { onEvent(PlayerState.Event.OpenSubtitlesSheetOpened) },
                    onOpenSubtitlesLanguageChange = { onEvent(PlayerState.Event.OpenSubtitlesLanguageChanged(it)) },
                    onOpenSubtitlesQueryChange = { onEvent(PlayerState.Event.OpenSubtitlesQueryChanged(it)) },
                    onOpenSubtitlesSeasonChange = { onEvent(PlayerState.Event.OpenSubtitlesSeasonChanged(it)) },
                    onOpenSubtitlesEpisodeChange = { onEvent(PlayerState.Event.OpenSubtitlesEpisodeChanged(it)) },
                    onOpenSubtitlesMediaTypeChange = { onEvent(PlayerState.Event.OpenSubtitlesMediaTypeChanged(it)) },
                    onOpenSubtitlesCandidateSelected = { onEvent(PlayerState.Event.OpenSubtitlesCandidateSelected(it)) },
                    onOpenSubtitlesSearchSubmit = { onEvent(PlayerState.Event.OpenSubtitlesSearchSubmitted) },
                    onOpenSubtitlesTrackSelected = { item ->
                        onEvent(
                            PlayerState.Event.OpenSubtitlesTrackSelected(
                                item = item,
                                currentPosMs = player.currentPosition.coerceAtLeast(0L),
                            ),
                        )
                    },
                    onResizeModeSelected = { onEvent(PlayerState.Event.ResizeModeSelected(it)) },
                    onAutoBrightnessChange = { gestures.setAutoBrightness(it) },
                    onVolumeChange = { volumeController.setPercent(it) },
                    onStabilizationChange = { onEvent(PlayerState.Event.VolumeStabilizationToggled(it)) },
                    onVideoEnhancementModeChange = { onEvent(PlayerState.Event.VideoEnhancementModeSelected(it)) },
                    onSleepTimerSelected = { minutes ->
                        if (minutes > 0) sleepTimer.set(minutes) else sleepTimer.cancel()
                    },
                    onDetails = { onEvent(PlayerState.Event.OpenDetails) },
                    onPictureInPicture = { activity?.let(pipSession::enter) },
                ),
                onDismiss = {
                    settingsMenuOpen = false
                    overlay.show()
                },
                initialPage = settingsMenuPage,
            )
        }

        if (orientationSheetOpen && !isInPictureInPictureMode && !tutorialBlocksPlayback) {
            MobilePlayerOrientationSheet(
                selected = state.playerOrientationMode,
                onSelected = { mode ->
                    orientationSheetOpen = false
                    onEvent(PlayerState.Event.OrientationModeSelected(mode))
                    overlay.show()
                },
                onDismiss = {
                    orientationSheetOpen = false
                    overlay.show()
                },
            )
        }

        if (
            trackSheetOpen &&
            !isInPictureInPictureMode &&
            !tutorialBlocksPlayback
        ) {
            MobilePlayerSettingsSheet(
                dubbingNames = ui.dubbingNames,
                dubbingEpisodeCounts = ui.dubbingEpisodeCounts,
                dubbingViews = ui.dubbingViews,
                dubbingSourceNames = ui.dubbingSourceNames,
                dubbingAvailability = ui.dubbingAvailability,
                selectedDubbingIndex = ui.currentDubbingIndex,
                onDubbingSelected = {
                    onEvent(
                        PlayerState.Event.DubbingSelected(
                            it,
                            player.currentPosition,
                        ),
                    )
                },
                balancerNames = ui.balancerNames,
                balancerAvailability = ui.balancerAvailability,
                balancerExternal = ui.balancerExternal,
                selectedBalancerIndex = ui.currentBalancerIndex,
                onBalancerSelected = { index ->
                    onEvent(PlayerState.Event.BalancerSelected(index, player.currentPosition))
                },
                onDismiss = { trackSheetOpen = false },
                initialTrackTab = settingsTrackTab,
                onTrackTabChanged = { settingsTrackTab = it },
            )
        }

        if (tutorialVisible) {
            MobilePlayerGestureTutorial(
                onDismiss = {
                    onEvent(PlayerState.Event.MobileGestureTutorialDismissed)
                },
            )
        }

        MobilePlayerUnlockButton(
            visible = locked && unlockVisible && !isInPictureInPictureMode && !tutorialBlocksPlayback,
            onUnlock = {
                locked = false
                overlay.show()
            },
            holdRequired = state.holdToConfirmEnabled,
            onTouched = { unlockTouchToken++ },
            modifier = Modifier.align(Alignment.CenterStart),
        )

        // Последний ребёнок Box - только так кнопка отключения гарантированно получает тапы
        // (иначе их перехватывает MobilePlayerGestureLayer выше по дереву). Сам индикатор не
        // перехватывает тапы вне кнопки, поэтому жесты и таймлайн/контролы под ним не глушатся.
        if (castConnection.isCasting) {
            MobileCastingIndicator(
                deviceName = castConnection.deviceName,
                onStopCasting = { stopCasting(context) },
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

private const val MOBILE_PLAYER_SPEED_BOOST = 2f
private val MOBILE_PLAYER_UNLOCK_VISIBLE_DURATION = 3.seconds
