package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness6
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.model.PlayerSkipType
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_exit
import su.afk.yummy.tv.feature.player.resources.player_watch_again
import su.afk.yummy.tv.feature.player.resources.player_watch_next
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBufferingIndicator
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
import su.afk.yummy.tv.feature.player.ui.common.android.utils.hasOtherSource
import su.afk.yummy.tv.feature.player.ui.common.android.utils.isVisible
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
import su.afk.yummy.tv.feature.player.ui.mobile.engine.IosAvPlayerEngine
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuActions
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuModel
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVerticalGestureZone
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberIosPlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.rememberMobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.view.tutorial.MobilePlayerGestureTutorial
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

private val IOS_EPISODES_STRIP_HEIGHT = 128.dp
private const val PROGRESS_SAVE_INTERVAL_MS = 5_000L
private const val STEP_SEEK_MS = 10_000L
private const val SPEED_BOOST_RATE = 2f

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
            endFlow.nextEpisodeUnavailable = nextEpisodeUnavailable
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

    LaunchedEffect(playbackConfigKey, currentUrl) {
        val resumePos = state.playbackPositionMs.takeIf { it > 0L } ?: state.resumeFromMs
        engine.loadStream(
            playbackKey = playbackConfigKey,
            url = currentUrl,
            headers = state.streamHeaders,
            startPositionMs = resumePos,
            playWhenReady = wantsPlay && !tutorialBlocksPlayback,
            speed = state.selectedSpeed,
        )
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
    LaunchedEffect(playbackShouldPlay) {
        engine.setPlayWhenReady(playbackShouldPlay)
        if (!playbackShouldPlay && engine.durationMs > 0L) {
            reporter.saveProgress(
                positionMs = engine.positionMs,
                durationMs = engine.durationMs,
                forceRemoteSync = true,
            )
        }
    }

    LaunchedEffect(state.selectedSpeed, gestureController.isSpeedBoostActive) {
        val effectiveSpeed = if (gestureController.isSpeedBoostActive) SPEED_BOOST_RATE else state.selectedSpeed
        engine.setPlaybackSpeed(effectiveSpeed)
    }

    LaunchedEffect(sleepTimerMinutes, sleepTimerEndAtMs) {
        if (sleepTimerMinutes <= 0 || sleepTimerEndAtMs <= 0L) return@LaunchedEffect
        while (true) {
            val remaining = sleepTimerEndAtMs - currentEpochMillis()
            if (remaining <= 0L) {
                wantsPlay = false
                sleepTimerMinutes = 0
                sleepTimerEndAtMs = 0L
                break
            }
            delay(1_000L)
        }
    }

    LaunchedEffect(engine, ui.activeIframeUrl) {
        while (true) {
            engine.syncFromPlayer()
            val pos = engine.positionMs
            val dur = engine.durationMs
            val buf = engine.bufferedPositionMs
            if (!progress.isSeeking) {
                progress.currentPosition = pos
                progress.duration = dur
                progress.bufferedProgress = if (dur > 0L) (buf.toFloat() / dur).coerceIn(0f, 1f) else 0f
            }
            if (dur > 0L) {
                reporter.notifyPositionChanged(
                    positionMs = pos,
                    durationMs = dur,
                    isPlayed = engine.isPlaying,
                )
                if (engine.isPlaying && currentEpochMillis() - reporter.lastSaveTimeMs >= PROGRESS_SAVE_INTERVAL_MS) {
                    reporter.saveProgress(positionMs = pos, durationMs = dur)
                }
            }
            delay(500L)
        }
    }

    val opening = ui.activeSkips.opening
    val ending = ui.activeSkips.ending
    val activeSkip: PlayerActiveSkip? = remember(opening, ending, progress.currentPosition) {
        val pos = progress.currentPosition
        when {
            opening != null && pos in opening.startMs until opening.endMs ->
                PlayerActiveSkip(key = "opening:${opening.startMs}", type = PlayerSkipType.Opening, segment = opening)

            ending != null && pos in ending.startMs until ending.endMs ->
                PlayerActiveSkip(key = "ending:${ending.startMs}", type = PlayerSkipType.Ending, segment = ending)

            else -> null
        }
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

    PlayerAutoSkipEffect(
        activeSkip = activeSkip,
        autoSkipOpeningsEndings = state.autoSkipOpeningsEndings,
        delaySeconds = state.autoSkipDelaySeconds,
        isPlaying = playbackShouldPlay && !anySheetOpen && !progress.isSeeking,
        skipUi = skipUi,
        onSkipActiveSegment = {
            activeSkip?.let { skip ->
                engine.seekTo(skip.segment.endMs)
                progress.currentPosition = skip.segment.endMs
            }
        },
        onActivated = {
            if (!locked) overlayController.show()
        },
    )

    PlayerEndPromptCountdownEffect(
        promptState = endFlow.nextEpisodePrompt,
        contentKey = ui.activeIframeUrl,
        onPromptStateChange = { endFlow.nextEpisodePrompt = it },
        onFinished = episodeEnd::playNextEpisode,
    )

    fun watchAgain() {
        endFlow.hideAll()
        engine.seekTo(0L)
        progress.currentPosition = 0L
        wantsPlay = true
    }

    fun exitPlayer() {
        val pos = engine.positionMs
        val dur = engine.durationMs
        if (dur > 0L) {
            reporter.saveProgress(pos, dur, forceRemoteSync = true, leaving = true)
        }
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

        MobilePlayerGestureLayer(
            enabled = !anySheetOpen && !tutorialVisible && !endPromptVisible,
            locked = locked,
            onTap = {
                if (locked) {
                    unlockVisible = !unlockVisible
                    unlockTouchToken++
                } else {
                    overlayController.toggle()
                }
            },
            onDoubleTap = { dir -> applyStepSeek(dir) },
            onTransformStart = { gestureController.onTransformStart() },
            onTransform = { centroid, pan, zoom -> gestureController.onTransform(centroid, pan, zoom) },
            onTransformEnd = { gestureController.onTransformEnd() },
            onVerticalDragStart = { zone -> gestureController.onVerticalDragStart(zone) },
            onVerticalDrag = { zone, delta -> gestureController.onVerticalDrag(zone, delta) },
            onVerticalDragEnd = { _ -> gestureController.onVerticalDragEnd() },
            onLongPressStart = { gestureController.onLongPressStart() },
            onLongPressEnd = { gestureController.onLongPressEnd() },
        )

        MobilePlayerSeekRipple(
            text = seekToast.text.takeUnless { tutorialBlocksPlayback },
            direction = seekToast.direction,
        )

        val gestureZone = gestureController.activeZone
        MobilePlayerGestureIndicator(
            visible = gestureZone != null && !tutorialBlocksPlayback,
            icon = if (gestureZone == MobileVerticalGestureZone.Brightness) {
                Icons.Filled.Brightness6
            } else {
                Icons.AutoMirrored.Filled.VolumeUp
            },
            percentText = gestureController.indicatorPercentText(),
            modifier = Modifier.align(Alignment.Center),
        )

        MobilePlayerSpeedBoostIndicator(
            visible = gestureController.isSpeedBoostActive && !tutorialBlocksPlayback,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp),
        )

        MobilePlayerZoomIndicator(
            visible = gestureController.isZooming && !tutorialBlocksPlayback,
            scale = videoTransform.scale,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp),
        )

        PlayerBufferingIndicator(
            visible = engine.isBuffering && !overlayController.visible,
            modifier = Modifier.align(Alignment.Center),
        )

        val skipButtonBottomPadding by animateDpAsState(
            targetValue = if (overlayController.visible) 136.dp + overlayExtraBottom else 28.dp,
            animationSpec = tween(durationMillis = 200),
            label = "iosSkipButtonBottom",
        )
        MobilePlayerSkipButton(
            skip = activeSkip.takeUnless {
                tutorialBlocksPlayback || !overlayController.visible || locked || endPromptVisible
            },
            countdownSeconds = skipUi.autoSkipRemainingSeconds(activeSkip?.key),
            countdownProgress = skipUi.autoSkipProgress(activeSkip?.key),
            onStay = {
                activeSkip?.let { skipUi.cancelAutoSkip(it.key) }
                if (overlayController.visible) overlayController.show()
            },
            onClick = {
                activeSkip?.let { skip ->
                    engine.seekTo(skip.segment.endMs)
                    progress.currentPosition = skip.segment.endMs
                }
                if (overlayController.visible) overlayController.show()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 18.dp)
                .offset { IntOffset(0, -skipButtonBottomPadding.value.roundToInt()) },
        )

        MobilePlayerTopBar(
            title = state.animeTitle,
            episode = ui.activeEpisode,
            dubbing = ui.activeDubbingLabel,
            playerName = ui.activeBalancerLabel,
            isDownloaded = ui.isDownloaded,
            episodeFlags = ui.activeEpisodeFlags,
            onBack = ::exitPlayer,
            visible = overlayController.visible && !locked && !endPromptVisible && !tutorialBlocksPlayback,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (overlayController.visible && !locked && !endPromptVisible && !tutorialBlocksPlayback) {
            MobilePlayerCenterControls(
                wantsPlay = wantsPlay,
                hasPrevEpisode = ui.hasPrevEpisode,
                onPlayPause = {
                    wantsPlay = !wantsPlay
                    overlayController.show()
                },
                onPrevEpisode = {
                    overlayController.show()
                    val pos = engine.positionMs.coerceAtLeast(0L)
                    reporter.saveProgress(pos, progress.duration)
                    onEvent(PlayerState.Event.PrevEpisode)
                },
                onNextEpisode = {
                    overlayController.show()
                    episodeEnd.playNextEpisode()
                },
                loading = engine.isBuffering,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        MobilePlayerOverlay(
            visible = overlayController.visible && !locked && !endPromptVisible && !tutorialBlocksPlayback,
            progress = progress,
            openingStartMs = opening?.startMs?.takeIf { state.showOpeningOnTimeline },
            openingEndMs = opening?.endMs?.takeIf { state.showOpeningOnTimeline },
            onSeekChange = { value ->
                progress.isSeeking = true
                progress.seekProgress = value
                overlayController.visible = true
                overlayController.cancelHide()
            },
            onSeekFinished = {
                val dur = progress.duration
                if (dur > 0L) {
                    val targetMs = (progress.seekProgress * dur).toLong().coerceIn(0L, dur)
                    engine.seekTo(targetMs)
                    progress.currentPosition = targetMs
                }
                progress.isSeeking = false
                overlayController.show()
            },
            showQuality = ui.qualityLabels.isNotEmpty(),
            onQuality = {
                endFlow.hideAll()
                settingsMenuPage = MobilePlayerSettingsPage.Quality
                settingsMenuOpen = true
                overlayController.visible = true
                overlayController.cancelHide()
            },
            onSpeed = {
                endFlow.hideAll()
                settingsMenuPage = MobilePlayerSettingsPage.Speed
                settingsMenuOpen = true
                overlayController.visible = true
                overlayController.cancelHide()
            },
            onLock = {
                locked = true
                overlayController.cancelHide()
                overlayController.visible = false
                unlockVisible = true
                unlockTouchToken++
            },
            onDubbing = {
                endFlow.hideAll()
                trackSheetOpen = true
                overlayController.visible = true
                overlayController.cancelHide()
            },
            onOrientation = {
                orientationSheetOpen = true
                overlayController.cancelHide()
            },
            onSettings = {
                endFlow.hideAll()
                settingsMenuPage = MobilePlayerSettingsPage.Root
                settingsMenuOpen = true
                overlayController.visible = true
                overlayController.cancelHide()
            },
            episodesAvailable = episodesHandleVisible,
            episodesExpanded = episodesExpanded,
            episodesStripVisible = episodesStripVisible,
            onEpisodesExpandedChange = { expanded ->
                onEpisodesExpandedChange(expanded)
                if (expanded) overlayController.cancelHide() else overlayController.show()
            },
            episodesStrip = {
                MobilePlayerEpisodesStrip(
                    episodes = ui.episodes,
                    currentEpisodeIndex = ui.currentEpisodeIndex,
                    animeId = state.animeId,
                    posterUrl = state.posterUrl,
                    onEpisodeSelected = { episodeNum ->
                        onEpisodesExpandedChange(false)
                        onEvent(PlayerState.Event.EpisodeSelected(episodeNum))
                        overlayController.show()
                    },
                )
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (endFlow.nextEpisodePrompt.isVisible && ui.hasNextEpisode && !tutorialBlocksPlayback) {
            MobilePlayerEndPrompt(
                title = playerNextEpisodePromptTitle(endFlow.nextEpisodePrompt),
                primaryLabel = stringResource(Res.string.player_watch_next),
                secondaryLabel = stringResource(Res.string.player_watch_again),
                onPrimary = episodeEnd::playNextEpisode,
                onSecondary = ::watchAgain,
                tertiaryLabel = stringResource(Res.string.player_exit),
                onTertiary = ::exitPlayer,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        val finalAction = endFlow.finalEpisodeActionPrompt
        if (finalAction != null && !tutorialBlocksPlayback) {
            val managesSubscriptions = finalAction == PlayerFinalEpisodeAction.ManageSubscriptions
            MobilePlayerEndPrompt(
                title = playerFinalEpisodePromptTitle(finalAction, ui.activeEpisode),
                subtitle = playerFinalEpisodePromptSubtitle(finalAction),
                primaryLabel = playerFinalEpisodePrimaryLabel(finalAction),
                secondaryLabel = stringResource(Res.string.player_watch_again),
                onPrimary = {
                    if (managesSubscriptions) {
                        episodeEnd.manageSubscriptions()
                    } else {
                        episodeEnd.rateTitle()
                    }
                },
                onSecondary = ::watchAgain,
                tertiaryLabel = stringResource(Res.string.player_exit),
                onTertiary = ::exitPlayer,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        val unavailable = endFlow.nextEpisodeUnavailable
        if (unavailable != null && unavailable.hasOtherSource && !tutorialBlocksPlayback) {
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
        } else if (unavailable != null && !tutorialBlocksPlayback) {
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

    if (trackSheetOpen && !tutorialBlocksPlayback) {
        MobilePlayerSettingsSheet(
            dubbingNames = ui.dubbingNames,
            dubbingEpisodeCounts = ui.dubbingEpisodeCounts,
            dubbingViews = ui.dubbingViews,
            dubbingSourceNames = ui.dubbingSourceNames,
            dubbingAvailability = ui.dubbingAvailability,
            selectedDubbingIndex = ui.currentDubbingIndex,
            onDubbingSelected = { index ->
                trackSheetOpen = false
                onEvent(PlayerState.Event.DubbingSelected(index, engine.positionMs))
            },
            balancerNames = ui.balancerNames,
            balancerAvailability = ui.balancerAvailability,
            balancerExternal = ui.balancerExternal,
            selectedBalancerIndex = ui.currentBalancerIndex,
            onBalancerSelected = { index ->
                trackSheetOpen = false
                onEvent(PlayerState.Event.BalancerSelected(index, engine.positionMs))
            },
            onDismiss = {
                trackSheetOpen = false
                overlayController.show()
            },
            initialTrackTab = settingsTrackTab,
            onTrackTabChanged = { settingsTrackTab = it },
        )
    }

    if (orientationSheetOpen && !tutorialBlocksPlayback) {
        MobilePlayerOrientationSheet(
            selected = state.playerOrientationMode,
            onSelected = { mode ->
                orientationSheetOpen = false
                onEvent(PlayerState.Event.OrientationModeSelected(mode))
                overlayController.show()
            },
            onDismiss = {
                orientationSheetOpen = false
                overlayController.show()
            },
        )
    }

    if (settingsMenuOpen && !tutorialBlocksPlayback) {
        val allohaTracks = state.allohaAudioTracks
        val audioNames = if (allohaTracks.isNotEmpty()) {
            allohaTracks.map { it.label }
        } else {
            engine.audioTracks.map { it.label }
        }
        val selectedAudio = if (allohaTracks.isNotEmpty()) {
            allohaTracks.indexOfFirst { it.id == state.selectedAllohaAudioId }.coerceAtLeast(0)
        } else {
            engine.selectedAudioIndex ?: 0
        }
        val allohaSubs = state.allohaSubtitles
        val subtitleNames = if (allohaSubs.isNotEmpty()) {
            allohaSubs.map { it.label }
        } else {
            engine.subtitleTracks.map { it.label }
        }
        val selectedSubtitle = if (allohaSubs.isNotEmpty()) {
            state.selectedAllohaSubtitleIndex ?: -1
        } else {
            engine.selectedSubtitleIndex ?: -1
        }

        val menuModel = MobilePlayerSettingsMenuModel(
            servers = state.servers?.streams?.keys?.toList().orEmpty(),
            selectedServer = state.servers?.selected,
            qualities = ui.qualityLabels,
            selectedQuality = ui.activeQuality,
            adaptiveQuality = ui.adaptiveQuality,
            adaptiveLimitQuality = ui.adaptiveLimitLabel,
            adaptiveLimitBest = ui.adaptiveLimitBest,
            speed = state.selectedSpeed,
            audioTrackNames = audioNames,
            selectedAudioTrackIndex = selectedAudio,
            showAudioTracks = audioNames.size > 1,
            subtitleTrackNames = subtitleNames,
            selectedSubtitleTrackIndex = selectedSubtitle,
            showSubtitleTracks = subtitleNames.isNotEmpty(),
            subtitleStyle = state.subtitleStyle,
            subtitleSyncOffsetMs = state.subtitleSyncOffsetMs,
            activeExternalSubtitleId = state.activeExternalSubtitle?.id,
            openSubtitlesAvailable = state.openSubtitlesAvailable,
            openSubtitles = state.openSubtitles,
            resizeMode = state.resizeMode,
            autoBrightness = false,
            showVolume = true,
            volumePercent = (engine.volume * 100f).roundToInt(),
            showStabilization = false,
            stabilizationEnabled = false,
            videoEnhancementMode = state.videoEnhancementMode,
            sleepTimerMinutes = sleepTimerMinutes,
            showDetails = state.animeId > 0,
            showPictureInPicture = pipHandle != null,
            showCast = true,
        )
        val menuActions = MobilePlayerSettingsMenuActions(
            onServerSelected = { server ->
                val pos = engine.positionMs.coerceAtLeast(0L)
                reporter.saveProgress(pos, progress.duration)
                onEvent(PlayerState.Event.ServerSelected(server, pos))
            },
            onQualitySelected = { quality ->
                val pos = engine.positionMs.coerceAtLeast(0L)
                reporter.saveProgress(pos, progress.duration)
                onEvent(PlayerState.Event.QualitySelected(quality, pos))
            },
            onAdaptiveQualityChange = { onEvent(PlayerState.Event.AdaptiveQualityToggled(it)) },
            onAdaptiveLimitSelected = { quality ->
                onEvent(
                    PlayerState.Event.AdaptiveQualityLimitSelected(
                        quality,
                        engine.positionMs.coerceAtLeast(0L),
                    ),
                )
            },
            onAdaptiveLimitBestSelected = { onEvent(PlayerState.Event.AdaptiveQualityLimitBestSelected) },
            onSpeedSelected = { onEvent(PlayerState.Event.SpeedSelected(it)) },
            onAudioTrackSelected = { index ->
                if (allohaTracks.isNotEmpty()) {
                    allohaTracks.getOrNull(index)?.let { track ->
                        onEvent(PlayerState.Event.AllohaAudioTrackSelected(track.id, engine.positionMs))
                    }
                } else {
                    engine.selectAudioTrack(index)
                }
            },
            onSubtitleTrackSelected = { index ->
                if (allohaSubs.isNotEmpty()) {
                    onEvent(PlayerState.Event.AllohaSubtitleSelected(index.takeIf { it >= 0 }, engine.positionMs))
                } else {
                    engine.selectSubtitleTrack(index.takeIf { it >= 0 })
                }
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
                onEvent(PlayerState.Event.OpenSubtitlesTrackSelected(item, engine.positionMs))
            },
            onResizeModeSelected = { onEvent(PlayerState.Event.ResizeModeSelected(it)) },
            onAutoBrightnessChange = {},
            onVolumeChange = { percent -> engine.setPlayerVolume(percent / 100f) },
            onStabilizationChange = {},
            onVideoEnhancementModeChange = { onEvent(PlayerState.Event.VideoEnhancementModeSelected(it)) },
            onSleepTimerSelected = { minutes ->
                sleepTimerMinutes = minutes
                sleepTimerEndAtMs = if (minutes > 0) {
                    currentEpochMillis() + minutes * 60_000L
                } else {
                    0L
                }
            },
            onDetails = {
                settingsMenuOpen = false
                onEvent(PlayerState.Event.OpenDetails)
            },
            onPictureInPicture = {
                settingsMenuOpen = false
                pipHandle?.start()
            },
        )
        MobilePlayerSettingsMenuSheet(
            model = menuModel,
            actions = menuActions,
            onDismiss = {
                settingsMenuOpen = false
                overlayController.show()
            },
            initialPage = settingsMenuPage,
        )
    }
}

private val MOBILE_PLAYER_UNLOCK_VISIBLE_DURATION = 3.seconds
