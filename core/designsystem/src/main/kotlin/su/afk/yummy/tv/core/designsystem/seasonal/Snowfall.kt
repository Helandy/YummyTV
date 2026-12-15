package su.afk.yummy.tv.core.designsystem.seasonal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val FlakeCount = 26
private const val SEED = 20260101
private const val NanosPerSecond = 1_000_000_000.0

/** Доля снежинок, которые «тают» в полёте, не долетев до низа (в каждом новом падении выбирается заново). */
private const val DissolveChance = 0.4f
private const val DissolveFadeLength = 0.2f

private class Flake(
    val x: Float,
    val offset: Float,
    val speed: Float,
    val radiusDp: Float,
    val alpha: Float,
    val sway: Float,
    val phase: Float,
    val swayDp: Float,
)

/** Один Canvas: время читается только при отрисовке, без рекомпозиции на каждом кадре. */
@Composable
internal fun Snowfall(modifier: Modifier = Modifier) {
    val flakes = remember {
        val random = Random(SEED)
        List(FlakeCount) {
            Flake(
                x = random.nextFloat(),
                offset = random.nextFloat(),
                speed = 0.05f + random.nextFloat() * 0.07f,
                radiusDp = 3.5f + random.nextFloat() * 2.5f,
                alpha = 0.45f + random.nextFloat() * 0.45f,
                sway = 0.6f + random.nextFloat() * 0.9f,
                phase = random.nextFloat() * 6.28f,
                swayDp = 6f + random.nextFloat() * 10f,
            )
        }
    }
    val snowflake = remember { snowflakePath() }
    val stroke = remember { Stroke(width = 0.16f, cap = StrokeCap.Round) }
    val nanos = remember { mutableLongStateOf(0L) }
    // Используем время с первого кадра и Double: абсолютное время устройства в Float теряет
    // точность по мере его работы, из-за чего положение может обновляться рывками.
    LaunchedEffect(Unit) {
        var firstFrame: Long? = null
        while (true) {
            withFrameNanos { frame ->
                val start = firstFrame ?: frame.also { firstFrame = it }
                nanos.longValue = frame - start
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val t = nanos.longValue / NanosPerSecond
        flakes.forEachIndexed { index, flake ->
            val radius = flake.radiusDp.dp.toPx()
            val travelled = flake.offset + t * flake.speed
            val progress = (travelled % 1.0).toFloat()
            val y = progress * (size.height + radius * 4f) - radius * 2f
            val x = flake.x * size.width + sin(t * flake.sway + flake.phase).toFloat() * flake.swayDp.dp.toPx()
            val alpha = flake.alpha * dissolveFactor(index, travelled.toInt(), progress)
            if (alpha > 0f) {
                withTransform({
                    translate(x, y)
                    scale(radius, radius, pivot = Offset.Zero)
                }) {
                    drawPath(snowflake, Color.White, alpha = alpha, style = stroke)
                }
            }
        }
    }
}

/** Шесть лучей с ответвлениями; один нормализованный контур используется всеми снежинками. */
private fun snowflakePath(): Path = Path().apply {
    repeat(6) { arm ->
        val angle = arm * Math.PI / 3.0
        val x = cos(angle).toFloat()
        val y = sin(angle).toFloat()
        moveTo(0f, 0f)
        lineTo(x, y)
        // Пара коротких веточек направлена к центру, образуя узнаваемый силуэт.
        moveTo(x * 0.64f, y * 0.64f)
        lineTo(x * 0.39f - y * 0.22f, y * 0.39f + x * 0.22f)
        moveTo(x * 0.64f, y * 0.64f)
        lineTo(x * 0.39f + y * 0.22f, y * 0.39f - x * 0.22f)
    }
}

/**
 * Множитель прозрачности: часть снежинок в конкретном падении плавно растворяется на случайной высоте.
 * Решение детерминировано по (снежинка, номер падения), без состояния и аллокаций.
 */
private fun dissolveFactor(flakeIndex: Int, fallIndex: Int, progress: Float): Float {
    val hash = (flakeIndex * 73856093) xor (fallIndex * 19349663)
    val chance = (hash and 0xFFFF) / 65535f
    if (chance >= DissolveChance) return 1f
    val endsAt = 0.35f + ((hash ushr 16) and 0xFFFF) / 65535f * 0.5f
    val start = endsAt - DissolveFadeLength
    return (1f - (progress - start) / DissolveFadeLength).coerceIn(0f, 1f)
}
