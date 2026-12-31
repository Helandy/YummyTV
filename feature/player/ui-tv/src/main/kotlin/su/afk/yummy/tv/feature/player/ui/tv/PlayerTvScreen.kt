package su.afk.yummy.tv.feature.player.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.mapper.loadingTextRes
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.service.PlayerServiceWarmupEffect
import su.afk.yummy.tv.feature.player.ui.tv.model.PlayerControlFocusTarget
import su.afk.yummy.tv.feature.player.ui.tv.model.TvPlayerExitState
import su.afk.yummy.tv.feature.player.ui.tv.view.TvKodikBlockedOverlay
import su.afk.yummy.tv.feature.player.ui.tv.view.TvPlayerBackgroundExitEffect
import su.afk.yummy.tv.feature.player.ui.tv.view.TvPlayerErrorRecoveryPanels
import su.afk.yummy.tv.feature.player.ui.tv.view.TvStreamErrorOverlay
import su.afk.yummy.tv.feature.player.ui.tv.view.TvStreamLoadingView
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TV_PLAYER_INLINE_TOAST_DURATION
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TV_PLAYER_INLINE_TOAST_LONG_DURATION
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvExoPlayerView
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerInlineToast
import su.afk.yummy.tv.feature.player.ui.tv.view.tutorial.TvPlayerControlsTutorial
import kotlin.time.Duration.Companion.seconds

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun PlayerTvScreenDefaultPreview() = ScreenPreviewTheme {
    PlayerTvScreen(
        dest = PlayerDestination(iframeUrl = "", animeTitle = "", episode = "", playerName = ""),
        state = PlayerState.State(),
        effect = emptyFlow(),
        onEvent = {},
    )
}

