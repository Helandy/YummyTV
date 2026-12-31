package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.mobile.engine.IosAvPlayerEngine
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuActions
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsMenuModel
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerSettingsPage
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import su.afk.yummy.tv.feature.player.ui.mobile.view.IosPipHandle
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerOrientationSheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSettingsMenuSheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSettingsSheet
import kotlin.math.roundToInt

@Composable
internal fun IosPlayerSheetsHost(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    engine: IosAvPlayerEngine,
    progress: PlayerPlaybackProgressState,
    reporter: PlayerProgressReporter,
    overlayController: MobilePlayerOverlayController,
    pipHandle: IosPipHandle?,
    sleepTimerMinutes: Int,
    tutorialBlocksPlayback: Boolean,
    trackSheetOpen: Boolean,
    orientationSheetOpen: Boolean,
    settingsMenuOpen: Boolean,
    settingsMenuPage: MobilePlayerSettingsPage,
    settingsTrackTab: MobilePlayerTrackSettingsTab,
    onTrackSheetOpenChange: (Boolean) -> Unit,
    onOrientationSheetOpenChange: (Boolean) -> Unit,
    onSettingsMenuOpenChange: (Boolean) -> Unit,
    onTrackTabChanged: (MobilePlayerTrackSettingsTab) -> Unit,
    onSleepTimerChanged: (Int, Long) -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
) {
    if (tutorialBlocksPlayback) return

    if (trackSheetOpen) {
        MobilePlayerSettingsSheet(
            dubbingNames = ui.dubbingNames,
            dubbingEpisodeCounts = ui.dubbingEpisodeCounts,
            dubbingViews = ui.dubbingViews,
            dubbingSourceNames = ui.dubbingSourceNames,
            dubbingAvailability = ui.dubbingAvailability,
            selectedDubbingIndex = ui.currentDubbingIndex,
            onDubbingSelected = { index ->
                onTrackSheetOpenChange(false)
                onEvent(PlayerState.Event.DubbingSelected(index, engine.positionMs))
            },
            balancerNames = ui.balancerNames,
            balancerAvailability = ui.balancerAvailability,
            balancerExternal = ui.balancerExternal,
            selectedBalancerIndex = ui.currentBalancerIndex,
            onBalancerSelected = { index ->
                onTrackSheetOpenChange(false)
                onEvent(PlayerState.Event.BalancerSelected(index, engine.positionMs))
            },
            onDismiss = {
                onTrackSheetOpenChange(false)
                overlayController.show()
            },
            initialTrackTab = settingsTrackTab,
            onTrackTabChanged = onTrackTabChanged,
        )
    }

    if (orientationSheetOpen) {
        MobilePlayerOrientationSheet(
            selected = state.playerOrientationMode,
            onSelected = { mode ->
                onOrientationSheetOpenChange(false)
                onEvent(PlayerState.Event.OrientationModeSelected(mode))
                overlayController.show()
            },
            onDismiss = {
                onOrientationSheetOpenChange(false)
                overlayController.show()
            },
        )
    }

    if (!settingsMenuOpen) return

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
            val endAtMs = if (minutes > 0) currentEpochMillis() + minutes * 60_000L else 0L
            onSleepTimerChanged(minutes, endAtMs)
        },
        onDetails = {
            onSettingsMenuOpenChange(false)
            onEvent(PlayerState.Event.OpenDetails)
        },
        onPictureInPicture = {
            onSettingsMenuOpenChange(false)
            pipHandle?.start()
        },
    )
    MobilePlayerSettingsMenuSheet(
        model = menuModel,
        actions = menuActions,
        onDismiss = {
            onSettingsMenuOpenChange(false)
            overlayController.show()
        },
        initialPage = settingsMenuPage,
    )
}
