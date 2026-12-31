package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_save_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_saved
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_title
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.main.ui.desktop.image.DesktopImageSaver
import su.afk.yummy.tv.feature.main.ui.desktop.view.image.ImageViewerDesktopCanvas
import su.afk.yummy.tv.feature.main.ui.desktop.view.image.ImageViewerDesktopToolbar
import su.afk.yummy.tv.feature.main.ui.desktop.view.image.ImageViewerThumbnailsRow
import java.nio.file.Path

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
        (listOf(images[index]) + destination.fallbackUrls.getOrNull(index).orEmpty())
            .filter { it.isNotBlank() }
            .distinct()
    }
    var sourceIndex by remember(index, destination) { mutableStateOf(0) }
    val currentUrl = candidates.getOrNull(sourceIndex)
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var saving by remember(destination) { mutableStateOf(false) }
    var savedPath by remember(destination) { mutableStateOf<Path?>(null) }
    var saveFailed by remember(destination) { mutableStateOf(false) }

    fun resetZoom() {
        zoom = 1f
        offsetX = 0f
        offsetY = 0f
    }

    DialogWindow(
        onCloseRequest = onClose,
        state = rememberDialogState(width = 1000.dp, height = 760.dp),
        title = destination.postTitle?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.desktop_image_title),
    ) {
        LaunchedEffect(focus) { focus.requestFocus() }
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.Escape -> {
                                onClose()
                                true
                            }

                            Key.DirectionLeft -> {
                                index = (index - 1).coerceAtLeast(0)
                                true
                            }

                            Key.DirectionRight -> {
                                index = (index + 1).coerceAtMost(images.lastIndex)
                                true
                            }

                            else -> false
                        }
                    }
                    .focusRequester(focus)
                    .focusable(),
            ) {
                ImageViewerDesktopToolbar(
                    index = index,
                    totalCount = images.size,
                    zoom = zoom,
                    saving = saving,
                    saveEnabled = !saving && !failed && currentUrl != null,
                    onClose = onClose,
                    onPrevious = { index = (index - 1).coerceAtLeast(0) },
                    onNext = { index = (index + 1).coerceAtMost(images.lastIndex) },
                    onZoomOut = {
                        zoom = (zoom / 1.25f).coerceAtLeast(1f)
                        if (zoom == 1f) resetZoom()
                    },
                    onZoomIn = { zoom = (zoom * 1.25f).coerceAtMost(5f) },
                    onResetZoom = ::resetZoom,
                    onSave = {
                        val directory = DesktopFileDialog.pickDirectory(
                            System.getProperty("user.home", "."),
                            parent = window,
                        )
                        val image = currentUrl
                        if (directory != null && image != null) {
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
                    },
                )
                savedPath?.let {
                    Text(
                        stringResource(Res.string.desktop_image_saved, it.toString()),
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                if (saveFailed) {
                    Text(
                        stringResource(Res.string.desktop_image_save_error),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                ImageViewerDesktopCanvas(
                    currentUrl = currentUrl,
                    postTitle = destination.postTitle,
                    index = index,
                    zoom = zoom,
                    offsetX = offsetX,
                    offsetY = offsetY,
                    failed = failed,
                    onDrag = { dx, dy ->
                        offsetX += dx
                        offsetY += dy
                    },
                    onImageLoading = { if (currentUrl == candidates.getOrNull(sourceIndex)) failed = false },
                    onImageSuccess = { if (currentUrl == candidates.getOrNull(sourceIndex)) failed = false },
                    onImageError = {
                        if (currentUrl == candidates.getOrNull(sourceIndex)) {
                            if (sourceIndex < candidates.lastIndex) sourceIndex++ else failed = true
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                if (images.size > 1) {
                    ImageViewerThumbnailsRow(destination = destination, onSelect = { index = it })
                }
            }
        }
    }
}
