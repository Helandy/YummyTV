package su.afk.yummy.tv.feature.settings.mapper

import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.SettingsSnapshot
import su.afk.yummy.tv.feature.settings.SettingsState

internal fun SettingsState.State.withSettingsSnapshot(
    snapshot: SettingsSnapshot,
    nowMillis: Long,
): SettingsState.State = copy(
    appTheme = snapshot.appTheme,
    backgroundStyle = snapshot.backgroundStyle,
    navTransitionStyle = snapshot.navTransitionStyle,
    mobileNavigationBarStyle = snapshot.mobileNavigationBarStyle,
    posterCardSize = snapshot.posterCardSize,
    titleCardLayout = snapshot.titleCardLayout,
    showCatalogTitleYear = snapshot.showCatalogTitleYear,
    showEpisodeFlags = snapshot.showEpisodeFlags,
    minimalDetails = snapshot.minimalDetails,
    newEpisodesSectionEnabled = snapshot.homeBlocks.any {
        it.kind == HomeBlockKind.MY_NEW_EPISODES && it.enabled
    },
    homeBlocks = snapshot.homeBlocks.toImmutableList(),
    detailsSections = snapshot.detailsSections.toImmutableList(),
    seasonalThemeOverride = snapshot.seasonalThemeOverride,
    seasonalDecorationsEnabled = snapshot.seasonalDecorationsEnabled,
    seasonalTheme = snapshot.seasonalThemeOverride ?: seasonalThemeAt(nowMillis),
    newEpisodesSources = snapshot.newEpisodesSources,
    showLibraryTitleYear = snapshot.showLibraryTitleYear,
    libraryContinueWatchingCardSize = snapshot.libraryContinueWatchingCardSize,
    preferredVideoQuality = snapshot.preferredVideoQuality,
    adaptiveVideoQualityEnabled = snapshot.adaptiveVideoQualityEnabled,
    tvViewerPickerOnStart = snapshot.tvViewerPickerOnStart,
    watchNextEnabled = snapshot.watchNextEnabled,
    autoSkipOpeningsEndings = snapshot.autoSkipOpeningsEndings,
    autoSkipDelaySeconds = snapshot.autoSkipDelaySeconds,
    showOpeningOnTimeline = snapshot.showOpeningOnTimeline,
    autoPlayNextEpisode = snapshot.autoPlayNextEpisode,
    nextEpisodeSwitchDelaySeconds = snapshot.nextEpisodeSwitchDelaySeconds,
    playerControlsAutoHideSeconds = snapshot.playerControlsAutoHideSeconds,
    pictureInPictureEnabled = snapshot.pictureInPictureEnabled,
    holdToConfirmEnabled = snapshot.holdToConfirmEnabled,
    playerOrientationMode = snapshot.playerOrientationMode,
    suggestNextEpisodeOnWatched = snapshot.suggestNextEpisodeOnWatched,
    autoManageLibraryLists = snapshot.autoManageLibraryLists,
    watchedThresholds = snapshot.watchedThresholds,
    tvPlayerVolumeKeysEnabled = snapshot.tvPlayerVolumeKeysEnabled,
    advancedPlayerVolumeEnabled = snapshot.advancedPlayerVolumeEnabled,
    volumeStabilizationEnabled = snapshot.volumeStabilizationEnabled,
    videoEnhancementMode = snapshot.videoEnhancementMode,
    disableVideoEnhancementOn1080p = snapshot.disableVideoEnhancementOn1080p,
    keepVideoEnhancementOnFrameDrops = snapshot.keepVideoEnhancementOnFrameDrops,
    audioFocusDisabled = snapshot.audioFocusDisabled,
    playerBufferProfile = snapshot.playerBufferProfile,
    browserUserAgentProfile = snapshot.browserUserAgentProfile,
    videoExportAutoEnabled = snapshot.videoExportAutoEnabled,
    videoDownloadWifiOnly = snapshot.videoDownloadWifiOnly,
    yaniApplicationToken = snapshot.yaniApplicationToken,
    contentLanguage = snapshot.contentLanguage,
    libraryTabOrder = snapshot.libraryTabOrder.toImmutableList(),
)
