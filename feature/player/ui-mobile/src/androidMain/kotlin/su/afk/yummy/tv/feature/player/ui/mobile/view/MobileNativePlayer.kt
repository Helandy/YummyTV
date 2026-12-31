package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.utils.cast.CastSupport
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBlackBackdrop
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerKeepScreenOnEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerLifecycleEffect
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerMediaItemEffect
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
import su.afk.yummy.tv.feature.player.ui.common.android.rememberRenderedQuality
import su.afk.yummy.tv.feature.player.ui.common.android.service.rememberPlayerMediaController
import su.afk.yummy.tv.feature.player.ui.common.android.utils.toProgressSource
import su.afk.yummy.tv.feature.player.ui.mobile.cast.rememberMobileCastConnectionState
import su.afk.yummy.tv.feature.player.ui.mobile.cast.stopCasting
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberMobilePlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberMobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.pip.MobilePlayerPipController
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.MobilePlayerChromeOverlay
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.MobilePlayerEndPromptsOverlay
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.MobilePlayerFeedbackOverlays
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.MobilePlayerRuntimeEffects
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.MobilePlayerSheetsAndModalsHost
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.MobilePlayerVideoAndGestureLayer
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.applyMobilePlayerVolume
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.canHideMobilePlayerOverlay
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.handleMobilePlayerKeyEvent
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.readMobilePlayerVolume
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/** Высота горизонтальной ленты серий: карточка 16:9 шириной 150dp, подпись и отступ. */
private val EPISODES_STRIP_HEIGHT = 128.dp
private const val MOBILE_PLAYER_SPEED_BOOST = 2f
private val MOBILE_PLAYER_UNLOCK_VISIBLE_DURATION = 3.seconds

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
            endFlow.onNextEpisodeUnavailable(nextEpisodeUnavailable, ui)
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
            canHideMobilePlayerOverlay(
                wantsPlay = wantsPlay,
                trackSheetOpen = trackSheetOpen,
                settingsMenuOpen = settingsMenuOpen,
                orientationSheetOpen = orientationSheetOpen,
                episodesExpanded = episodesExpanded,
                isSeeking = progress.isSeeking,
                recoveryHintVisible = recoveryHintVisible,
                tutorialBlocksPlayback = tutorialBlocksPlayback,
                isCasting = castConnection.isCasting,
            )
        },
        wantsPlay = { wantsPlay },
        isPromptVisible = { endFlow.anyVisible },
    )

    // Видео-области при касте всё равно нет (кадры уходят на приёмник) - таймлайн и контролы
    // не должны прятаться сами по себе, иначе экран останется пустым без единой подсказки.
    LaunchedEffect(recoveryHintVisible, castConnection.isCasting) {
        if (recoveryHintVisible || castConnection.isCasting) {
            overlay.cancelHide()
            overlay.visible = true
        }
    }
    val gestures = rememberMobilePlayerGestureController(
        activity = activity,
        initialTransform = videoTransform,
        volumeLevelProvider = {
            readMobilePlayerVolume(advancedVolumeEnabled, volumeController, systemVolume)
        },
        onVolumeChanged = { level ->
            applyMobilePlayerVolume(level, advancedVolumeEnabled, volumeController, systemVolume)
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
        onDispose { MobilePlayerPipController.unregisterSession(pipSession) }
    }

    val player = mediaController
    PlayerKeepScreenOnEffect(player = player, ended = endFlow.ended)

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

    val progressSource = remember(player, ui) { ui.toProgressSource() }
    // Позицию в progress пишут общий поллинг и перемотка, репортер только отчитывается во VM.
    val reporter = rememberPlayerProgressReporter(source = { progressSource }, onEvent = onEvent)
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

    MobilePlayerRuntimeEffects(
        state = state,
        ui = ui,
        streamUrl = streamUrl,
        masterUrl = masterUrl,
        player = player,
        activity = activity,
        pipSession = pipSession,
        progress = progress,
        reporter = reporter,
        skipUi = skipUi,
        skipper = skipper,
        activeSkip = activeSkip,
        stepSeekToast = stepSeekToast,
        endFlow = endFlow,
        episodeEnd = episodeEnd,
        seekController = seekController,
        overlay = overlay,
        gestures = gestures,
        videoTransform = videoTransform,
        transformScopeKey = transformScopeKey,
        effectiveSpeed = effectiveSpeed,
        playbackShouldPlay = playbackShouldPlay,
        tutorialBlocksPlayback = tutorialBlocksPlayback,
        isInPictureInPictureMode = isInPictureInPictureMode,
        advancedVolumeEnabled = advancedVolumeEnabled,
        playerVolumeLevel = playerVolumeLevel,
        episodesHandleVisible = episodesHandleVisible,
        episodesExpanded = episodesExpanded,
        onEpisodesExpandedChange = onEpisodesExpandedChange,
        onWantsPlayChanged = { wantsPlay = it },
        onCloseTrackSheet = { trackSheetOpen = false },
        onEvent = onEvent,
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
                handleMobilePlayerKeyEvent(
                    event = event,
                    blocked = isInPictureInPictureMode || tutorialBlocksPlayback,
                    wantsPlay = wantsPlay,
                    player = player,
                    seekController = seekController,
                    onShowOverlay = overlay::show,
                )
            },
    ) {
        MobilePlayerVideoAndGestureLayer(
            state = state,
            player = player,
            gestures = gestures,
            seekController = seekController,
            overlay = overlay,
            isInPictureInPictureMode = isInPictureInPictureMode,
            tutorialBlocksPlayback = tutorialBlocksPlayback,
            locked = locked,
            isCasting = castConnection.isCasting,
            onTapWhenLocked = {
                unlockVisible = true
                unlockTouchToken++
            },
        )

        MobilePlayerChromeOverlay(
            state = state,
            ui = ui,
            player = player,
            activity = activity,
            progress = progress,
            seekController = seekController,
            episodeEnd = episodeEnd,
            overlay = overlay,
            wantsPlay = wantsPlay,
            locked = locked,
            isInPictureInPictureMode = isInPictureInPictureMode,
            tutorialBlocksPlayback = tutorialBlocksPlayback,
            bufferingVisible = isBuffering || showRecoveryIndicator,
            episodesHandleVisible = episodesHandleVisible,
            episodesExpanded = episodesExpanded,
            episodesStripVisible = episodesStripVisible,
            onEpisodesExpandedChange = onEpisodesExpandedChange,
            onOpenSettingsPage = { page ->
                endFlow.hideAll()
                settingsMenuPage = page
                settingsMenuOpen = true
                overlay.visible = true
                overlay.cancelHide()
            },
            onOpenTrackSheet = {
                endFlow.hideAll()
                trackSheetOpen = true
                overlay.visible = true
                overlay.cancelHide()
            },
            onOpenOrientationSheet = {
                orientationSheetOpen = true
                overlay.cancelHide()
            },
            onLock = {
                locked = true
                overlay.cancelHide()
                overlay.visible = false
            },
            onEvent = onEvent,
        )

        MobilePlayerFeedbackOverlays(
            ui = ui,
            overlay = overlay,
            gestures = gestures,
            skipUi = skipUi,
            skipper = skipper,
            activeSkip = activeSkip,
            stepSeekToast = stepSeekToast,
            episodesStripVisible = episodesStripVisible,
            episodesStripHeight = EPISODES_STRIP_HEIGHT,
            overlayExtraBottom = overlayExtraBottom,
            isInPictureInPictureMode = isInPictureInPictureMode,
            tutorialBlocksPlayback = tutorialBlocksPlayback,
            locked = locked,
            recoveryHintVisible = recoveryHintVisible,
            onOpenTrackSheet = { tab ->
                settingsTrackTab = tab
                trackSheetOpen = true
                overlay.cancelHide()
            },
        )

        MobilePlayerEndPromptsOverlay(
            ui = ui,
            endFlow = endFlow,
            episodeEnd = episodeEnd,
            canShowEndPrompts = !isInPictureInPictureMode && !tutorialBlocksPlayback,
            onWatchAgain = ::watchAgain,
            onExit = ::exitPlayer,
            onEvent = onEvent,
        )

        MobilePlayerSheetsAndModalsHost(
            state = state,
            ui = ui,
            player = player,
            progress = progress,
            reporter = reporter,
            trackMenu = trackMenu,
            gestures = gestures,
            volumeController = volumeController,
            sleepTimer = sleepTimer,
            overlay = overlay,
            renderedQuality = renderedQuality,
            selectedSpeed = selectedSpeed,
            advancedVolumeEnabled = advancedVolumeEnabled,
            playerVolumePercent = playerVolumePercent,
            supportsPictureInPicture = supportsPictureInPicture,
            castSupported = castSupported,
            castConnection = castConnection,
            isInPictureInPictureMode = isInPictureInPictureMode,
            tutorialBlocksPlayback = tutorialBlocksPlayback,
            tutorialVisible = tutorialVisible,
            locked = locked,
            unlockVisible = unlockVisible,
            settingsMenuOpen = settingsMenuOpen,
            settingsMenuPage = settingsMenuPage,
            orientationSheetOpen = orientationSheetOpen,
            trackSheetOpen = trackSheetOpen,
            settingsTrackTab = settingsTrackTab,
            onDismissSettingsMenu = {
                settingsMenuOpen = false
                overlay.show()
            },
            onDismissOrientationSheet = {
                orientationSheetOpen = false
                overlay.show()
            },
            onDismissTrackSheet = { trackSheetOpen = false },
            onTrackTabChanged = { settingsTrackTab = it },
            onEnterPip = { activity?.let(pipSession::enter) },
            onUnlock = {
                locked = false
                overlay.show()
            },
            onUnlockTouched = { unlockTouchToken++ },
            onStopCasting = { stopCasting(context) },
            onEvent = onEvent,
        )
    }
}
