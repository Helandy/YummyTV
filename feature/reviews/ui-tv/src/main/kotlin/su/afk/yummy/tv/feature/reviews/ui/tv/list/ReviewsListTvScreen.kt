package su.afk.yummy.tv.feature.reviews.ui.tv.list

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.ErrorBanner
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.TvTopAnchoredFocusInset
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTopAnchoredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.paging.safeItemKey
import su.afk.yummy.tv.core.designsystem.tv.TvChip
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingFooter
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.reviews.list.ReviewsListState
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.reviews_empty
import su.afk.yummy.tv.feature.reviews.resources.reviews_error
import su.afk.yummy.tv.feature.reviews.resources.reviews_title
import su.afk.yummy.tv.feature.reviews.ui.tv.view.ReviewTvCard
import su.afk.yummy.tv.feature.reviews.utils.labelRes

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReviewsListTvScreen(
    state: ReviewsListState.State,
    effect: Flow<ReviewsListState.Effect>,
    onEvent: (ReviewsListState.Event) -> Unit,
    /** Встроен вкладкой в упрощённую ТВ-деталку: без своего «Назад», заголовка и автофокуса. */
    embedded: Boolean = false,
) {
    val context = LocalContext.current
    val reviews = state.reviews.collectAsLazyPagingItems()
    effect.collectAsEffect {
        if (it is ReviewsListState.Effect.ShowToast) {
            Toast.makeText(context, it.message.effectText(), Toast.LENGTH_SHORT).show()
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(
                horizontal = TvScreenPadding.Horizontal,
                vertical = TvScreenPadding.Vertical,
            ),
    ) {
        if (!embedded) {
            Text(
                stringResource(Res.string.reviews_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Row(
            Modifier.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
        ) {
            state.availableSorts.forEach { sort ->
                TvChip(
                    label = stringResource(sort.labelRes()),
                    selected = state.sort == sort,
                    onClick = { onEvent(ReviewsListState.Event.SortSelected(sort)) },
                )
            }
        }

        val refresh = reviews.loadState.refresh
        when {
            refresh is LoadState.Loading -> TvLoadingScreen(Modifier.weight(1f))

            refresh is LoadState.Error -> Box(
                Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                TvStateMessage(
                    title = stringResource(Res.string.reviews_error),
                    icon = Icons.Filled.Warning,
                    onRetry = reviews::retry,
                )
            }

            reviews.itemCount == 0 -> Box(
                Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                TvStateMessage(
                    title = stringResource(Res.string.reviews_empty),
                    icon = Icons.Filled.RateReview,
                )
            }

            else -> {
                val gridState = rememberLazyGridState()
                val scope = rememberCoroutineScope()
                val reviewCount = reviews.itemCount
                val focusRequesters =
                    remember(reviewCount) { List(reviewCount) { FocusRequester() } }
                val firstCardFocus = focusRequesters.first()
                LaunchedEffect(Unit) { if (!embedded) runCatching { firstCardFocus.requestFocus() } }
                CompositionLocalProvider(
                    LocalBringIntoViewSpec provides rememberTvTopAnchoredGridBringIntoViewSpec(TvCardSpacing.Vertical),
                ) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(ReviewsGridColumnCount),
                        horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
                        verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical + TvTopAnchoredFocusInset),
                        contentPadding = PaddingValues(
                            top = TvCardSpacing.Vertical,
                            bottom = TvScreenPadding.Vertical,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .tvFocusRestorer(fallback = firstCardFocus),
                    ) {
                        items(
                            reviews.itemCount,
                            key = reviews.safeItemKey("review") { it.id },
                        ) { index ->
                            reviews.getOrNull(index)?.let { review ->
                                ReviewTvCard(
                                    review = review,
                                    reactions = state.reactionOverrides[review.id]
                                        ?: review.reactions,
                                    showAnime = state.isGeneralFeed,
                                    onOpen = { onEvent(ReviewsListState.Event.ReviewSelected(review.id)) },
                                    modifier = Modifier
                                        .focusRequester(focusRequesters[index])
                                        .tvWholeItemBringIntoView()
                                        .tvLazyGridRowFocusNavigation(
                                            index = index,
                                            columnCount = ReviewsGridColumnCount,
                                            itemCount = reviewCount,
                                            gridState = gridState,
                                            scope = scope,
                                            focusRequesterAt = focusRequesters::getOrNull,
                                        ),
                                )
                            }
                        }
                        when (reviews.loadState.append) {
                            is LoadState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                                TvLoadingFooter()
                            }

                            is LoadState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                                ErrorBanner(
                                    tv = true,
                                    message = stringResource(Res.string.reviews_error),
                                    onRetry = reviews::retry,
                                )
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

private const val ReviewsGridColumnCount = 2
