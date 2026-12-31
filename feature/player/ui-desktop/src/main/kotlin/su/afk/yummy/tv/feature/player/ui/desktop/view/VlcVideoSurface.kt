package su.afk.yummy.tv.feature.player.ui.desktop.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import su.afk.yummy.tv.feature.player.desktop.engine.VideoFrame
import kotlin.math.roundToInt

/**
 * Поверхность отрисовки кадров VLC (`BGRA` / `RV32`) напрямую в окне Compose Desktop.
 */
@Composable
internal fun VlcVideoSurface(
    frame: VideoFrame?,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val holder = remember { SkiaFrameHolder() }
    DisposableEffect(holder) {
        onDispose { holder.close() }
    }

    val imageBitmap: ImageBitmap? = remember(frame?.sequence) {
        frame?.let(holder::update)
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(onTap, onDoubleTap) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { onDoubleTap() },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bitmap = imageBitmap ?: return@Canvas
            val canvasW = size.width
            val canvasH = size.height
            val hasValidCanvas = canvasW > 0f && canvasH > 0f
            if (!hasValidCanvas || bitmap.width <= 0 || bitmap.height <= 0) return@Canvas
            val videoAspect = bitmap.width.toFloat() / bitmap.height.toFloat()
            val canvasAspect = canvasW / canvasH
            val (dstW, dstH) = if (videoAspect > canvasAspect) {
                canvasW to (canvasW / videoAspect)
            } else {
                (canvasH * videoAspect) to canvasH
            }
            val left = ((canvasW - dstW) / 2f).roundToInt()
            val top = ((canvasH - dstH) / 2f).roundToInt()
            drawImage(
                image = bitmap,
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1)),
            )
        }
    }
}

private class SkiaFrameHolder : AutoCloseable {
    private var bitmap: Bitmap? = null
    private var cachedWidth = 0
    private var cachedHeight = 0

    fun update(frame: VideoFrame): ImageBitmap? {
        if (frame.width <= 0 || frame.height <= 0) return null
        val rowBytes = frame.width * 4
        if (frame.bgra.size < rowBytes * frame.height) return null
        val target = if (bitmap != null && cachedWidth == frame.width && cachedHeight == frame.height) {
            bitmap!!
        } else {
            bitmap?.close()
            Bitmap().also {
                bitmap = it
                cachedWidth = frame.width
                cachedHeight = frame.height
            }
        }
        val info = ImageInfo(
            width = frame.width,
            height = frame.height,
            colorType = ColorType.BGRA_8888,
            alphaType = ColorAlphaType.OPAQUE,
        )
        target.installPixels(info, frame.bgra, rowBytes)
        return target.asComposeImageBitmap()
    }

    override fun close() {
        bitmap?.close()
        bitmap = null
        cachedWidth = 0
        cachedHeight = 0
    }
}
