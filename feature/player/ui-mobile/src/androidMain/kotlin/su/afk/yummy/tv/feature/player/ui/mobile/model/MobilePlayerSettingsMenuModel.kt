package su.afk.yummy.tv.feature.player.ui.mobile.model

import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState

/** Всё, что единое меню настроек показывает: значения пунктов и доступность необязательных. */
internal data class MobilePlayerSettingsMenuModel(
    val servers: List<String>,
    val selectedServer: String?,
    val qualities: List<String>,
    val selectedQuality: String?,
    val adaptiveQuality: Boolean,
    val adaptiveLimitQuality: String?,
    val adaptiveLimitBest: Boolean,
    val speed: Float,
    val audioTrackNames: List<String>,
    val selectedAudioTrackIndex: Int,
    val showAudioTracks: Boolean,
    val subtitleTrackNames: List<String>,
    val selectedSubtitleTrackIndex: Int,
    val showSubtitleTracks: Boolean,
    val subtitleStyle: PlayerSubtitleStyleSettings,
    val subtitleSyncOffsetMs: Long,
    val activeExternalSubtitleId: String?,
    val openSubtitlesAvailable: Boolean,
    val openSubtitles: OpenSubtitlesUiState,
    val resizeMode: PlayerResizeMode,
    val autoBrightness: Boolean,
    val showVolume: Boolean,
    val volumePercent: Int,
    val showStabilization: Boolean,
    val stabilizationEnabled: Boolean,
    val videoEnhancementMode: VideoEnhancementMode,
    /** Выбранный интервал автовыключения в минутах; 0 — таймер выключен. */
    val sleepTimerMinutes: Int,
    val showDetails: Boolean,
    val showPictureInPicture: Boolean,
    val showCast: Boolean,
)

/** Действия единого меню настроек. */
internal class MobilePlayerSettingsMenuActions(
    val onServerSelected: (String) -> Unit,
    val onQualitySelected: (String) -> Unit,
    val onAdaptiveQualityChange: (Boolean) -> Unit,
    val onAdaptiveLimitSelected: (String) -> Unit,
    val onAdaptiveLimitBestSelected: () -> Unit,
    val onSpeedSelected: (Float) -> Unit,
    val onAudioTrackSelected: (Int) -> Unit,
    val onSubtitleTrackSelected: (Int) -> Unit,
    val onSubtitleStyleChange: (PlayerSubtitleStyleSettings) -> Unit,
    val onSubtitleSyncOffsetChange: (Long) -> Unit,
    val onOpenSubtitlesOpened: () -> Unit,
    val onOpenSubtitlesLanguageChange: (String) -> Unit,
    val onOpenSubtitlesQueryChange: (String) -> Unit,
    val onOpenSubtitlesSeasonChange: (Int) -> Unit,
    val onOpenSubtitlesEpisodeChange: (Int) -> Unit,
    val onOpenSubtitlesMediaTypeChange: (OpenSubtitlesMediaType) -> Unit,
    val onOpenSubtitlesCandidateSelected: (OpenSubtitlesCandidateTitle) -> Unit,
    val onOpenSubtitlesSearchSubmit: () -> Unit,
    val onOpenSubtitlesTrackSelected: (OpenSubtitlesItem) -> Unit,
    val onResizeModeSelected: (PlayerResizeMode) -> Unit,
    val onAutoBrightnessChange: (Boolean) -> Unit,
    val onVolumeChange: (Int) -> Unit,
    val onStabilizationChange: (Boolean) -> Unit,
    val onVideoEnhancementModeChange: (VideoEnhancementMode) -> Unit,
    val onSleepTimerSelected: (Int) -> Unit,
    val onDetails: () -> Unit,
    val onPictureInPicture: () -> Unit,
)
