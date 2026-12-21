package su.afk.yummy.tv.feature.details.ui.desktop.screenshots.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import su.afk.yummy.tv.core.model.anime.AnimeScreenshot
import su.afk.yummy.tv.feature.details.screenshots.utils.imageModels

/** Attempts each screenshot source in order when a preview fails to load. */
@Composable
internal fun DesktopScreenshot(
    screenshot: AnimeScreenshot,
    contentDescription: String,
    modifier: Modifier,
) {
    val models = remember(screenshot) { screenshot.imageModels().filter { it.isNotBlank() }.distinct() }
    var index by remember(models) { mutableIntStateOf(0) }
    val current = models.getOrNull(index)
    AsyncImage(
        model = current,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        onError = {
            if (current == models.getOrNull(index) && index < models.lastIndex) index++
        },
    )
}
