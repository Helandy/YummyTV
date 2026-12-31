package su.afk.yummy.tv.feature.player.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_name_prefix
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerErrorSheetsHost
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSkipToast
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerStreamErrorView
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerStreamLoadingView

@Composable
fun PlayerMobileScreen(
    dest: PlayerDestination,
    state: PlayerState.State,
    effect: Flow<PlayerState.Effect>,
    onEvent: (PlayerState.Event) -> Unit,
) {
    var showErrorBalancerSheet by rememberSaveable { mutableStateOf(false) }
    var showErrorDubbingSheet by rememberSaveable { mutableStateOf(false) }
    var showErrorQualitySheet by rememberSaveable { mutableStateOf(false) }
    var sourceToastText by remember { mutableStateOf<String?>(null) }
    var sourceToastLong by remember { mutableStateOf(false) }
    var nextEpisodeUnavailable by remember { mutableStateOf<PlayerNextEpisodeUnavailable?>(null) }
    effect.collectAsEffect { eff ->
        when (eff) {
            is PlayerState.Effect.ShowToast -> {
                sourceToastLong = eff.long
                sourceToastText = eff.message
            }

            is PlayerState.Effect.ShowNextEpisodeUnavailable -> nextEpisodeUnavailable = eff.info
        }
    }
    LaunchedEffect(sourceToastText) {
        if (sourceToastText != null) {
            delay(if (sourceToastLong) SOURCE_TOAST_LONG_DURATION_MS else SOURCE_TOAST_DURATION_MS)
            sourceToastText = null
        }
    }
    LaunchedEffect(dest) {
        onEvent(PlayerState.Event.NavigateToDestination(dest))
    }

    val playerNamePrefix = stringResource(Res.string.player_name_prefix)
    val uiState = rememberPlayerPlaybackUiState(state, playerNamePrefix)
    var episodesExpanded by rememberSaveable { mutableStateOf(false) }

    MobilePlayerPlatformSetup(
        orientationMode = state.playerOrientationMode,
        onNavigateBack = { onEvent(PlayerState.Event.Back) },
        hasOpenSheet = showErrorBalancerSheet || showErrorDubbingSheet || showErrorQualitySheet,
        onDismissSheets = {
            showErrorBalancerSheet = false
            showErrorDubbingSheet = false
            showErrorQualitySheet = false
        },
    )

    val videoTransform = MobileVideoTransform(
        scale = state.mobileVideoScale,
        offset = Offset(state.mobileVideoOffsetX, state.mobileVideoOffsetY),
    )
    val streamUrl = state.streamUrl
    val kodikBlockedError = state.kodikBlockedError
    val playerError = state.playerError

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("player_screen"),
    ) {
        when {
            kodikBlockedError != null -> MobilePlayerStreamErrorView(
                uiState = uiState,
                title = kodikBlockedError,
                isKodikBlocked = true,
                onRetry = { onEvent(PlayerState.Event.RetryStream) },
                onOpenQualitySheet = { showErrorQualitySheet = true },
                onOpenBalancerSheet = { showErrorBalancerSheet = true },
                onOpenDubbingSheet = { showErrorDubbingSheet = true },
                onBack = { onEvent(PlayerState.Event.Back) },
            )

            playerError != null -> MobilePlayerStreamErrorView(
                uiState = uiState,
                title = playerError,
                isKodikBlocked = false,
                onRetry = { onEvent(PlayerState.Event.RetryStream) },
                onOpenQualitySheet = { showErrorQualitySheet = true },
                onOpenBalancerSheet = { showErrorBalancerSheet = true },
                onOpenDubbingSheet = { showErrorDubbingSheet = true },
                onBack = { onEvent(PlayerState.Event.Back) },
            )

            streamUrl != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                MobileNativePlayer(
                    state = state,
                    ui = uiState,
                    streamUrl = streamUrl,
                    videoTransform = videoTransform,
                    onVideoTransformChanged = { transform ->
                        onEvent(
                            PlayerState.Event.MobileVideoTransformChanged(
                                scale = transform.scale,
                                offsetX = transform.offset.x,
                                offsetY = transform.offset.y,
                            ),
                        )
                    },
                    onEvent = onEvent,
                    nextEpisodeUnavailable = nextEpisodeUnavailable,
                    onNextEpisodeUnavailableShown = { nextEpisodeUnavailable = null },
                    episodesExpanded = episodesExpanded,
                    onEpisodesExpandedChange = { episodesExpanded = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> MobilePlayerStreamLoadingView(
                state = state,
                uiState = uiState,
                onOpenBalancerSheet = { showErrorBalancerSheet = true },
                onOpenDubbingSheet = { showErrorDubbingSheet = true },
            )
        }

        MobilePlayerSkipToast(
            text = sourceToastText,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
        )

        MobilePlayerErrorSheetsHost(
            uiState = uiState,
            showBalancerSheet = showErrorBalancerSheet,
            showQualitySheet = showErrorQualitySheet,
            showDubbingSheet = showErrorDubbingSheet,
            onDismissBalancerSheet = { showErrorBalancerSheet = false },
            onDismissQualitySheet = { showErrorQualitySheet = false },
            onDismissDubbingSheet = { showErrorDubbingSheet = false },
            onEvent = onEvent,
        )
    }
}

private const val SOURCE_TOAST_DURATION_MS = 2_000L
private const val SOURCE_TOAST_LONG_DURATION_MS = 7_000L
