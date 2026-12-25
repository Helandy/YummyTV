package su.afk.yummy.tv.feature.player.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform

@Composable
internal actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) = Unit

@Composable
internal actual fun MobilePlayerPlatformSetup(
    orientationMode: PlayerOrientationMode,
    onNavigateBack: () -> Unit,
    hasOpenSheet: Boolean,
    onDismissSheets: () -> Unit,
) = Unit

@Composable
internal actual fun isLandscapeOrientation(): Boolean = true

@Composable
internal actual fun isCompactPortraitScreen(): Boolean = false

@Composable
internal actual fun currentScreenWidthDp(): Int = 1280

@Composable
internal actual fun MobileNativePlayer(
    state: PlayerState.State,
    ui: PlayerPlaybackUiState,
    streamUrl: String,
    videoTransform: MobileVideoTransform,
    onVideoTransformChanged: (MobileVideoTransform) -> Unit,
    onEvent: (PlayerState.Event) -> Unit,
    nextEpisodeUnavailable: PlayerNextEpisodeUnavailable?,
    onNextEpisodeUnavailableShown: () -> Unit,
    episodesExpanded: Boolean,
    onEpisodesExpandedChange: (Boolean) -> Unit,
    modifier: Modifier,
) = Unit