@Composable
fun PlayerTvScreen(
    dest: PlayerDestination,
    state: PlayerState.State,
    effect: Flow<PlayerState.Effect>,
    onEvent: (PlayerState.Event) -> Unit,
) {
    LaunchedEffect(dest) {
        onEvent(PlayerState.Event.NavigateToDestination(dest))
    }
    // Сервис плеера поднимается параллельно с извлечением ссылки и переживает смену серии.
    PlayerServiceWarmupEffect()

    val exitState = remember { TvPlayerExitState() }
    TvPlayerBackgroundExitEffect {
        exitState.request()
        onEvent(PlayerState.Event.TvAppBackgrounded)
    }

    val pressBackAgainText = stringResource(R.string.player_press_back_again)
    val playerNamePrefix = stringResource(R.string.player_name_prefix)
    val uiState = rememberPlayerPlaybackUiState(
        state = state,
        playerNamePrefix = playerNamePrefix,
    )
    val coroutineScope = rememberCoroutineScope()
    var backPressedOnce by remember { mutableStateOf(false) }
    var backToastText by remember { mutableStateOf<String?>(null) }
    var backToastJob by remember { mutableStateOf<Job?>(null) }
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
            delay(if (sourceToastLong) TV_PLAYER_INLINE_TOAST_LONG_DURATION else TV_PLAYER_INLINE_TOAST_DURATION)
            sourceToastText = null
        }
    }
    var pendingControlFocusTarget by rememberSaveable {
        mutableStateOf<PlayerControlFocusTarget?>(null)
    }
    var showErrorBalancerPanel by rememberSaveable { mutableStateOf(false) }
    var showErrorDubbingPanel by rememberSaveable { mutableStateOf(false) }
    var showErrorQualityPanel by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { backToastJob?.cancel() }
    }

    BackHandler {
        when {
            showErrorQualityPanel -> showErrorQualityPanel = false
            showErrorBalancerPanel -> showErrorBalancerPanel = false
            showErrorDubbingPanel -> showErrorDubbingPanel = false
            backPressedOnce -> {
                exitState.request()
                onEvent(PlayerState.Event.Back)
            }
            else -> {
                backPressedOnce = true
                backToastText = pressBackAgainText
                backToastJob?.cancel()
                backToastJob = coroutineScope.launch {
                    delay(TV_PLAYER_INLINE_TOAST_DURATION)
                    backToastText = null
                }
                coroutineScope.launch {
                    delay(3.seconds)
                    backPressedOnce = false
                }
            }
        }
    }

    val openBalancerPanel = { showErrorBalancerPanel = true }.takeIf { uiState.canChangePlayer }
    val openDubbingPanel = { showErrorDubbingPanel = true }.takeIf { uiState.canChangeDubbing }
    val openQualityPanel = { showErrorQualityPanel = true }.takeIf { uiState.canChangeQuality }
    val streamUrl = state.streamUrl
    val kodikBlockedError = state.kodikBlockedError
    val playerError = state.playerError

    Box(modifier = Modifier.fillMaxSize().testTag("player_screen")) {
        when {
            kodikBlockedError != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                TvKodikBlockedOverlay(
                    message = kodikBlockedError,
                    heading = uiState.errorBalancerLabel,
                    modifier = Modifier.align(Alignment.Center),
                    onChangePlayer = openBalancerPanel,
                    onChangeDubbing = openDubbingPanel,
                )
            }

            playerError != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                TvStreamErrorOverlay(
                    message = playerError,
                    heading = uiState.errorBalancerLabel,
                    modifier = Modifier.align(Alignment.Center),
                    onRetry = { onEvent(PlayerState.Event.RetryStream) },
                    onChangePlayer = openBalancerPanel,
                    onChangeDubbing = openDubbingPanel,
                    onChangeQuality = openQualityPanel,
                )
            }

            streamUrl != null -> TvExoPlayerView(
                state = state,
                playback = uiState,
                streamUrl = streamUrl,
                restoreControlFocusTarget = pendingControlFocusTarget,
                exitState = exitState,
                tutorialBlocksPlayback = state.tvTutorialBlocksPlayback,
                nextEpisodeUnavailable = nextEpisodeUnavailable,
                onNextEpisodeUnavailableShown = { nextEpisodeUnavailable = null },
                onControlFocusRestored = { pendingControlFocusTarget = null },
                onDubbingSelected = { newIdx, currentPosMs ->
                    pendingControlFocusTarget = PlayerControlFocusTarget.Dubbing
                    onEvent(PlayerState.Event.DubbingSelected(newIdx, currentPosMs))
                },
                onBalancerSelected = { newIdx, currentPosMs ->
                    pendingControlFocusTarget = PlayerControlFocusTarget.Balancer
                    onEvent(PlayerState.Event.BalancerSelected(newIdx, currentPosMs))
                },
                onPlayerEvent = onEvent,
            )

            else -> TvStreamLoadingView(
                messageRes = state.resolveStatus.loadingTextRes(),
                resolveLog = if (state.showResolveLog) state.resolveLog else persistentListOf(),
                onChangePlayer = openBalancerPanel.takeIf { state.showChangePlayerHint },
                onChangeDubbing = openDubbingPanel.takeIf { state.showChangePlayerHint },
            )
        }

        TvPlayerErrorRecoveryPanels(
            uiState = uiState,
            showBalancerPanel = showErrorBalancerPanel,
            showQualityPanel = showErrorQualityPanel,
            showDubbingPanel = showErrorDubbingPanel,
            onDismissBalancerPanel = { showErrorBalancerPanel = false },
            onDismissQualityPanel = { showErrorQualityPanel = false },
            onDismissDubbingPanel = { showErrorDubbingPanel = false },
            onPendingControlFocusTarget = { pendingControlFocusTarget = it },
            onEvent = onEvent,
        )

        TvPlayerInlineToast(
            text = backToastText,
            icon = Icons.Filled.Home,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
        )
        TvPlayerInlineToast(
            text = sourceToastText,
            icon = Icons.Filled.Info,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp),
        )
        if (state.tvControlsTutorialReady && state.showTvControlsTutorial) {
            TvPlayerControlsTutorial(
                onDismiss = { onEvent(PlayerState.Event.TvControlsTutorialDismissed) },
            )
        }
    }
}
