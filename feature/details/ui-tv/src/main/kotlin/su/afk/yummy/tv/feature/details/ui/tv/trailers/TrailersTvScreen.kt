package su.afk.yummy.tv.feature.details.ui.tv.trailers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.focus.TvTopAnchoredFocusInset
import su.afk.yummy.tv.core.designsystem.focus.rememberTvGridStartExtent
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTopAnchoredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_trailer_empty
import su.afk.yummy.tv.feature.details.resources.details_trailers
import su.afk.yummy.tv.feature.details.trailers.TrailersState
import su.afk.yummy.tv.feature.details.ui.tv.trailers.view.TrailerCard

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun TrailersTvScreenDefaultPreview() = ScreenPreviewTheme {
    TrailersTvScreen(TrailersState.State(isLoading = false), emptyFlow()) {}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrailersTvScreen(
    state: TrailersState.State,
    effect: Flow<TrailersState.Effect>,
    /** Встроен вкладкой в упрощённую деталку: без своего «Назад», фона и заголовка. */
    embedded: Boolean = false,
    onEvent: (TrailersState.Event) -> Unit,
) {
    BackHandler(enabled = !embedded) { onEvent(TrailersState.Event.BackSelected) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (embedded) Modifier else Modifier.background(MaterialTheme.colorScheme.background)),
    ) {
        when {
            state.isLoading -> TvLoadingScreen()

            state.error != null -> TvStateMessage(
                title = state.error?.asString().orEmpty(),
                icon = Icons.Filled.Warning,
                onRetry = { onEvent(TrailersState.Event.RetrySelected) },
            )

            state.trailers.isEmpty() -> TvStateMessage(
                title = stringResource(Res.string.details_trailer_empty),
                icon = Icons.Outlined.Movie,
            )

            else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val gridState = rememberLazyGridState()
                val scope = rememberCoroutineScope()
                val trailerCount = state.trailers.size
                val focusRequesters =
                    remember(trailerCount) { List(trailerCount) { FocusRequester() } }
                val horizontalSpacing = TvCardSpacing.Horizontal
                val gridColumnCount =
                    (
                        (
                            (maxWidth - TvScreenPadding.Horizontal - TvScreenPadding.Horizontal).value +
                                horizontalSpacing.value
                            ) /
                            (TrailerCardMinWidth.value + horizontalSpacing.value)
                        ).toInt()
                        .coerceAtLeast(1)
                val gridStartExtent =
                    rememberTvGridStartExtent(TvScreenPadding.Vertical, TvCardSpacing.Vertical)

                CompositionLocalProvider(
                    LocalBringIntoViewSpec provides rememberTvTopAnchoredGridBringIntoViewSpec(TvCardSpacing.Vertical),
                ) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = TrailerCardMinWidth),
                        contentPadding = PaddingValues(
                            start = TvScreenPadding.Horizontal,
                            top = TvScreenPadding.Vertical,
                            end = TvScreenPadding.Horizontal,
                            bottom = TvScreenPadding.Vertical,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                        verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical + TvTopAnchoredFocusInset),
                        modifier = Modifier
                            .fillMaxSize()
                            .tvFocusRestorer(),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }, contentType = { "header" }) {
                            if (embedded) {
                                Spacer(modifier = gridStartExtent.measure)
                            } else {
                                Text(
                                    text = stringResource(Res.string.details_trailers),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = gridStartExtent.measure.padding(bottom = 2.dp),
                                )
                            }
                        }
                        itemsIndexed(
                            items = state.trailers,
                            key = { _, trailer -> trailer.iframeUrl },
                            contentType = { _, _ -> "trailer" },
                        ) { index, trailer ->
                            TrailerCard(
                                number = index + 1,
                                thumbnailUrl = trailer.youtubeThumbnailUrl,
                                onClick = { onEvent(TrailersState.Event.TrailerSelected(trailer)) },
                                modifier = Modifier
                                    .focusRequester(focusRequesters[index])
                                    .tvWholeItemBringIntoView(gridStartExtent.takeIf { index < gridColumnCount })
                                    .tvLazyGridRowFocusNavigation(
                                        index = index,
                                        columnCount = gridColumnCount,
                                        itemCount = trailerCount,
                                        gridState = gridState,
                                        scope = scope,
                                        focusRequesterAt = focusRequesters::getOrNull,
                                        // нулевой lazy-индекс занимает заголовок
                                        lazyIndexOffset = 1,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val TrailerCardMinWidth = 220.dp
