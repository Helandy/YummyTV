package su.afk.yummy.tv.feature.player.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.utils.IosPlayerWindowBridge
import su.afk.yummy.tv.feature.player.ui.mobile.view.IosMobileNativePlayer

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
) {
    DisposableEffect(Unit) {
        IosPlayerWindowBridge.enterPlayer(mode = orientationMode, hideBars = true)
        onDispose {
            IosPlayerWindowBridge.exitPlayer()
        }
    }
    LaunchedEffect(orientationMode) {
        IosPlayerWindowBridge.updateOrientation(orientationMode)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun isLandscapeOrientation(): Boolean {
    val size = LocalWindowInfo.current.containerSize
    return size.width > size.height
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun isCompactPortraitScreen(): Boolean {
    val size = LocalWindowInfo.current.containerSize
    return size.height >= size.width
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun currentScreenWidthDp(): Int {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    return (LocalWindowInfo.current.containerSize.width / density).toInt()
}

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
) {
    IosMobileNativePlayer(
        state = state,
        ui = ui,
        streamUrl = streamUrl,
        videoTransform = videoTransform,
        onVideoTransformChanged = onVideoTransformChanged,
        onEvent = onEvent,
        nextEpisodeUnavailable = nextEpisodeUnavailable,
        onNextEpisodeUnavailableShown = onNextEpisodeUnavailableShown,
        episodesExpanded = episodesExpanded,
        onEpisodesExpandedChange = onEpisodesExpandedChange,
        modifier = modifier,
    )
}
