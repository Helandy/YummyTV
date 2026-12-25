package su.afk.yummy.tv.feature.player.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import su.afk.yummy.tv.core.designsystem.components.YummyPlayerLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.mapper.loadingTextRes
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeUnavailable
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_balancer_error_title
import su.afk.yummy.tv.feature.player.resources.player_change_dubbing
import su.afk.yummy.tv.feature.player.resources.player_change_player
import su.afk.yummy.tv.feature.player.resources.player_change_quality
import su.afk.yummy.tv.feature.player.resources.player_name_prefix
import su.afk.yummy.tv.feature.player.resources.player_quoted_message
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerResolveLogView
import su.afk.yummy.tv.feature.player.ui.common.android.rememberPlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVideoTransform
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerBalancerSheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerDubbingSheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerMessage
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerQualitySheet
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSkipToast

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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("player_screen"),
    ) {
        when {
            kodikBlockedError != null -> MobilePlayerMessage(
                heading = uiState.errorBalancerLabel?.let { stringResource(Res.string.player_balancer_error_title, it) },
                title = stringResource(Res.string.player_quoted_message, kodikBlockedError),
                secondaryActionLabel = if (uiState.canChangePlayer) {
                    stringResource(Res.string.player_change_player)
                } else {
                    null
                },
                onSecondaryAction = if (uiState.canChangePlayer) {
                    { showErrorBalancerSheet = true }
                } else {
                    null
                },
                tertiaryActionLabel = if (uiState.canChangeDubbing) {
                    stringResource(Res.string.player_change_dubbing)
                } else {
                    null
                },
                onTertiaryAction = if (uiState.canChangeDubbing) {
                    { showErrorDubbingSheet = true }
                } else {
                    null
                },
                onBack = { onEvent(PlayerState.Event.Back) },
            )

            state.playerError != null -> MobilePlayerMessage(
                heading = uiState.errorBalancerLabel?.let { stringResource(Res.string.player_balancer_error_title, it) },
                title = state.playerError,
                actionLabel = if (uiState.canChangeQuality) {
                    stringResource(Res.string.player_change_quality)
                } else {
                    stringResource(CoreRes.string.common_retry)
                },
                onAction = if (uiState.canChangeQuality) {
                    { showErrorQualitySheet = true }
                } else {
                    { onEvent(PlayerState.Event.RetryStream) }
                },
                secondaryActionLabel = if (uiState.canChangePlayer) {
                    stringResource(Res.string.player_change_player)
                } else {
                    null
                },
                onSecondaryAction = if (uiState.canChangePlayer) {
                    { showErrorBalancerSheet = true }
                } else {
                    null
                },
                tertiaryActionLabel = if (uiState.canChangeDubbing) {
                    stringResource(Res.string.player_change_dubbing)
                } else {
                    null
                },
                onTertiaryAction = if (uiState.canChangeDubbing) {
                    { showErrorDubbingSheet = true }
                } else {
                    null
                },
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

            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        YummyPlayerLoadingIndicator(size = 32.dp)
                        Text(stringResource(state.resolveStatus.loadingTextRes()), color = Color.White)
                    }
                    if (state.showResolveLog) {
                        PlayerResolveLogView(state.resolveLog, modifier = Modifier.padding(horizontal = 24.dp))
                    }
                    if (state.showChangePlayerHint && (uiState.canChangePlayer || uiState.canChangeDubbing)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (uiState.canChangePlayer) {
                                OutlinedButton(onClick = { showErrorBalancerSheet = true }) {
                                    Text(stringResource(Res.string.player_change_player))
                                }
                            }
                            if (uiState.canChangeDubbing) {
                                OutlinedButton(onClick = { showErrorDubbingSheet = true }) {
                                    Text(stringResource(Res.string.player_change_dubbing))
                                }
                            }
                        }
                    }
                }
            }
        }
        MobilePlayerSkipToast(
            text = sourceToastText,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
        )
        if (showErrorBalancerSheet && uiState.canChangePlayer) {
            MobilePlayerBalancerSheet(
                balancerNames = uiState.balancerNames,
                balancerAvailability = uiState.balancerAvailability,
                selectedIndex = uiState.currentBalancerIndex,
                balancerExternal = uiState.balancerExternal,
                onBalancerSelected = { index ->
                    showErrorBalancerSheet = false
                    onEvent(PlayerState.Event.BalancerSelected(index, uiState.errorResumePositionMs))
                },
                onDismiss = { showErrorBalancerSheet = false },
            )
        }
        if (showErrorQualitySheet && uiState.canChangeQuality) {
            MobilePlayerQualitySheet(
                qualities = uiState.qualityLabels,
                activeQuality = uiState.activeQuality,
                onQualitySelected = { quality ->
                    showErrorQualitySheet = false
                    onEvent(PlayerState.Event.ChangeQualityAfterError(quality, uiState.errorResumePositionMs))
                },
                onDismiss = { showErrorQualitySheet = false },
            )
        }
        if (showErrorDubbingSheet && uiState.canChangeDubbing) {
            MobilePlayerDubbingSheet(
                playback = uiState,
                onDubbingSelected = { index ->
                    showErrorDubbingSheet = false
                    onEvent(PlayerState.Event.DubbingSelected(index, uiState.errorResumePositionMs))
                },
                onDismiss = { showErrorDubbingSheet = false },
            )
        }
    }
}

private const val SOURCE_TOAST_DURATION_MS = 2_000L
private const val SOURCE_TOAST_LONG_DURATION_MS = 7_000L
