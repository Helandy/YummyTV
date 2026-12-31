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
import su.afk.yummy.tv.core.designsystem.focus.TvTopAnchoredFocusInset
import su.afk.yummy.tv.core.designsystem.focus.launchTvLazyGridKeyFocusRestore
import su.afk.yummy.tv.core.designsystem.focus.rememberTvLazyFocusRestoreState
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTopAnchoredGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_empty_list
import su.afk.yummy.tv.feature.library.ui.tv.utils.continueWatchingFocusKey
import su.afk.yummy.tv.feature.library.ui.tv.view.grid.ContinueWatchingGridItemCell

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ContinueWatchingGrid(
    entries: List<HomeContinueWatchingItem>,
    launchingAnimeId: Int?,
    cardSize: LibraryContinueWatchingCardSize,
    gridFocusRequester: FocusRequester,
    selectedTabFocusRequester: FocusRequester,
    focusStateKey: String,
    onEntrySelected: (HomeContinueWatchingItem) -> Unit,
    onDetailsSelected: (HomeContinueWatchingItem) -> Unit,
    onRemoveWatchProgress: (HomeContinueWatchingItem) -> Unit,
    /** Спрашивает подтверждение; переданное действие (фокус + удаление) выполняется только после «Удалить». */
    confirmRemoval: (title: String, proceed: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val entryKeys = remember(entries) { entries.map { it.continueWatchingFocusKey() } }
    val focusRequesters = remember(entryKeys) { List(entries.size) { FocusRequester() } }
    val detailsFocusRequesters = remember(entryKeys) { List(entries.size) { FocusRequester() } }
    val deleteFocusRequesters = remember(entryKeys) { List(entries.size) { FocusRequester() } }
    val entryFocusRequesters = remember(entryKeys, focusRequesters) { entryKeys.zip(focusRequesters).toMap() }
    val focusRestoreState = rememberTvLazyFocusRestoreState<String>(focusStateKey)
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val minCardWidth = cardSize.tvMinCardWidth
    var gridHasFocus by remember { mutableStateOf(false) }
    var isRestoringFocus by remember { mutableStateOf(false) }
    var pendingFocusAfterDeleteIndex by remember { mutableStateOf<Int?>(null) }
    var pendingDeletedEntryId by remember { mutableStateOf<Int?>(null) }
    var restoreFocusJob by remember { mutableStateOf<Job?>(null) }

    fun rememberFocusedEntry(index: Int) {
        entryKeys.getOrNull(index)?.let { focusRestoreState.onItemFocused(it, index) }
    }

    fun restoreTargetIndex(): Int =
        if (entries.isEmpty()) 0 else focusRestoreState.targetIndex(entryKeys)?.coerceIn(0, entries.lastIndex) ?: 0

    fun gridFallbackFocusRequester(): FocusRequester =
        focusRequesters.getOrNull(restoreTargetIndex()) ?: selectedTabFocusRequester

    fun requestEntryFocus(
        index: Int,
        fallbackFocusRequester: FocusRequester? = null,
    ) {
        if (entries.isEmpty()) return
        val target = index.coerceIn(0, entries.lastIndex)
        rememberFocusedEntry(target)
        isRestoringFocus = true
        restoreFocusJob = launchTvLazyGridKeyFocusRestore(
            previousJob = restoreFocusJob,
            scope = scope,
            restoreState = focusRestoreState,
            keys = entryKeys,
            gridState = gridState,
            itemFocusRequesters = entryFocusRequesters,
            fallbackFocusRequester = fallbackFocusRequester ?: gridFallbackFocusRequester(),
            fallbackIndex = target,
            onRestoreFinished = { isRestoringFocus = false },
        )
    }

    DisposableEffect(Unit) {
        onDispose { restoreFocusJob?.cancel() }
    }

    LaunchedEffect(entries, pendingFocusAfterDeleteIndex, pendingDeletedEntryId) {
        val pendingIndex = pendingFocusAfterDeleteIndex ?: return@LaunchedEffect
        val deletedEntryId = pendingDeletedEntryId ?: return@LaunchedEffect
        if (entries.any { it.animeId == deletedEntryId }) return@LaunchedEffect
        if (entries.isEmpty()) {
            isRestoringFocus = true
            focusRestoreState.clear()
            requestFocusUntilTimeout(selectedTabFocusRequester)
            isRestoringFocus = false
        } else {
            requestEntryFocus(
                index = pendingIndex.coerceIn(0, entries.lastIndex),
                fallbackFocusRequester = selectedTabFocusRequester,
            )
        }
        pendingFocusAfterDeleteIndex = null
        pendingDeletedEntryId = null
    }

    if (entries.isEmpty()) {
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
        val gridColumnCount =
            (
                ((maxWidth - gridHorizontalPadding).value + horizontalSpacing.value) /
                    (minCardWidth.value + horizontalSpacing.value)
                ).toInt().coerceAtLeast(1)
        val gridSpacingWidth = horizontalSpacing * (gridColumnCount - 1).coerceAtLeast(0)
        val adaptiveCardWidth = (maxWidth - gridHorizontalPadding - gridSpacingWidth) / gridColumnCount
        CompositionLocalProvider(
            LocalBringIntoViewSpec provides rememberTvTopAnchoredGridBringIntoViewSpec(8.dp),
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(gridColumnCount),
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(gridFocusRequester)
                    .tvFocusRestorer(
                        fallback = gridFallbackFocusRequester(),
                        enabled = entries.isNotEmpty(),
                    )
                    .onFocusChanged { state ->
                        val hadFocus = gridHasFocus
                        gridHasFocus = state.hasFocus
                        if (!state.hasFocus) isRestoringFocus = false
                        val gainedFocus = state.isFocused && !hadFocus
                        if (gainedFocus && entries.isNotEmpty() && !isRestoringFocus) {
                            requestEntryFocus(restoreTargetIndex())
                        }
                    }
                    .focusable(),
                contentPadding = PaddingValues(
                    start = TvScreenPadding.Horizontal,
                    end = TvScreenPadding.Horizontal,
                    top = 16.dp,
                    bottom = TvScreenPadding.Vertical,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp + TvTopAnchoredFocusInset),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            ) {
                itemsIndexed(entries, key = { _, entry -> entry.continueWatchingFocusKey() }) { index, entry ->
                    ContinueWatchingGridItemCell(
                        entry = entry,
                        index = index,
                        itemCount = entries.size,
                        gridColumnCount = gridColumnCount,
                        adaptiveCardWidth = adaptiveCardWidth,
                        launchingAnimeId = launchingAnimeId,
                        gridState = gridState,
                        scope = scope,
                        focusRequesters = focusRequesters,
                        detailsFocusRequester = detailsFocusRequesters[index],
                        deleteFocusRequester = deleteFocusRequesters[index],
                        mainMenuFocusRequester = mainMenuFocusRequester,
                        selectedTabFocusRequester = selectedTabFocusRequester,
                        gridHasFocus = gridHasFocus,
                        isRestoringFocus = isRestoringFocus,
                        onRememberFocused = ::rememberFocusedEntry,
                        onEntrySelected = onEntrySelected,
                        onDetailsSelected = onDetailsSelected,
                        onRequestDelete = { itemIndex, targetEntry ->
                            confirmRemoval(targetEntry.animeTitle.ifBlank { targetEntry.episode }) {
                                pendingFocusAfterDeleteIndex = itemIndex
                                pendingDeletedEntryId = targetEntry.animeId
                                val immediateTarget =
                                    if (itemIndex < entries.lastIndex) itemIndex + 1 else itemIndex - 1
                                if (immediateTarget >= 0) {
                                    rememberFocusedEntry(immediateTarget)
                                    runCatching { focusRequesters[immediateTarget].requestFocus() }
                                } else {
                                    focusRestoreState.clear()
                                    runCatching { selectedTabFocusRequester.requestFocus() }
                                }
                                onRemoveWatchProgress(targetEntry)
                            }
                        },
                    )
                }
            }
        }
    }
}

private val LibraryContinueWatchingCardSize.tvMinCardWidth
    get() = when (this) {
        LibraryContinueWatchingCardSize.COMPACT -> 220.dp
        LibraryContinueWatchingCardSize.STANDARD -> 250.dp
        LibraryContinueWatchingCardSize.LARGE -> 280.dp
    }
