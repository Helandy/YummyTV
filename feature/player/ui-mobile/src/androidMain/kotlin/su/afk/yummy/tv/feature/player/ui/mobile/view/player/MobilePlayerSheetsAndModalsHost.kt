package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.media3.common.Player
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSleepTimerState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerTrackMenu
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerTrackOption
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.mobile.cast.MobileCastingIndicator
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileCastConnectionState
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuActions
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuModel
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerOrientationSheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSettingsMenuSheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSettingsSheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerUnlockButton
import su.afk.yummy.tv.feature.player.ui.mobile.view.tutorial.MobilePlayerGestureTutorial

@Composable
internal fun BoxScope.MobilePlayerSheetsAndModalsHost(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    player: Player,
    progress: PlayerPlaybackProgressState,
    reporter: PlayerProgressReporter,
    trackMenu: PlayerTrackMenu,
    gestures: MobilePlayerGestureController,
    volumeController: PlayerVolumeController,
    sleepTimer: PlayerSleepTimerState,
    overlay: MobilePlayerOverlayController,
    renderedQuality: String?,
    selectedSpeed: Float,
    advancedVolumeEnabled: Boolean,
    playerVolumePercent: Int,
    supportsPictureInPicture: Boolean,
    castSupported: Boolean,
    castConnection: MobileCastConnectionState,
    isInPictureInPictureMode: Boolean,
    tutorialBlocksPlayback: Boolean,
    tutorialVisible: Boolean,
    locked: Boolean,
    unlockVisible: Boolean,
    settingsMenuOpen: Boolean,
    settingsMenuPage: MobilePlayerSettingsPage,
    orientationSheetOpen: Boolean,
    trackSheetOpen: Boolean,
    settingsTrackTab: MobilePlayerTrackSettingsTab,
    onDismissSettingsMenu: () -> Unit,
    onDismissOrientationSheet: () -> Unit,
    onDismissTrackSheet: () -> Unit,
    onTrackTabChanged: (MobilePlayerTrackSettingsTab) -> Unit,
    onEnterPip: () -> Unit,
    onUnlock: () -> Unit,
    onUnlockTouched: () -> Unit,
    onStopCasting: () -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    val sheetsAllowed = !isInPictureInPictureMode && !tutorialBlocksPlayback
    if (settingsMenuOpen && sheetsAllowed) {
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
                onOpenSubtitlesCandidateSelected = {
                    onEvent(PlayerState.Event.OpenSubtitlesCandidateSelected(it))
                },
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
                onPictureInPicture = onEnterPip,
            ),
            onDismiss = onDismissSettingsMenu,
            initialPage = settingsMenuPage,
        )
    }

    if (orientationSheetOpen && sheetsAllowed) {
        MobilePlayerOrientationSheet(
            selected = state.playerOrientationMode,
            onSelected = { mode ->
                onDismissOrientationSheet()
                onEvent(PlayerState.Event.OrientationModeSelected(mode))
                overlay.show()
            },
            onDismiss = onDismissOrientationSheet,
        )
    }

    if (trackSheetOpen && sheetsAllowed) {
        MobilePlayerSettingsSheet(
            dubbingNames = ui.dubbingNames,
            dubbingEpisodeCounts = ui.dubbingEpisodeCounts,
            dubbingViews = ui.dubbingViews,
            dubbingSourceNames = ui.dubbingSourceNames,
            dubbingAvailability = ui.dubbingAvailability,
            selectedDubbingIndex = ui.currentDubbingIndex,
            onDubbingSelected = {
                onEvent(PlayerState.Event.DubbingSelected(it, player.currentPosition))
            },
            balancerNames = ui.balancerNames,
            balancerAvailability = ui.balancerAvailability,
            balancerExternal = ui.balancerExternal,
            selectedBalancerIndex = ui.currentBalancerIndex,
            onBalancerSelected = { index ->
                onEvent(PlayerState.Event.BalancerSelected(index, player.currentPosition))
            },
            onDismiss = onDismissTrackSheet,
            initialTrackTab = settingsTrackTab,
            onTrackTabChanged = onTrackTabChanged,
        )
    }

    if (tutorialVisible) {
        MobilePlayerGestureTutorial(
            onDismiss = { onEvent(PlayerState.Event.MobileGestureTutorialDismissed) },
        )
    }

    MobilePlayerUnlockButton(
        visible = locked && unlockVisible && sheetsAllowed,
        onUnlock = onUnlock,
        holdRequired = state.holdToConfirmEnabled,
        onTouched = onUnlockTouched,
        modifier = Modifier.align(Alignment.CenterStart),
    )

    // Последний ребёнок Box - только так кнопка отключения гарантированно получает тапы
    // (иначе их перехватывает MobilePlayerGestureLayer выше по дереву). Сам индикатор не
    // перехватывает тапы вне кнопки, поэтому жесты и таймлайн/контролы под ним не глушатся.
    if (castConnection.isCasting) {
        MobileCastingIndicator(
            deviceName = castConnection.deviceName,
            onStopCasting = onStopCasting,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
