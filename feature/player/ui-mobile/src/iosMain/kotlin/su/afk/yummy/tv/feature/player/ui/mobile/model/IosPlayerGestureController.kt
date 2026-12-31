package su.afk.yummy.tv.feature.player.ui.mobile.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import platform.UIKit.UIScreen
import su.afk.yummy.tv.feature.player.ui.mobile.utils.calculateMobileVideoTransform
import kotlin.math.roundToInt

/**
 * Контроллер жестов мобильного плеера на iOS:
 * - вертикальный свайп слева: яркость через `UIScreen.mainScreen.brightness` (с восстановлением при выходе);
 * - вертикальный свайп справа: громкость воспроизведения (`0f..1f`);
 * - pinch-to-zoom / pan с ограничениями в границах кадра;
 * - удержание экрана: ускорение 2x.
 */
@Stable
internal class IosPlayerGestureController(
    private val getVolume: () -> Float,
    private val onVolumeChange: (Float) -> Unit,
    private val onTransformChanged: (MobileVideoTransform) -> Unit,
    private val onSpeedBoostChanged: (Boolean) -> Unit,
) {
    var activeZone by mutableStateOf<MobileVerticalGestureZone?>(null)
        private set
    var indicatorFraction by mutableFloatStateOf(0f)
        private set
    var isSpeedBoostActive by mutableStateOf(false)
        private set
    var isZooming by mutableStateOf(false)
        private set

    private var dragStartValue: Float = 0f
    private var accumulatedDelta: Float = 0f
    private var currentTransform: MobileVideoTransform = MobileVideoTransform(scale = 1f, offset = Offset.Zero)
    private var viewportSize: IntSize = IntSize.Zero

    fun updateViewport(size: IntSize) {
        viewportSize = size
    }

    fun syncTransform(transform: MobileVideoTransform) {
        currentTransform = transform
    }

    fun onVerticalDragStart(zone: MobileVerticalGestureZone) {
        activeZone = zone
        accumulatedDelta = 0f
        dragStartValue = when (zone) {
            MobileVerticalGestureZone.Brightness -> UIScreen.mainScreen.brightness.toFloat().coerceIn(0f, 1f)
            MobileVerticalGestureZone.Volume -> getVolume().coerceIn(0f, 1f)
        }
        indicatorFraction = dragStartValue
    }

    fun onVerticalDrag(
        zone: MobileVerticalGestureZone,
        deltaFraction: Float,
    ) {
        if (activeZone != zone) onVerticalDragStart(zone)
        accumulatedDelta += deltaFraction
        val next = (dragStartValue + accumulatedDelta).coerceIn(0f, 1f)
        indicatorFraction = next
        when (zone) {
            MobileVerticalGestureZone.Brightness -> {
                UIScreen.mainScreen.brightness = next.toDouble()
            }

            MobileVerticalGestureZone.Volume -> {
                onVolumeChange(next)
            }
        }
    }

    fun onVerticalDragEnd() {
        activeZone = null
    }

    fun onTransformStart() {
        isZooming = true
    }

    fun onTransform(
        centroid: Offset,
        pan: Offset,
        zoomChange: Float,
    ) {
        val next = calculateMobileVideoTransform(
            currentScale = currentTransform.scale,
            currentOffset = currentTransform.offset,
            playerSize = viewportSize,
            centroid = centroid,
            pan = pan,
            zoomChange = zoomChange,
        )
        currentTransform = next
        onTransformChanged(next)
    }

    fun onTransformEnd() {
        isZooming = false
    }

    fun onLongPressStart() {
        isSpeedBoostActive = true
        onSpeedBoostChanged(true)
    }

    fun onLongPressEnd() {
        if (isSpeedBoostActive) {
            isSpeedBoostActive = false
            onSpeedBoostChanged(false)
        }
    }

    fun indicatorPercentText(): String = "${(indicatorFraction * 100f).roundToInt()}%"
}

@Composable
internal fun rememberIosPlayerGestureController(
    getVolume: () -> Float,
    onVolumeChange: (Float) -> Unit,
    onTransformChanged: (MobileVideoTransform) -> Unit,
    onSpeedBoostChanged: (Boolean) -> Unit,
): IosPlayerGestureController {
    DisposableEffect(Unit) {
        val savedBrightness = UIScreen.mainScreen.brightness
        onDispose {
            UIScreen.mainScreen.brightness = savedBrightness
        }
    }
    return remember {
        IosPlayerGestureController(
            getVolume = getVolume,
            onVolumeChange = onVolumeChange,
            onTransformChanged = onTransformChanged,
            onSpeedBoostChanged = onSpeedBoostChanged,
        )
    }
}
