package su.afk.yummy.tv.feature.details.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.core.model.anime.AnimeScreenshot
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsState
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

@Composable
fun ScreenshotsDesktopScreen(state: ScreenshotsState.State, onEvent: (ScreenshotsState.Event) -> Unit) {
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = !state.isLoading && state.error == null && state.screenshots.isEmpty(),
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(ScreenshotsState.Event.RetrySelected) },
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(ScreenshotsState.Event.BackSelected) }, modifier = Modifier.testTag("screenshotsBack")) {
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(
                    text = listOf(stringResource(Res.string.details_screenshots), state.title).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(220.dp),
            modifier = Modifier.fillMaxSize().testTag("screenshotsGrid"),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(state.screenshots) { index, screenshot ->
                DesktopScreenshot(
                    screenshot = screenshot,
                    contentDescription = stringResource(Res.string.details_screenshots),
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(enabled = !screenshot.url.isNullOrBlank()) {
                            onEvent(ScreenshotsState.Event.ScreenshotSelected(index))
                        }
                        .testTag("screenshot_$index"),
                )
            }
        }
    }
}
