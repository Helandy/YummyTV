package su.afk.yummy.tv.feature.player.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform

@Composable
internal expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)

@Composable
internal expect fun MobilePlayerPlatformSetup(
    orientationMode: PlayerOrientationMode,
    onNavigateBack: () -> Unit,
    hasOpenSheet: Boolean,
    onDismissSheets: () -> Unit,
)

@Composable
internal expect fun isLandscapeOrientation(): Boolean

@Composable
internal expect fun isCompactPortraitScreen(): Boolean

@Composable
internal expect fun currentScreenWidthDp(): Int

@Composable
internal expect fun MobileNativePlayer(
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
)
