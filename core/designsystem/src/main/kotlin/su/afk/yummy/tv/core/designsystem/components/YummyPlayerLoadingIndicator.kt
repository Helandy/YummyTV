package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val RotationDurationMs = 1_332
private const val SweepDurationMs = 666
private const val MinSweepAngle = 24f
private const val MaxSweepAngle = 290f
private val SweepEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
private val ShadowRingColor = Color.Black.copy(alpha = 0.5f)

/**
 * Thin indeterminate ring for use on top of video.
 *
 * A translucent dark ring is drawn under the white one (a little thicker and shifted down) so the
 * loader stays visible on bright frames. Both rings share a single transition and single draw pass
 * with state reads deferred to the draw phase.
 */
@Composable
fun YummyPlayerLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    color: Color = Color.White,
    strokeWidth: Dp = 2.dp,
) {
    val transition = rememberInfiniteTransition(label = "playerLoading")
    val rotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = RotationDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "playerLoadingRotation",
    )
    val sweep = transition.animateFloat(
        initialValue = MinSweepAngle,
        targetValue = MaxSweepAngle,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = SweepDurationMs, easing = SweepEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "playerLoadingSweep",
    )

    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val fgStrokePx = strokeWidth.toPx()
                val shadowStrokePx = (strokeWidth + 2.dp).toPx()
                val fgInset = 1.dp.toPx() + fgStrokePx / 2f
                val shadowInset = shadowStrokePx / 2f
                val shadowOffsetY = 1.dp.toPx()
                val fgStroke = Stroke(width = fgStrokePx, cap = StrokeCap.Round)
                val shadowStroke = Stroke(width = shadowStrokePx, cap = StrokeCap.Round)
                val shadowTopLeft = Offset(shadowInset, shadowInset + shadowOffsetY)
                val shadowSize = Size(
                    width = (this.size.width - shadowInset * 2f).coerceAtLeast(0f),
                    height = (this.size.height - shadowInset * 2f).coerceAtLeast(0f),
                )
                val fgTopLeft = Offset(fgInset, fgInset)
                val fgSize = Size(
                    width = (this.size.width - fgInset * 2f).coerceAtLeast(0f),
                    height = (this.size.height - fgInset * 2f).coerceAtLeast(0f),
                )
                onDrawBehind {
                    val startAngle = rotation.value - 90f
                    val sweepAngle = sweep.value
                    drawArc(
                        color = ShadowRingColor,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = shadowTopLeft,
                        size = shadowSize,
                        style = shadowStroke,
                    )
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = fgTopLeft,
                        size = fgSize,
                        style = fgStroke,
                    )
                }
            },
    )
}
