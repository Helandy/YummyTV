package su.afk.yummy.tv.feature.player.ui.tv.view.player.exo

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerBufferingIndicator
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerDiagnosticsOverlay
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSubtitleOverlay
import su.afk.yummy.tv.feature.player.ui.tv.utils.tvPlayerContentScale
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerPointerOverlay

@OptIn(UnstableApi::class)
@Composable
internal fun BoxScope.TvExoPlayerVideoLayer(
    state: PlayerState.State,
    player: Player,
    exitRequested: Boolean,
    pointerEnabled: Boolean,
    controllerVisible: Boolean,
    bufferingVisible: Boolean,
    onHideController: () -> Unit,
    onInteraction: () -> Unit,
) {
    // При выходе убираем SurfaceView из иерархии сразу: пока экран плеера доживает переход
    // назад, его слой с последним кадром иначе висит поверх возвращаемого экрана.
    if (!exitRequested) {
        ContentFrame(
            player = player,
            surfaceType = SURFACE_TYPE_SURFACE_VIEW,
            contentScale = tvPlayerContentScale(state.resizeMode, state.zoomLevel),
            keepContentOnReset = state.isPlaybackRecovering,
            shutter = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false },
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
            fontSize = 15.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 96.dp, end = 8.dp),
        )
    }

    TvPlayerPointerOverlay(
        enabled = pointerEnabled,
        onClick = { if (controllerVisible) onHideController() else onInteraction() },
    )

    PlayerBufferingIndicator(
        visible = bufferingVisible,
        modifier = Modifier.align(Alignment.Center),
    )
}
