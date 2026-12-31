package su.afk.yummy.tv.feature.player.ui.tv.view.player.exo

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.media3.common.Player
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerProgressReporter
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerTrackMenu
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerTrackOption
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerVolumeController
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.tv.model.PanelReturnFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.TvOpenSubtitlesActions
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerFocusRequesters
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerPanelsState
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerPanelsHost

@Composable
internal fun BoxScope.TvExoPlayerPanelsSection(
    state: PlayerState.State,
    playback: PlayerPlaybackUiState,
    player: Player,
    panels: TvPlayerPanelsState,
    focus: TvPlayerFocusRequesters,
    progress: PlayerPlaybackProgressState,
    reporter: PlayerProgressReporter,
    trackMenu: PlayerTrackMenu,
    volumeController: PlayerVolumeController,
    speeds: List<Float>,
    activeQuality: String?,
    activeSpeed: Float,
    playerVolumePercent: Int,
    advancedVolumeEnabled: Boolean,
    onDubbingSelected: (Int, Long) -> Unit,
    onBalancerSelected: (Int, Long) -> Unit,
    onPlayerEvent: (PlayerState.Event) -> Unit,
    onInteraction: () -> Unit,
    onExitPanelDown: (PanelReturnFocusTarget) -> Unit,
) {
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
        onExitPanelDown = onExitPanelDown,
    )
}
