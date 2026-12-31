package su.afk.yummy.tv.feature.details.ui.tv.collections.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.CollectionStatBadges
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.dimensions.currentTvTitleCardDimensions
import su.afk.yummy.tv.core.designsystem.dimensions.tvPosterGridColumns
import su.afk.yummy.tv.core.designsystem.focus.TvTopAnchoredFocusInset
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyGridKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvGridStartExtent
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTopAnchoredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.tv.TvCollectionCard
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.account.model.AnimeCollectionSummary
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_collections_title
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionsGrid(
    collections: List<AnimeCollectionSummary>,
    onCollectionSelected: (Int) -> Unit,
) {
    // Плоская карточка занимает ширину двух постерных колонок.
    val cardWidth = currentTvTitleCardDimensions().width * 2
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val collectionIds = remember(collections) { collections.map { it.id } }
    val gridFocusRequester = remember { FocusRequester() }
    val focusRequesters = remember(collectionIds) { List(collections.size) { FocusRequester() } }
    val itemFocusRequesters = remember(collectionIds, focusRequesters) {
        collectionIds.zip(focusRequesters).toMap()
    }
    val focusRestoreState = rememberTvLazyFocusRestoreState<Int>()
    var gridHasFocus by remember { mutableStateOf(false) }
    var isRestoringFocus by remember { mutableStateOf(false) }
    var restoreFocusJob by remember { mutableStateOf<Job?>(null) }

    fun rememberFocusedCollection(index: Int) {
        collectionIds.getOrNull(index)?.let { key -> focusRestoreState.onItemFocused(key, index) }
    }

    fun restoreTargetIndex(): Int {
        if (collections.isEmpty()) return 0
        return focusRestoreState.targetIndex(collectionIds)?.coerceIn(0, collections.lastIndex) ?: 0
    }

    fun requestCollectionFocus(index: Int) {
        if (collections.isEmpty()) return
        val target = index.coerceIn(0, collections.lastIndex)
        rememberFocusedCollection(target)
        isRestoringFocus = true
        restoreFocusJob = launchTvLazyGridKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = collectionIds,
            gridState = gridState,
            itemFocusRequesters = itemFocusRequesters,
            fallbackFocusRequester = focusRequesters.getOrNull(target) ?: gridFocusRequester,
            fallbackIndex = target,
            lazyIndexOffset = 1,
            onRestoreFinished = { isRestoringFocus = false },
        )
    }

    DisposableEffect(Unit) {
        onDispose { restoreFocusJob?.cancel() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalSpacing = TvCardSpacing.Horizontal
        val gridColumnCount = tvPosterGridColumns(
            availableWidth = maxWidth - TvScreenPadding.Horizontal - TvScreenPadding.Horizontal,
            cardWidth = cardWidth,
            spacing = horizontalSpacing,
        )
            .coerceAtLeast(1)

        val gridStartExtent = rememberTvGridStartExtent(TvScreenPadding.Vertical, TvCardSpacing.Vertical)

        CompositionLocalProvider(
            LocalBringIntoViewSpec provides rememberTvTopAnchoredGridBringIntoViewSpec(TvCardSpacing.Vertical),
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(gridColumnCount),
                contentPadding = PaddingValues(
                    start = TvScreenPadding.Horizontal,
                    end = TvScreenPadding.Horizontal,
                    top = TvScreenPadding.Vertical,
                    bottom = TvScreenPadding.Vertical,
                ),
                verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical + TvTopAnchoredFocusInset),
                horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(gridFocusRequester)
                    .tvFocusRestorer(
                        fallback = focusRequesters.getOrNull(restoreTargetIndex())
                            ?: FocusRequester.Default,
                    )
                    .onFocusChanged { state ->
                        val hadFocus = gridHasFocus
                        gridHasFocus = state.hasFocus
                        if (!state.hasFocus) {
                            isRestoringFocus = false
                        }
                        val gainedFocus = state.isFocused && !hadFocus
                        if (gainedFocus && !isRestoringFocus && collections.isNotEmpty()) {
                            requestCollectionFocus(restoreTargetIndex())
                        }
                    },
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(Res.string.details_collections_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = gridStartExtent.measure,
                    )
                }
                itemsIndexed(
                    collections,
                    key = { index, collection -> lazyKey("collection", collection.id, index) },
                ) { index, collection ->
                    val stableOnClick = remember(collection.id, index) {
                        {
                            rememberFocusedCollection(index)
                            onCollectionSelected(collection.id)
                        }
                    }
                    val stableOnFocused =
                        remember(collection.id, index) { { rememberFocusedCollection(index) } }
                    TvCollectionCard(
                        title = collection.title,
                        posterUrls = collection.posterUrls.ifEmpty { listOfNotNull(collection.posterUrl) },
                        onClick = stableOnClick,
                        onFocused = stableOnFocused,
                        badge = {
                            CollectionStatBadges(
                                likes = collection.likes,
                                views = collection.views,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                            )
                        },
                        modifier = Modifier
                            .focusRequester(focusRequesters[index])
                            .tvWholeItemBringIntoView(gridStartExtent.takeIf { index < gridColumnCount })
                            .tvLazyGridRowFocusNavigation(
                                index = index,
                                columnCount = gridColumnCount,
                                itemCount = collections.size,
                                gridState = gridState,
                                scope = scope,
                                focusRequesterAt = focusRequesters::getOrNull,
                                // нулевой lazy-индекс занимает шапка «Коллекции»
                                lazyIndexOffset = 1,
                            ),
                    )
                }
            }
        }
    }
}
