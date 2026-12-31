package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.buildPlayerPlaybackKey
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerActiveSkip
import su.afk.yummy.tv.feature.player.ui.common.android.model.StepSeekDirection
import su.afk.yummy.tv.feature.player.ui.common.android.model.rememberPlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerCompletionTracker
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerEndFlowState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.utils.isVisible
import su.afk.yummy.tv.feature.player.ui.common.android.utils.toProgressSource
import su.afk.yummy.tv.feature.player.ui.mobile.engine.IosAvPlayerEngine
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberIosPlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberMobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.IosPlayerControlsAndGesturesOverlay
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.IosPlayerEndPromptsOverlay
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.IosPlayerEngineEffects
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.IosPlayerSheetsHost
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.IosPlayerSkipAndEndEffects
import su.afk.yummy.tv.feature.player.ui.mobile.view.player.resolveIosActiveSkip
import su.afk.yummy.tv.feature.player.ui.mobile.view.tutorial.MobilePlayerGestureTutorial
import kotlin.time.Duration.Companion.seconds

private val IOS_EPISODES_STRIP_HEIGHT = 128.dp
private const val SPEED_BOOST_RATE = 2f
private val MOBILE_PLAYER_UNLOCK_VISIBLE_DURATION = 3.seconds

@Composable
internal fun IosMobileNativePlayer(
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
    val tutorialBlocksPlayback = state.mobileTutorialBlocksPlayback
    val episodesHandleVisible = ui.episodes.isNotEmpty()
    val episodesStripVisible = episodesHandleVisible && episodesExpanded
    val overlayExtraBottom = if (episodesStripVisible) IOS_EPISODES_STRIP_HEIGHT else 0.dp
    val tutorialVisible = state.mobileGestureTutorialReady && state.showMobileGestureTutorial

    val progress = rememberPlayerPlaybackProgressState(
        ui.activeIframeUrl,
        streamUrl,
        initialPositionMs = state.playbackPositionMs.takeIf { it > 0L } ?: state.resumeFromMs,
        initialDurationMs = state.playbackDurationMs,
    )
    var trackSheetOpen by remember { mutableStateOf(false) }
    var settingsTrackTab by rememberSaveable { mutableStateOf(MobilePlayerTrackSettingsTab.Dubbing) }
    var settingsMenuOpen by remember { mutableStateOf(false) }
    var settingsMenuPage by remember { mutableStateOf(MobilePlayerSettingsPage.Root) }
    var orientationSheetOpen by remember { mutableStateOf(false) }
    var wantsPlay by remember { mutableStateOf(!tutorialBlocksPlayback) }
    var pipHandle by remember { mutableStateOf<IosPipHandle?>(null) }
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

    var sleepTimerMinutes by rememberSaveable { mutableIntStateOf(0) }
    var sleepTimerEndAtMs by rememberSaveable { mutableLongStateOf(0L) }

    val endFlow = rememberPlayerEndFlowState(ui.activeIframeUrl, streamUrl)
    LaunchedEffect(nextEpisodeUnavailable) {
        if (nextEpisodeUnavailable != null) {
            endFlow.onNextEpisodeUnavailable(nextEpisodeUnavailable, ui)
            onNextEpisodeUnavailableShown()
        }
    }
    val skipUi = rememberPlayerSkipUiState(ui.activeIframeUrl)
    val currentUrl = ui.playbackUrl
    val playbackConfigKey = remember(currentUrl, state.retryKey, state.streamHeaders) {
        buildPlayerPlaybackKey(
            url = currentUrl,
            retryKey = state.retryKey,
            headers = state.streamHeaders,
        )
    }

    val reporter = rememberPlayerProgressReporter(
        source = { ui.toProgressSource() },
        onEvent = onEvent,
    )
    val completionTracker = rememberPlayerCompletionTracker(
        ui.activeIframeUrl,
        streamUrl,
        reporter = reporter,
        onEvent = onEvent,
    )

    val anySheetOpen = trackSheetOpen || settingsMenuOpen || orientationSheetOpen
    val endPromptVisible = endFlow.nextEpisodePrompt.isVisible ||
        endFlow.finalEpisodeActionPrompt != null ||
        endFlow.nextEpisodeUnavailable != null
    val overlayController = rememberMobilePlayerOverlayController(
        hideDelay = 4.seconds,
        canHide = { !anySheetOpen && !progress.isSeeking && !locked && !episodesStripVisible },
        wantsPlay = { wantsPlay },
        isPromptVisible = { endPromptVisible },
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
        onPromptShown = {
            overlayController.cancelHide()
            overlayController.visible = false
            trackSheetOpen = false
            settingsMenuOpen = false
            orientationSheetOpen = false
        },
        onActionStarted = {
            trackSheetOpen = false
            settingsMenuOpen = false
            orientationSheetOpen = false
        },
    )

    lateinit var engine: IosAvPlayerEngine
    engine = remember {
        IosAvPlayerEngine(
            onReady = {
                onEvent(PlayerState.Event.PlaybackReady)
            },
            onEnded = {
                val dur = engine.durationMs.coerceAtLeast(progress.duration)
                episodeEnd.onEpisodeEnd(positionMs = dur, durationMs = dur)
            },
            onError = { message ->
                onEvent(
                    PlayerState.Event.PlaybackError(
                        message = message,
                        positionMs = engine.positionMs,
                        errorCode = "IOS_AVPLAYER_ERROR",
                    ),
                )
            },
        )
    }

    DisposableEffect(engine) {
        onDispose {
            val pos = engine.positionMs
            val dur = engine.durationMs
            if (dur > 0L) {
                reporter.saveProgress(
                    positionMs = pos,
                    durationMs = dur,
                    forceRemoteSync = true,
                    leaving = true,
                )
            }
            engine.release()
        }
    }

    val gestureController = rememberIosPlayerGestureController(
        getVolume = { engine.volume },
        onVolumeChange = { engine.setPlayerVolume(it) },
        onTransformChanged = onVideoTransformChanged,
        onSpeedBoostChanged = { boosted ->
            engine.setPlaybackSpeed(if (boosted) SPEED_BOOST_RATE else state.selectedSpeed)
        },
    )
    gestureController.syncTransform(videoTransform)

    val playbackShouldPlay = wantsPlay && !tutorialBlocksPlayback
    IosPlayerEngineEffects(
        engine = engine,
        state = state,
        ui = ui,
        playbackConfigKey = playbackConfigKey,
        currentUrl = currentUrl,
        playbackShouldPlay = playbackShouldPlay,
        isSpeedBoostActive = gestureController.isSpeedBoostActive,
        sleepTimerMinutes = sleepTimerMinutes,
        sleepTimerEndAtMs = sleepTimerEndAtMs,
        progress = progress,
        reporter = reporter,
        onSleepTimerElapsed = {
            wantsPlay = false
            sleepTimerMinutes = 0
            sleepTimerEndAtMs = 0L
        },
    )

    val opening = ui.activeSkips.opening
    val ending = ui.activeSkips.ending
    val activeSkip: PlayerActiveSkip? = remember(opening, ending, progress.currentPosition) {
        resolveIosActiveSkip(opening, ending, progress.currentPosition)
    }

    val seekToast = rememberPlayerStepSeekToastState(
        streamUrl = streamUrl,
        toastDuration = MOBILE_PLAYER_SEEK_TOAST_DURATION,
    )

    val applyStepSeek: (StepSeekDirection) -> Unit = { direction ->
        val deltaMs = seekToast.nextOffsetMs(direction, currentEpochMillis())
        val target = (engine.positionMs + deltaMs).coerceIn(0L, engine.durationMs.coerceAtLeast(0L))
        engine.seekTo(target)
        progress.currentPosition = target
        seekToast.showToast(direction)
    }

    IosPlayerSkipAndEndEffects(
        state = state,
        ui = ui,
        engine = engine,
        progress = progress,
        skipUi = skipUi,
        endFlow = endFlow,
        episodeEnd = episodeEnd,
        overlayController = overlayController,
        activeSkip = activeSkip,
        playbackShouldPlay = playbackShouldPlay,
        anySheetOpen = anySheetOpen,
        locked = locked,
    )

    fun watchAgain() {
        endFlow.hideAll()
        engine.seekTo(0L)
        progress.currentPosition = 0L
        wantsPlay = true
    }

    fun exitPlayer() {
        onEvent(PlayerState.Event.Back)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clipToBounds()
            .onSizeChanged { gestureController.updateViewport(it) },
    ) {
        IosVideoSurface(
            avPlayer = engine.avPlayer,
            resizeMode = state.resizeMode,
            videoTransform = videoTransform,
            onPipHandleReady = { pipHandle = it },
            modifier = Modifier.fillMaxSize(),
        )

        val activeExternalSubtitleUri = state.activeExternalSubtitle?.localFileUri
            ?: state.selectedAllohaSubtitleIndex?.let { state.allohaSubtitles.getOrNull(it)?.url }

        IosExternalSubtitleOverlay(
            subtitleUri = activeExternalSubtitleUri,
            positionMs = progress.currentPosition,
            syncOffsetMs = state.subtitleSyncOffsetMs,
            style = state.subtitleStyle,
            modifier = Modifier.fillMaxSize(),
        )

        IosPlayerControlsAndGesturesOverlay(
            state = state,
            ui = ui,
            engine = engine,
            progress = progress,
            reporter = reporter,
            overlayController = overlayController,
            gestureController = gestureController,
            seekToast = seekToast,
            skipUi = skipUi,
            episodeEnd = episodeEnd,
            videoTransform = videoTransform,
            activeSkip = activeSkip,
            opening = opening,
            wantsPlay = wantsPlay,
            locked = locked,
            anySheetOpen = anySheetOpen,
            tutorialVisible = tutorialVisible,
            tutorialBlocksPlayback = tutorialBlocksPlayback,
            endPromptVisible = endPromptVisible,
            episodesHandleVisible = episodesHandleVisible,
            episodesExpanded = episodesExpanded,
            episodesStripVisible = episodesStripVisible,
            overlayExtraBottom = overlayExtraBottom,
            onEpisodesExpandedChange = onEpisodesExpandedChange,
            onTapWhenLocked = {
                unlockVisible = !unlockVisible
                unlockTouchToken++
            },
            onDoubleTap = applyStepSeek,
            onTogglePlay = {
                wantsPlay = !wantsPlay
                overlayController.show()
            },
            onOpenSettingsPage = { page ->
                endFlow.hideAll()
                settingsMenuPage = page
                settingsMenuOpen = true
                overlayController.visible = true
                overlayController.cancelHide()
            },
            onOpenTrackSheet = {
                endFlow.hideAll()
                trackSheetOpen = true
                overlayController.visible = true
                overlayController.cancelHide()
            },
            onOpenOrientationSheet = {
                orientationSheetOpen = true
                overlayController.cancelHide()
            },
            onLock = {
                locked = true
                overlayController.cancelHide()
                overlayController.visible = false
                unlockVisible = true
                unlockTouchToken++
            },
            onBack = ::exitPlayer,
            onEvent = onEvent,
        )

        IosPlayerEndPromptsOverlay(
            ui = ui,
            endFlow = endFlow,
            episodeEnd = episodeEnd,
            tutorialBlocksPlayback = tutorialBlocksPlayback,
            onWatchAgain = ::watchAgain,
            onExit = ::exitPlayer,
            onEvent = onEvent,
        )

        if (tutorialVisible) {
            MobilePlayerGestureTutorial(
                onDismiss = {
                    onEvent(PlayerState.Event.MobileGestureTutorialDismissed)
                    wantsPlay = true
                },
            )
        }

        MobilePlayerUnlockButton(
            visible = locked && unlockVisible && !tutorialBlocksPlayback,
            onUnlock = {
                locked = false
                overlayController.show()
            },
            holdRequired = state.holdToConfirmEnabled,
            onTouched = { unlockTouchToken++ },
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }

    IosPlayerSheetsHost(
        state = state,
        ui = ui,
        engine = engine,
        progress = progress,
        reporter = reporter,
        overlayController = overlayController,
        pipHandle = pipHandle,
        sleepTimerMinutes = sleepTimerMinutes,
        tutorialBlocksPlayback = tutorialBlocksPlayback,
        trackSheetOpen = trackSheetOpen,
        orientationSheetOpen = orientationSheetOpen,
        settingsMenuOpen = settingsMenuOpen,
        settingsMenuPage = settingsMenuPage,
        settingsTrackTab = settingsTrackTab,
        onTrackSheetOpenChange = { trackSheetOpen = it },
        onOrientationSheetOpenChange = { orientationSheetOpen = it },
        onSettingsMenuOpenChange = { settingsMenuOpen = it },
        onTrackTabChanged = { settingsTrackTab = it },
        onSleepTimerChanged = { minutes, endAtMs ->
            sleepTimerMinutes = minutes
            sleepTimerEndAtMs = endAtMs
        },
        onEvent = onEvent,
    )
}
