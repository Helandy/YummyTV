package su.afk.yummy.tv.feature.main.ui.desktop.view.image

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_title

@Composable
internal fun ImageViewerDesktopCanvas(
    currentUrl: String?,
    postTitle: String?,
    index: Int,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    failed: Boolean,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onImageLoading: () -> Unit,
    onImageSuccess: () -> Unit,
    onImageError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(Color.Black).clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = currentUrl,
            contentDescription = postTitle ?: stringResource(Res.string.desktop_image_title),
            contentScale = ContentScale.Fit,
            onLoading = { onImageLoading() },
            onSuccess = { onImageSuccess() },
            onError = { onImageError() },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = offsetX
                    translationY = offsetY
                }
                .pointerInput(index, zoom) {
                    detectDragGestures { change, drag ->
                        if (zoom > 1f) {
                            change.consume()
                            onDrag(drag.x, drag.y)
                        }
                    }
                },
        )
        if (failed) Text(stringResource(Res.string.desktop_image_error), color = Color.White)
    }
}
