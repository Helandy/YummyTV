package su.afk.yummy.tv.feature.library.ui.tv.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.dimensions.tvPosterGridColumns
import su.afk.yummy.tv.core.designsystem.focus.TvTopAnchoredExtraRowGap
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyGridKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTopAnchoredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.time.rememberNowEpochSeconds
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_empty_list
import su.afk.yummy.tv.feature.library.ui.tv.model.LibraryTvCardActions
import su.afk.yummy.tv.feature.library.ui.tv.view.grid.LibraryGridItemCell

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryGrid(
    tab: LibraryTab,
    items: List<LibraryItem>,
    gridFocusRequester: FocusRequester,
    selectedTabFocusRequester: FocusRequester,
    focusStateKey: String,
    showTitleYear: Boolean,
    onAnimeSelected: (Int, String) -> Unit,
    onRemoveEntry: (Int) -> Unit,
    onCardActions: (LibraryTvCardActions) -> Unit,
    /** Спрашивает подтверждение; переданное действие (фокус + удаление) выполняется только после «Удалить». */
    confirmRemoval: (title: String, proceed: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val itemIds = remember(items) { items.map { it.animeId } }
    val focusRequesters = remember(itemIds) { List(items.size) { FocusRequester() } }
    val deleteFocusRequesters = remember(itemIds) { List(items.size) { FocusRequester() } }
    val itemFocusRequesters = remember(itemIds, focusRequesters) { itemIds.zip(focusRequesters).toMap() }
    val focusRestoreState = rememberTvLazyFocusRestoreState<Int>(focusStateKey)
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val nowEpochSeconds = rememberNowEpochSeconds()
    var gridHasFocus by remember { mutableStateOf(false) }
    var isRestoringFocus by remember { mutableStateOf(false) }
    var pendingFocusAfterDeleteIndex by remember { mutableStateOf<Int?>(null) }
    var pendingDeletedItemId by remember { mutableStateOf<Int?>(null) }
    var restoreFocusJob by remember { mutableStateOf<Job?>(null) }

    fun rememberFocusedItem(index: Int) {
        itemIds.getOrNull(index)?.let { focusRestoreState.onItemFocused(it, index) }
    }

    fun restoreTargetIndex(): Int =
        if (items.isEmpty()) 0 else focusRestoreState.targetIndex(itemIds)?.coerceIn(0, items.lastIndex) ?: 0

    fun gridFallbackFocusRequester(): FocusRequester =
        focusRequesters.getOrNull(restoreTargetIndex()) ?: selectedTabFocusRequester

    fun requestItemFocus(
        index: Int,
        fallbackFocusRequester: FocusRequester? = null,
    ) {
        if (items.isEmpty()) return
        val target = index.coerceIn(0, items.lastIndex)
        rememberFocusedItem(target)
        isRestoringFocus = true
        restoreFocusJob = launchTvLazyGridKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = itemIds,
            gridState = gridState,
            itemFocusRequesters = itemFocusRequesters,
            fallbackFocusRequester = fallbackFocusRequester ?: gridFallbackFocusRequester(),
            fallbackIndex = target,
            onRestoreFinished = { isRestoringFocus = false },
        )
    }

    DisposableEffect(Unit) {
        onDispose { restoreFocusJob?.cancel() }
    }

    LaunchedEffect(items, pendingFocusAfterDeleteIndex, pendingDeletedItemId) {
        val pendingIndex = pendingFocusAfterDeleteIndex ?: return@LaunchedEffect
        val deletedItemId = pendingDeletedItemId ?: return@LaunchedEffect
        if (items.any { it.animeId == deletedItemId }) return@LaunchedEffect
        if (items.isEmpty()) {
            isRestoringFocus = true
            focusRestoreState.clear()
            requestFocusUntilTimeout(selectedTabFocusRequester)
            isRestoringFocus = false
        } else {
            requestItemFocus(
                index = pendingIndex.coerceIn(0, items.lastIndex),
                fallbackFocusRequester = selectedTabFocusRequester,
            )
        }
        pendingFocusAfterDeleteIndex = null
        pendingDeletedItemId = null
    }

    if (items.isEmpty()) {
        TvStateMessage(
            title = stringResource(Res.string.library_empty_list),
            icon = Icons.AutoMirrored.Filled.List,
            modifier = modifier,
        )
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalSpacing = TvCardSpacing.Horizontal
        val gridHorizontalPadding = TvScreenPadding.Horizontal + TvScreenPadding.Horizontal
        val gridColumnCount = tvPosterGridColumns(
            availableWidth = maxWidth - gridHorizontalPadding,
            cardWidth = LibraryCardPreferredWidth,
            spacing = horizontalSpacing,
        )

        CompositionLocalProvider(
            LocalBringIntoViewSpec provides rememberTvTopAnchoredGridBringIntoViewSpec(
                rowSpacing = TvCardSpacing.Vertical,
                topContentPadding = LibraryGridTopPadding,
            ),
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(gridColumnCount),
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(gridFocusRequester)
                    .tvFocusRestorer(
                        fallback = gridFallbackFocusRequester(),
                        enabled = items.isNotEmpty(),
                    )
                    .onFocusChanged { state ->
                        val hadFocus = gridHasFocus
                        gridHasFocus = state.hasFocus
                        if (!state.hasFocus) isRestoringFocus = false
                        val gainedFocus = state.isFocused && !hadFocus
                        if (gainedFocus && items.isNotEmpty() && !isRestoringFocus) {
                            requestItemFocus(restoreTargetIndex())
                        }
                    }
                    .focusable(),
                contentPadding = PaddingValues(
                    start = TvScreenPadding.Horizontal,
                    end = TvScreenPadding.Horizontal,
                    top = LibraryGridTopPadding,
                    bottom = TvScreenPadding.Vertical,
                ),
                verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical + TvTopAnchoredExtraRowGap),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            ) {
                itemsIndexed(items, key = { index, item -> lazyKey("library", item.animeId, index) }) { index, item ->
                    LibraryGridItemCell(
                        tab = tab,
                        item = item,
                        index = index,
                        itemCount = items.size,
                        gridColumnCount = gridColumnCount,
                        nowEpochSeconds = nowEpochSeconds,
                        showTitleYear = showTitleYear,
                        gridState = gridState,
                        scope = scope,
                        focusRequesters = focusRequesters,
                        deleteFocusRequesters = deleteFocusRequesters,
                        mainMenuFocusRequester = mainMenuFocusRequester,
                        selectedTabFocusRequester = selectedTabFocusRequester,
                        gridHasFocus = gridHasFocus,
                        isRestoringFocus = isRestoringFocus,
                        onRememberFocused = ::rememberFocusedItem,
                        onAnimeSelected = onAnimeSelected,
                        onRequestDelete = { itemIndex, targetItem ->
                            confirmRemoval(targetItem.title) {
                                pendingFocusAfterDeleteIndex = itemIndex
                                pendingDeletedItemId = targetItem.animeId
                                val immediateTarget =
                                    if (itemIndex < items.lastIndex) itemIndex + 1 else itemIndex - 1
                                if (immediateTarget >= 0) {
                                    rememberFocusedItem(immediateTarget)
                                    runCatching { focusRequesters[immediateTarget].requestFocus() }
                                } else {
                                    focusRestoreState.clear()
                                    runCatching { selectedTabFocusRequester.requestFocus() }
                                }
                                onRemoveEntry(targetItem.animeId)
                            }
                        },
                        onCardActions = onCardActions,
                    )
                }
            }
        }
    }
}

/** Верхний отступ сетки; тот же отступ передаётся в якорь прокрутки, иначе из-за кромки торчит низ предыдущего ряда. */
private val LibraryGridTopPadding = 8.dp
