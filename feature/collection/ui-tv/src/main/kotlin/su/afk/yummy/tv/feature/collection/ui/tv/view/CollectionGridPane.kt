package su.afk.yummy.tv.feature.collection.ui.tv.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.dimensions.currentTvTitleCardDimensions
import su.afk.yummy.tv.core.designsystem.dimensions.tvPosterGridColumns
import su.afk.yummy.tv.core.designsystem.focus.TvTopAnchoredExtraRowGap
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyGridKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvGridStartExtent
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTopAnchoredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.collection.model.CollectionDetail
import su.afk.yummy.tv.domain.collection.model.CollectionVote
import su.afk.yummy.tv.feature.collection.presentation.R
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Composable
internal fun CollectionGridPane(
    collection: CollectionDetail?,
    isLoading: Boolean,
    isVoteLoading: Boolean,
    isOwner: Boolean,
    isMutationLoading: Boolean,
    error: String?,
    firstVisibleItemIndex: Int,
    isRowLayout: Boolean,
    firstVisibleItemScrollOffset: Int,
    onAnimeSelected: (Int) -> Unit,
    onScrollPositionChanged: (index: Int, offset: Int) -> Unit,
    onVote: (CollectionVote) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onComments: () -> Unit,
    onRetry: () -> Unit,
    loadingFocusRequester: FocusRequester,
    retryFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            isLoading -> TvLoadingScreen(
                modifier = Modifier
                    .focusRequester(loadingFocusRequester)
                    .focusable(),
            )

            error != null -> TvStateMessage(
                title = error,
                icon = Icons.Filled.Warning,
                retryLabel = stringResource(CoreR.string.common_retry),
                onRetry = onRetry,
                retryFocusRequester = retryFocusRequester,
                modifier = Modifier.align(Alignment.Center),
                fillMaxSize = false,
            )

            collection != null -> CollectionGrid(
                collection = collection,
                isVoteLoading = isVoteLoading,
                isOwner = isOwner,
                isMutationLoading = isMutationLoading,
                firstVisibleItemIndex = firstVisibleItemIndex,
                isRowLayout = isRowLayout,
                firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
                onAnimeSelected = onAnimeSelected,
                onScrollPositionChanged = onScrollPositionChanged,
                onVote = onVote,
                onEdit = onEdit,
                onDelete = onDelete,
                onComments = onComments,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionGrid(
    collection: CollectionDetail,
    isVoteLoading: Boolean,
    isOwner: Boolean,
    isMutationLoading: Boolean,
    firstVisibleItemIndex: Int,
    isRowLayout: Boolean,
    firstVisibleItemScrollOffset: Int,
    onAnimeSelected: (Int) -> Unit,
    onScrollPositionChanged: (index: Int, offset: Int) -> Unit,
    onVote: (CollectionVote) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onComments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = firstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
    )
    val scope = rememberCoroutineScope()
    val animes = collection.animes
    val animeIds = remember(animes) { animes.map { it.id } }

    val gridFocusRequester = remember { FocusRequester() }
    val headerFocusRequester = remember { FocusRequester() }
    val focusRequesters = remember(animeIds) { List(animes.size) { FocusRequester() } }
    val animeFocusRequesters = remember(animeIds, focusRequesters) {
        animeIds.zip(focusRequesters).toMap()
    }
    val focusRestoreState = rememberTvLazyFocusRestoreState<Int>(collection.id)
    var gridHasFocus by remember { mutableStateOf(false) }
    var isRestoringFocus by remember { mutableStateOf(false) }
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val cardWidth = currentTvTitleCardDimensions().width
    // сбрасывается при смене коллекции — при первом входе фокус на заголовке
    var firstEntry by rememberSaveable(collection.id) { mutableStateOf(true) }
    var restoreFocusJob by remember { mutableStateOf<Job?>(null) }
    // Комментарии открываются поверх: на возврате фокус должен снова встать на их кнопку, а не на заголовок.
    val commentsFocusRequester = remember { FocusRequester() }
    var returnToComments by rememberSaveable(collection.id) { mutableStateOf(false) }

    fun rememberFocusedAnime(index: Int) {
        firstEntry = false
        animeIds.getOrNull(index)?.let { key ->
            focusRestoreState.onItemFocused(key, index)
        }
    }

    fun restoreTargetIndex(): Int {
        if (animes.isEmpty()) return 0
        return focusRestoreState.targetIndex(animeIds)?.coerceIn(0, animes.lastIndex) ?: 0
    }

    fun gridFallbackFocusRequester(): FocusRequester =
        if (returnToComments) {
            commentsFocusRequester
        } else if (firstEntry) {
            headerFocusRequester
        } else {
            focusRequesters.getOrNull(restoreTargetIndex()) ?: headerFocusRequester
        }

    fun requestAnimeFocus(
        index: Int,
        fallbackFocusRequester: FocusRequester,
    ) {
        if (animes.isEmpty()) return
        val target = index.coerceIn(0, animes.lastIndex)
        rememberFocusedAnime(target)
        isRestoringFocus = true
        restoreFocusJob = launchTvLazyGridKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = animeIds,
            gridState = gridState,
            itemFocusRequesters = animeFocusRequesters,
            fallbackFocusRequester = fallbackFocusRequester,
            fallbackIndex = target,
            lazyIndexOffset = 1,
            onRestoreFinished = {
                isRestoringFocus = false
            },
        )
    }

    fun requestHeaderFocus() {
        restoreFocusJob?.cancel()
        isRestoringFocus = false
        if (returnToComments) {
            returnToComments = false
            runCatching { commentsFocusRequester.requestFocus() }
            return
        }
        runCatching { headerFocusRequester.requestFocus() }
    }

    DisposableEffect(Unit) {
        onDispose { restoreFocusJob?.cancel() }
    }

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) -> onScrollPositionChanged(index, offset) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalSpacing = TvCardSpacing.Horizontal
        // Построчные карточки — одна колонка на всю ширину.
        val gridColumnCount = if (isRowLayout) {
            1
        } else {
            tvPosterGridColumns(
                availableWidth = maxWidth - TvScreenPadding.Horizontal - TvScreenPadding.Horizontal,
                cardWidth = cardWidth,
                spacing = horizontalSpacing,
            )
        }

        val gridStartExtent = rememberTvGridStartExtent(TvScreenPadding.Vertical, TvCardSpacing.Vertical)

        CompositionLocalProvider(
            LocalBringIntoViewSpec provides rememberTvTopAnchoredGridBringIntoViewSpec(TvCardSpacing.Vertical),
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(gridColumnCount),
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(gridFocusRequester)
                    .tvFocusRestorer(fallback = gridFallbackFocusRequester())
                    .onFocusChanged { state ->
                        val hadFocus = gridHasFocus
                        gridHasFocus = state.hasFocus
                        if (!state.hasFocus) {
                            isRestoringFocus = false
                        }
                        if (state.isFocused && !hadFocus && !isRestoringFocus) {
                            if (firstEntry) {
                                requestHeaderFocus()
                            } else if (animes.isNotEmpty()) {
                                requestAnimeFocus(restoreTargetIndex(), headerFocusRequester)
                            }
                        }
                    }
                    .focusable(),
                contentPadding = PaddingValues(
                    start = TvScreenPadding.Horizontal,
                    end = TvScreenPadding.Horizontal,
                    top = TvScreenPadding.Vertical,
                    bottom = TvScreenPadding.Vertical,
                ),
                verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical + TvTopAnchoredExtraRowGap),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CollectionHeader(
                        collection = collection,
                        isVoteLoading = isVoteLoading,
                        isOwner = isOwner,
                        isMutationLoading = isMutationLoading,
                        onVote = onVote,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        onComments = {
                            returnToComments = true
                            onComments()
                        },
                        commentsFocusRequester = commentsFocusRequester,
                        titleFocusRequester = headerFocusRequester,
                        downFocusRequester = focusRequesters.firstOrNull(),
                        modifier = gridStartExtent.measure,
                    )
                }

                itemsIndexed(animes, key = { index, anime -> lazyKey("collectionanime", anime.id, index) }) { index, anime ->
                    val stableOnClick = remember(anime.id, index) {
                        {
                            rememberFocusedAnime(index)
                            onAnimeSelected(anime.id)
                        }
                    }
                    val stableOnFocused =
                        remember(anime.id, index) { { rememberFocusedAnime(index) } }
                    CollectionAnimeCard(
                        modifier = Modifier
                            .focusRequester(focusRequesters[index])
                            .tvWholeItemBringIntoView(gridStartExtent.takeIf { index < gridColumnCount })
                            .tvLazyGridRowFocusNavigation(
                                index = index,
                                columnCount = gridColumnCount,
                                itemCount = animes.size,
                                gridState = gridState,
                                scope = scope,
                                focusRequesterAt = focusRequesters::getOrNull,
                                // нулевой lazy-индекс занимает шапка коллекции
                                lazyIndexOffset = 1,
                            )
                            .focusProperties {
                                if (index % gridColumnCount == 0) {
                                    mainMenuFocusRequester?.let { left = it }
                                }
                                if (index < gridColumnCount) {
                                    up = headerFocusRequester
                                }
                            }
                            .onFocusChanged { state ->
                                if (state.hasFocus && !isRestoringFocus) {
                                    rememberFocusedAnime(index)
                                }
                            },
                        item = anime,
                        isRowLayout = isRowLayout,
                        onClick = stableOnClick,
                        onFocused = stableOnFocused,
                    )
                }
            }
        }
    }
}
