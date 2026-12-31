package su.afk.yummy.tv.feature.details.ui.desktop.screenshots

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.details_screenshots
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsState
import su.afk.yummy.tv.feature.details.ui.desktop.screenshots.view.DesktopScreenshot

@Composable
fun ScreenshotsDesktopScreen(
    state: ScreenshotsState.State,
    effect: Flow<ScreenshotsState.Effect>,
    onEvent: (ScreenshotsState.Event) -> Unit,
) {
    val gridState = rememberLazyGridState()
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = !state.isLoading && state.error == null && state.screenshots.isEmpty(),
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(ScreenshotsState.Event.RetrySelected) },
        topBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    onClick = { onEvent(ScreenshotsState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("screenshotsBack"),
                )
                Text(
                    text = listOf(stringResource(Res.string.details_screenshots), state.title).filter {
                        it.isNotBlank()
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(280.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("screenshotsGrid"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(state.screenshots) { index, screenshot ->
                    DesktopScreenshot(
                        screenshot = screenshot,
                        contentDescription = stringResource(Res.string.details_screenshots),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable(enabled = !screenshot.url.isNullOrBlank()) {
                                onEvent(ScreenshotsState.Event.ScreenshotSelected(index))
                            }
                            .testTag("screenshot_$index"),
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(gridState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
