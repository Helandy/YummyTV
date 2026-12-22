package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.nio.file.Path
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.feature.main.ui.desktop.image.DesktopImageSaver
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_save
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_saving
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_saved
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_save_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_next
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_previous
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_reset_zoom
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_zoom_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_zoom_out
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination

@Composable
internal fun ImageViewerDesktop(
    destination: CommonScreenDestination.ImageViewDest,
    saver: DesktopImageSaver,
    onClose: () -> Unit,
) {
    val images = destination.imageUrls
    if (images.isEmpty()) return
    var index by remember(destination) { mutableStateOf(destination.selectedIndex.coerceIn(images.indices)) }
    var zoom by remember(index, destination) { mutableStateOf(1f) }
    var offsetX by remember(index, destination) { mutableStateOf(0f) }
    var offsetY by remember(index, destination) { mutableStateOf(0f) }
    var failed by remember(index, destination) { mutableStateOf(false) }
    val candidates = remember(index, destination) {
        (listOf(images[index]) + destination.fallbackUrls.getOrNull(index).orEmpty()).filter { it.isNotBlank() }.distinct()
    }
    var sourceIndex by remember(index, destination) { mutableStateOf(0) }
    val currentUrl = candidates.getOrNull(sourceIndex)
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var saving by remember(destination) { mutableStateOf(false) }
    var savedPath by remember(destination) { mutableStateOf<Path?>(null) }
    var saveFailed by remember(destination) { mutableStateOf(false) }
    fun resetZoom() { zoom = 1f; offsetX = 0f; offsetY = 0f }
    fun previous() { index = (index - 1).coerceAtLeast(0) }
    fun next() { index = (index + 1).coerceAtMost(images.lastIndex) }
    DialogWindow(
        onCloseRequest = onClose,
        state = rememberDialogState(width = 1000.dp, height = 760.dp),
        title = destination.postTitle?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.desktop_image_title),
    ) {
        LaunchedEffect(focus) { focus.requestFocus() }
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Escape -> { onClose(); true }
                        Key.DirectionLeft -> { previous(); true }
                        Key.DirectionRight -> { next(); true }
                        else -> false
                    }
                }.focusRequester(focus).focusable(),
            ) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text(stringResource(Res.string.desktop_back)) }
                    Button(onClick = ::previous, enabled = index > 0) { Text(stringResource(Res.string.desktop_image_previous)) }
                    Text("${index + 1} / ${images.size}")
                    Button(onClick = ::next, enabled = index < images.lastIndex) { Text(stringResource(Res.string.desktop_image_next)) }
                    TextButton(onClick = { zoom = (zoom / 1.25f).coerceAtLeast(1f); if (zoom == 1f) resetZoom() }, enabled = zoom > 1f) { Text(stringResource(Res.string.desktop_image_zoom_out)) }
                    TextButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(5f) }, enabled = zoom < 5f) { Text(stringResource(Res.string.desktop_image_zoom_in)) }
                    TextButton(onClick = ::resetZoom, enabled = zoom > 1f) { Text(stringResource(Res.string.desktop_image_reset_zoom)) }
                    TextButton(onClick = {
                        val directory = DesktopFileDialog.pickDirectory(System.getProperty("user.home", "."), parent = window)
                        if (directory != null) {
                            val image = currentUrl ?: return@TextButton
                            saving = true
                            savedPath = null
                            saveFailed = false
                            scope.launch {
                                try {
                                    savedPath = saver.save(image, Path.of(directory))
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    saveFailed = true
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    }, enabled = !saving && !failed && currentUrl != null) {
                        Text(stringResource(if (saving) Res.string.desktop_image_saving else Res.string.desktop_image_save))
                    }
                }
                savedPath?.let { Text(stringResource(Res.string.desktop_image_saved, it.toString()), modifier = Modifier.padding(horizontal = 8.dp)) }
                if (saveFailed) Text(stringResource(Res.string.desktop_image_save_error), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 8.dp))
                Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black).clipToBounds(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = currentUrl,
                        contentDescription = destination.postTitle ?: stringResource(Res.string.desktop_image_title),
                        contentScale = ContentScale.Fit,
                        onLoading = { if (currentUrl == candidates.getOrNull(sourceIndex)) failed = false },
                        onSuccess = { if (currentUrl == candidates.getOrNull(sourceIndex)) failed = false },
                        onError = {
                            if (currentUrl == candidates.getOrNull(sourceIndex)) {
                                if (sourceIndex < candidates.lastIndex) sourceIndex++ else failed = true
                            }
                        },
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = zoom; scaleY = zoom; translationX = offsetX; translationY = offsetY
                        }.pointerInput(index, zoom) {
                            detectDragGestures { change, drag ->
                                if (zoom > 1f) {
                                    change.consume()
                                    offsetX += drag.x
                                    offsetY += drag.y
                                }
                            }
                        },
                    )
                    if (failed) Text(stringResource(Res.string.desktop_image_error), color = Color.White)
                }
                if (images.size > 1) {
                    LazyRow(Modifier.fillMaxWidth().height(88.dp).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(images) { imageIndex, url ->
                            val models = remember(destination, imageIndex) {
                                (listOfNotNull(destination.thumbnailUrls[url], url) +
                                    destination.fallbackUrls.getOrNull(imageIndex).orEmpty())
                                    .filter { it.isNotBlank() }.distinct()
                            }
                            var thumbnailSource by remember(destination, imageIndex) { mutableStateOf(0) }
                            val thumbnailUrl = models.getOrNull(thumbnailSource)
                            AsyncImage(
                                model = thumbnailUrl,
                                contentDescription = "${imageIndex + 1} / ${images.size}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(76.dp).clickable { index = imageIndex },
                                onError = {
                                    if (thumbnailUrl == models.getOrNull(thumbnailSource) && thumbnailSource < models.lastIndex) thumbnailSource++
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
