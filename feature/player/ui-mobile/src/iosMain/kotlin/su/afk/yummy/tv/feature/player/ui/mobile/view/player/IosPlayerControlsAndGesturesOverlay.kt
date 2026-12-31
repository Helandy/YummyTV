package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.player.PlayerSkipSegment
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBufferingIndicator
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerEpisodeEndController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerActiveSkip
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.model.StepSeekDirection
import su.afk.yummy.tv.feature.player.ui.mobile.engine.IosAvPlayerEngine
import su.afk.yummy.tv.feature.player.ui.mobile.model.IosPlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVerticalGestureZone
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerCenterControls
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerEpisodesStrip
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerGestureIndicator
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerGestureLayer
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerOverlay
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSeekRipple
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSkipButton
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSpeedBoostIndicator
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerTopBar
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerZoomIndicator

@Composable
internal fun BoxScope.IosPlayerControlsAndGesturesOverlay(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    engine: IosAvPlayerEngine,
    progress: PlayerPlaybackProgressState,
    reporter: PlayerProgressReporter,
    overlayController: MobilePlayerOverlayController,
    gestureController: IosPlayerGestureController,
    seekToast: PlayerStepSeekToastState,
    skipUi: PlayerSkipUiState,
    episodeEnd: PlayerEpisodeEndController,
    videoTransform: MobileVideoTransform,
    activeSkip: PlayerActiveSkip?,
    opening: PlayerSkipSegment?,
    wantsPlay: Boolean,
    locked: Boolean,
    anySheetOpen: Boolean,
    tutorialVisible: Boolean,
    tutorialBlocksPlayback: Boolean,
    endPromptVisible: Boolean,
    episodesHandleVisible: Boolean,
    episodesExpanded: Boolean,
    episodesStripVisible: Boolean,
    overlayExtraBottom: Dp,
    onEpisodesExpandedChange: (Boolean) -> Unit,
    onTapWhenLocked: () -> Unit,
    onDoubleTap: (StepSeekDirection) -> Unit,
    onTogglePlay: () -> Unit,
    onOpenSettingsPage: (MobilePlayerSettingsPage) -> Unit,
    onOpenTrackSheet: () -> Unit,
    onOpenOrientationSheet: () -> Unit,
    onLock: () -> Unit,
    onBack: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    MobilePlayerGestureLayer(
        enabled = !anySheetOpen && !tutorialVisible && !endPromptVisible,
        locked = locked,
        onTap = {
            if (locked) onTapWhenLocked() else overlayController.toggle()
        },
        onDoubleTap = onDoubleTap,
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

    val chromeVisible = overlayController.visible && !locked && !endPromptVisible && !tutorialBlocksPlayback
    MobilePlayerTopBar(
        title = state.animeTitle,
        episode = ui.activeEpisode,
        dubbing = ui.activeDubbingLabel,
        playerName = ui.activeBalancerLabel,
        isDownloaded = ui.isDownloaded,
        episodeFlags = ui.activeEpisodeFlags,
        onBack = onBack,
        visible = chromeVisible,
        modifier = Modifier.align(Alignment.TopCenter),
    )

    if (chromeVisible) {
        MobilePlayerCenterControls(
            wantsPlay = wantsPlay,
            hasPrevEpisode = ui.hasPrevEpisode,
            onPlayPause = onTogglePlay,
            onPrevEpisode = {
                overlayController.show()
                val pos = engine.positionMs.coerceAtLeast(0L)
                reporter.saveProgress(pos, progress.duration)
                onEvent(PlayerState.Event.PrevEpisode)
            },
            onNextEpisode = {
                overlayController.show()
                episodeEnd.requestNextEpisodeFromControls()
            },
            loading = engine.isBuffering,
            modifier = Modifier.align(Alignment.Center),
        )
    }

    MobilePlayerOverlay(
        visible = chromeVisible,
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
        onQuality = { onOpenSettingsPage(MobilePlayerSettingsPage.Quality) },
        onSpeed = { onOpenSettingsPage(MobilePlayerSettingsPage.Speed) },
        onLock = onLock,
        onDubbing = onOpenTrackSheet,
        onOrientation = onOpenOrientationSheet,
        onSettings = { onOpenSettingsPage(MobilePlayerSettingsPage.Root) },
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

    val skipButtonBottomPadding = animateDpAsState(
        targetValue = if (overlayController.visible) 132.dp + overlayExtraBottom else 36.dp,
        animationSpec = tween(durationMillis = 220),
        label = "iosSkipButtonBottom",
    )
    MobilePlayerSkipButton(
        skip = activeSkip.takeUnless { !chromeVisible },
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
            .offset { IntOffset(0, -skipButtonBottomPadding.value.roundToPx()) },
    )
}
