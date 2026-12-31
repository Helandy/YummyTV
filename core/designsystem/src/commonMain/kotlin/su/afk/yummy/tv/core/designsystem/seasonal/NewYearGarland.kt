package su.afk.yummy.tv.core.designsystem.seasonal

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private val GarlandHeight = 16.dp
private val SegmentWidth = 84.dp
internal val WireColor = Color(0xFF3B3B3B)
internal val BulbColors = listOf(
    Color(0xFFFF4D4D),
    Color(0xFFFFC83D),
    Color(0xFF4DD66B),
    Color(0xFF4DA6FF),
)
internal const val TwinkleMillis = 2400
private const val TwinklePeriodNanos = TwinkleMillis * 1_000_000L

/** Пауза между кадрами гирлянды (~25–30 fps): мерцание плавное, но не гонит RenderThread на 60/120 Гц. */
private const val GarlandFramePauseMillis = 33L
private const val BulbsPerSegment = 3

/** Фаза мерцания гирлянды 0..1 с ограничением частоты кадров; читается только в draw. */
@Composable
internal fun rememberGarlandPhase(animated: Boolean): State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated) {
        if (!animated) {
            phase.floatValue = 0f
            return@LaunchedEffect
        }
        val startNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            phase.floatValue = ((now - startNanos) % TwinklePeriodNanos).toFloat() / TwinklePeriodNanos
            delay(GarlandFramePauseMillis)
        }
    }
    return phase
}

/** Новогодняя гирлянда: провисающий провод с мерцающими лампочками. Касания не перехватывает. */
@Composable
fun NewYearGarland(
    modifier: Modifier = Modifier,
    height: Dp = GarlandHeight,
) {
    // Без анимаций (системный флаг или слабое устройство) гирлянда статична: цикл не запускаем.
    // Фаза читается только в draw: мерцание перерисовывает слой, а не перекомпоновывает бар.
    val phase = rememberGarlandPhase(animated = rememberSeasonalOverlayEnabled())
    Spacer(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val segmentWidth = SegmentWidth.toPx()
                val sag = size.height * 0.45f
                val bulbRadius = 2.6.dp.toPx()
                val glowRadius = bulbRadius * 2.1f
                val socketSize = Size(bulbRadius, bulbRadius * 0.9f)
                val wireStroke = Stroke(width = 1.dp.toPx())
                val segments = (size.width / segmentWidth).toInt().coerceAtLeast(1)
                val step = size.width / segments
                val wirePath = Path()
                val anchors = ArrayList<Offset>(segments * BulbsPerSegment)
                for (segment in 0 until segments) {
                    val x0 = segment * step
                    val x1 = x0 + step
                    val control = Offset((x0 + x1) / 2f, sag * 2f)
                    wirePath.moveTo(x0, 0f)
                    wirePath.quadraticTo(control.x, control.y, x1, 0f)
                    for (i in 1..BulbsPerSegment) {
                        val t = i / (BulbsPerSegment + 1f)
                        anchors.add(quadraticPoint(Offset(x0, 0f), control, Offset(x1, 0f), t))
                    }
                }
                onDrawBehind {
                    drawPath(wirePath, WireColor, style = wireStroke)
                    val currentPhase = phase.value
                    for (bulbIndex in anchors.indices) {
                        val anchor = anchors[bulbIndex]
                        val color = BulbColors[bulbIndex % BulbColors.size]
                        val twinkle = 0.55f + 0.45f * sin(2.0 * PI * (currentPhase + bulbIndex * 0.25f)).toFloat()
                        drawBulb(anchor, bulbRadius, glowRadius, socketSize, color, twinkle)
                    }
                }
            },
    )
}

private fun DrawScope.drawBulb(
    anchor: Offset,
    radius: Float,
    glowRadius: Float,
    socketSize: Size,
    color: Color,
    alpha: Float,
) {
    val center = Offset(anchor.x, anchor.y + radius * 1.8f)
    drawRect(WireColor, topLeft = Offset(anchor.x - radius * 0.5f, anchor.y), size = socketSize)
    drawCircle(color.copy(alpha = alpha * 0.25f), glowRadius, center)
    drawCircle(color.copy(alpha = alpha), radius, center)
}

internal fun quadraticPoint(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    t: Float,
): Offset {
    val u = 1f - t
    return Offset(
        u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y,
    )
}
