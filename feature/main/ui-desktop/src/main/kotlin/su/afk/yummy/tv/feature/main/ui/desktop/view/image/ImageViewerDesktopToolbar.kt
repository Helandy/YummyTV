package su.afk.yummy.tv.feature.main.ui.desktop.view.image

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_next
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_previous
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_reset_zoom
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_save
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_saving
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_zoom_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_image_zoom_out
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination

@Composable
internal fun ImageViewerDesktopToolbar(
    index: Int,
    totalCount: Int,
    zoom: Float,
    saving: Boolean,
    saveEnabled: Boolean,
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onResetZoom: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onClose) { Text(stringResource(Res.string.desktop_back)) }
        Button(onClick = onPrevious, enabled = index > 0) {
            Text(stringResource(Res.string.desktop_image_previous))
        }
        Text("${index + 1} / $totalCount")
        Button(onClick = onNext, enabled = index < totalCount - 1) {
            Text(stringResource(Res.string.desktop_image_next))
        }
        TextButton(onClick = onZoomOut, enabled = zoom > 1f) {
            Text(stringResource(Res.string.desktop_image_zoom_out))
        }
        TextButton(onClick = onZoomIn, enabled = zoom < 5f) {
            Text(stringResource(Res.string.desktop_image_zoom_in))
        }
        TextButton(onClick = onResetZoom, enabled = zoom > 1f) {
            Text(stringResource(Res.string.desktop_image_reset_zoom))
        }
        TextButton(onClick = onSave, enabled = saveEnabled) {
            Text(stringResource(if (saving) Res.string.desktop_image_saving else Res.string.desktop_image_save))
        }
    }
}

@Composable
internal fun ImageViewerThumbnailsRow(
    destination: CommonScreenDestination.ImageViewDest,
    onSelect: (Int) -> Unit,
) {
    val images = destination.imageUrls
    LazyRow(
        Modifier.fillMaxWidth().height(88.dp).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(images) { imageIndex, url ->
            val models = remember(destination, imageIndex) {
                val primary = listOfNotNull(destination.thumbnailUrls[url], url)
                val fallbacks = destination.fallbackUrls.getOrNull(imageIndex).orEmpty()
                (primary + fallbacks)
                    .filter { it.isNotBlank() }
                    .distinct()
            }
            var thumbnailSource by remember(destination, imageIndex) { mutableStateOf(0) }
            val thumbnailUrl = models.getOrNull(thumbnailSource)
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = "${imageIndex + 1} / ${images.size}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(76.dp).clickable { onSelect(imageIndex) },
                onError = {
                    if (thumbnailUrl == models.getOrNull(thumbnailSource) && thumbnailSource < models.lastIndex) {
                        thumbnailSource++
                    }
                },
            )
        }
    }
}
