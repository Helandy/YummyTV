package su.afk.yummy.tv.feature.account.ui.mobile.view.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.ConfigureFullscreenDarkDialogWindow
import su.afk.yummy.tv.core.designsystem.mobile.fullscreenDialogProperties
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_close
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileHeroActionButton

private const val MIN_SCALE = 1f
private const val DOUBLE_TAP_ZOOM = 2f
private const val MAX_ZOOM = 5f
private const val DOUBLE_TAP_RESET_THRESHOLD = 1.05f
private const val ZOOM_ANIMATION_DURATION_MS = 220

/** Полноэкранный просмотр аватара: щипок и двойной тап — масштаб, тап по фону — закрыть. */
@Composable
internal fun AccountMobileAvatarViewer(
    avatarUrl: String,
    onDismiss: () -> Unit,
) {
    val closeLabel = stringResource(CoreRes.string.common_close)
    var scale by remember { mutableFloatStateOf(MIN_SCALE) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var animateZoom by remember { mutableStateOf(false) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val displayScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = if (animateZoom) tween(ZOOM_ANIMATION_DURATION_MS) else snap(),
        label = "avatar_viewer_scale",
    )
    val displayOffset by animateOffsetAsState(
        targetValue = offset,
        animationSpec = if (animateZoom) tween(ZOOM_ANIMATION_DURATION_MS) else snap(),
        label = "avatar_viewer_offset",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = fullscreenDialogProperties(),
    ) {
        ConfigureFullscreenDarkDialogWindow()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .onSizeChanged { viewportSize = it }
                .testTag("mobile_avatar_viewer_backdrop")
                .semantics {
                    onClick(label = closeLabel) {
                        onDismiss()
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onDismiss() },
                        onDoubleTap = { tapOffset ->
                            animateZoom = true
                            if (scale > DOUBLE_TAP_RESET_THRESHOLD) {
                                scale = MIN_SCALE
                                offset = Offset.Zero
                            } else {
                                val nextScale = DOUBLE_TAP_ZOOM
                                val center = Offset(viewportSize.width / 2f, viewportSize.height / 2f)
                                val focalPoint = tapOffset - center
                                val appliedZoom = nextScale / scale
                                val rawOffset = (offset - focalPoint) * appliedZoom + focalPoint
                                scale = nextScale
                                offset = clampAvatarOffset(rawOffset, nextScale, viewportSize)
                            }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        animateZoom = false
                        val previousScale = scale
                        val nextScale = (previousScale * zoom).coerceIn(MIN_SCALE, MAX_ZOOM)
                        val center = Offset(viewportSize.width / 2f, viewportSize.height / 2f)
                        val focalPoint = centroid - center
                        val appliedZoom = nextScale / previousScale
                        val rawOffset = (offset - focalPoint) * appliedZoom + focalPoint + pan
                        scale = nextScale
                        offset = clampAvatarOffset(rawOffset, nextScale, viewportSize)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = displayScale
                        scaleY = displayScale
                        translationX = displayOffset.x
                        translationY = displayOffset.y
                    },
            )
            AccountMobileHeroActionButton(
                icon = Icons.Default.Close,
                contentDescription = closeLabel,
                onClick = onDismiss,
                containerColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(12.dp)
                    .testTag("mobile_avatar_viewer_close"),
            )
        }
    }
}

private fun clampAvatarOffset(
    offset: Offset,
    scale: Float,
    viewportSize: IntSize,
): Offset {
    if (scale <= MIN_SCALE) return Offset.Zero
    val maxX = (viewportSize.width * (scale - 1f)) / 2f
    val maxY = (viewportSize.height * (scale - 1f)) / 2f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
    )
}
