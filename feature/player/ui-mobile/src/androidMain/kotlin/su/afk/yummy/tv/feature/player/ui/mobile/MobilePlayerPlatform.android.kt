package su.afk.yummy.tv.feature.player.ui.mobile

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.service.PlayerServiceWarmupEffect
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.pip.MobilePlayerPipController
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobileNativePlayerAndroid

@Composable
internal actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
internal actual fun MobilePlayerPlatformSetup(
    orientationMode: PlayerOrientationMode,
    onNavigateBack: () -> Unit,
    hasOpenSheet: Boolean,
    onDismissSheets: () -> Unit,
) {
    // Сервис плеера поднимается параллельно с извлечением ссылки и переживает смену серии.
    PlayerServiceWarmupEffect()
    HideMobilePlayerSystemBars(hide = true)
    ApplyPlayerOrientation(orientationMode)

    val context = LocalContext.current
    BackHandler {
        if (hasOpenSheet) {
            onDismissSheets()
        } else if (!MobilePlayerPipController.enterOnBack(context)) {
            onNavigateBack()
        }
    }
}

@Composable
internal actual fun isLandscapeOrientation(): Boolean =
    LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

@Composable
internal actual fun isCompactPortraitScreen(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
        configuration.screenWidthDp < 600
}

@Composable
internal actual fun currentScreenWidthDp(): Int = LocalConfiguration.current.screenWidthDp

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
    MobileNativePlayerAndroid(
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

@Composable
private fun ApplyPlayerOrientation(mode: PlayerOrientationMode) {
    val context = LocalContext.current
    val activity = remember(context) { MobilePlayerPipController.findActivity(context) }

    DisposableEffect(activity, mode) {
        val targetOrientation = when (mode) {
            PlayerOrientationMode.SYSTEM -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            PlayerOrientationMode.SENSOR_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            PlayerOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (activity != null && activity.requestedOrientation != targetOrientation) {
            activity.requestedOrientation = targetOrientation
        }
        onDispose {
            if (activity != null &&
                !activity.isFinishing &&
                activity.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
}

@Composable
private fun HideMobilePlayerSystemBars(hide: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { MobilePlayerPipController.findActivity(context) }

    DisposableEffect(activity, view, hide) {
        if (!hide) return@DisposableEffect onDispose {}
        val window = activity?.window
            ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val previousBehavior = controller.systemBarsBehavior

        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            if (!activity.isFinishing) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = previousBehavior
            }
        }
    }
}
