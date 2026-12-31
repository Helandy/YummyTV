package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSegmentSkipper
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSkipUiState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerStepSeekToastState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerActiveSkip
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobileVerticalGestureZone
import su.afk.yummy.tv.feature.player.ui.mobile.utils.gestureIcon
import su.afk.yummy.tv.feature.player.ui.mobile.utils.toGesturePercentText
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerGestureIndicator
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerRecoveryHint
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSeekRipple
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSkipButton
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSkipToast
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerSpeedBoostIndicator
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerZoomIndicator

@Composable
internal fun BoxScope.MobilePlayerFeedbackOverlays(
    ui: PlayerPlaybackUiState,
    overlay: MobilePlayerOverlayController,
    gestures: MobilePlayerGestureController,
    skipUi: PlayerSkipUiState,
    skipper: PlayerSegmentSkipper,
    activeSkip: PlayerActiveSkip?,
    stepSeekToast: PlayerStepSeekToastState,
    episodesStripVisible: Boolean,
    episodesStripHeight: Dp,
    overlayExtraBottom: Dp,
    isInPictureInPictureMode: Boolean,
    tutorialBlocksPlayback: Boolean,
    locked: Boolean,
    recoveryHintVisible: Boolean,
    onOpenTrackSheet: (MobilePlayerTrackSettingsTab) -> Unit,
) {
    // State без делегата: значение читается только в offset {} (фаза раскладки). Чтение через `by`
    // в композиции перекомпоновывало бы весь MobileNativePlayer на каждом кадре 220-мс анимации,
    // что давало микро-лаг при открытии/закрытии ленты серий.
    val skipButtonBottomPadding = animateDpAsState(
        targetValue = if (overlay.visible && !isInPictureInPictureMode) {
            132.dp + (if (episodesStripVisible) episodesStripHeight else 0.dp)
        } else {
            36.dp
        },
        animationSpec = tween(durationMillis = 220),
        label = "skipButtonBottomPadding",
    )

    MobilePlayerSkipButton(
        skip = activeSkip.takeUnless {
            isInPictureInPictureMode || tutorialBlocksPlayback || !overlay.visible || locked
        },
        countdownSeconds = skipUi.autoSkipRemainingSeconds(activeSkip?.key),
        countdownProgress = skipUi.autoSkipProgress(activeSkip?.key),
        onStay = {
            activeSkip?.let { skipUi.cancelAutoSkip(it.key) }
            if (overlay.visible) overlay.show()
        },
        onClick = {
            skipper.skip(reportSelection = true)
            // Панель не открываем принудительно, но не даём ей скрыться по таймеру.
            if (overlay.visible) overlay.show()
        },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(end = 18.dp)
            .offset { IntOffset(0, -skipButtonBottomPadding.value.roundToPx()) },
    )

    MobilePlayerSeekRipple(
        text = stepSeekToast.text.takeUnless {
            isInPictureInPictureMode || tutorialBlocksPlayback
        },
        direction = stepSeekToast.direction,
    )

    MobilePlayerSkipToast(
        // Тосты делят одну позицию, поэтому перемотка имеет приоритет.
        text = skipUi.snackbarText?.takeIf {
            stepSeekToast.text == null &&
                !isInPictureInPictureMode &&
                !tutorialBlocksPlayback
        },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(
                bottom = if (overlay.visible && !isInPictureInPictureMode) {
                    128.dp + overlayExtraBottom
                } else {
                    36.dp
                },
            ),
    )

    val gestureIndicatorsAllowed = !isInPictureInPictureMode && !tutorialBlocksPlayback
    MobilePlayerZoomIndicator(
        visible = gestures.transformGestureActive && gestureIndicatorsAllowed,
        scale = gestures.liveVideoTransform.scale,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 28.dp),
    )

    MobilePlayerGestureIndicator(
        visible = gestures.brightnessGestureActive && gestureIndicatorsAllowed,
        icon = MobileVerticalGestureZone.Brightness.gestureIcon,
        percentText = gestures.brightnessLevel.toGesturePercentText(),
        modifier = Modifier.align(Alignment.Center),
    )

    MobilePlayerGestureIndicator(
        visible = gestures.volumeGestureActive && gestureIndicatorsAllowed,
        icon = MobileVerticalGestureZone.Volume.gestureIcon,
        percentText = gestures.volumeLevel.toGesturePercentText(),
        modifier = Modifier.align(Alignment.Center),
    )

    MobilePlayerSpeedBoostIndicator(
        visible = gestures.isSpeedBoosted && gestureIndicatorsAllowed,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 28.dp),
    )

    if (recoveryHintVisible && !tutorialBlocksPlayback) {
        MobilePlayerRecoveryHint(
            onChangePlayer = if (ui.canChangePlayer) {
                { onOpenTrackSheet(MobilePlayerTrackSettingsTab.Player) }
            } else {
                null
            },
            onChangeDubbing = if (ui.canChangeDubbing) {
                { onOpenTrackSheet(MobilePlayerTrackSettingsTab.Dubbing) }
            } else {
                null
            },
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 80.dp),
        )
    }
}
