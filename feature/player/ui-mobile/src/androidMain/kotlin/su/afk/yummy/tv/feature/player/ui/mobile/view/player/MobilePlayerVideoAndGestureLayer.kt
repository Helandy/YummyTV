package su.afk.yummy.tv.feature.player.ui.mobile.view.player

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerDiagnosticsOverlay
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSeekController
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSubtitleOverlay
import su.afk.yummy.tv.feature.player.ui.common.android.utils.playerContentScale
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerGestureController
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerOverlayController
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerGestureLayer

@OptIn(UnstableApi::class)
@Composable
internal fun BoxScope.MobilePlayerVideoAndGestureLayer(
    state: PlayerState.State,
    player: Player,
    gestures: MobilePlayerGestureController,
    seekController: PlayerSeekController,
    overlay: MobilePlayerOverlayController,
    isInPictureInPictureMode: Boolean,
    tutorialBlocksPlayback: Boolean,
    locked: Boolean,
    isCasting: Boolean,
    onTapWhenLocked: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        ContentFrame(
            player = player,
            surfaceType = SURFACE_TYPE_SURFACE_VIEW,
            contentScale = playerContentScale(state.resizeMode, state.zoomLevel),
            keepContentOnReset = state.isPlaybackRecovering,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // В PiP кадр целиком: сдвиг зума посчитан в пикселях полноэкранного плеера
                    // и в маленьком окне увёл бы картинку за край.
                    if (isInPictureInPictureMode) return@graphicsLayer
                    scaleX = gestures.liveVideoTransform.scale
                    scaleY = gestures.liveVideoTransform.scale
                    translationX = gestures.liveVideoTransform.offset.x
                    translationY = gestures.liveVideoTransform.offset.y
                },
            shutter = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                )
            },
        )
    }

    PlayerSubtitleOverlay(
        player = player,
        style = state.subtitleStyle,
        modifier = Modifier.fillMaxSize(),
    )

    if (state.showVideoDiagnostics) {
        PlayerDiagnosticsOverlay(
            player = player,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 96.dp, end = 8.dp),
        )
    }

    MobilePlayerGestureLayer(
        enabled = !isInPictureInPictureMode && !tutorialBlocksPlayback,
        locked = locked,
        onTap = {
            if (locked) {
                onTapWhenLocked()
            } else if (!isCasting) {
                overlay.toggle()
            }
        },
        onDoubleTap = seekController::stepSeek,
        onTransformStart = gestures::startTransformGesture,
        onTransform = gestures::applyVideoTransform,
        onTransformEnd = gestures::finishTransformGesture,
        onVerticalDragStart = gestures::startVerticalGesture,
        onVerticalDrag = gestures::applyVerticalGesture,
        onVerticalDragEnd = gestures::endVerticalGesture,
        onLongPressStart = gestures::startSpeedBoost,
        onLongPressEnd = gestures::endSpeedBoost,
    )
}
