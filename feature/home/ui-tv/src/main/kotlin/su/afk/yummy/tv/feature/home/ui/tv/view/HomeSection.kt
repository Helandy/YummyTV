package su.afk.yummy.tv.feature.home.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.components.lazy.KeepLazyListAtStartOnNewHead
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.dimensions.currentTvHomeFeedCardDimensions
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.ui.tv.utils.focusKey
import su.afk.yummy.tv.feature.home.ui.tv.view.row.HomeSectionFocusEffects
import su.afk.yummy.tv.feature.home.ui.tv.view.row.HomeSectionItemCard
import su.afk.yummy.tv.feature.home.ui.tv.view.row.homeTvRowKeyNavigation
import su.afk.yummy.tv.feature.home.ui.tv.view.row.resolveHomeSectionRestoreIndex

@Composable
internal fun HomeSection(
    title: String,
    items: List<HomeFeedItem>,
    showYear: Boolean,
    onItemSelected: (sectionId: String, item: HomeFeedItem) -> Unit,
    onItemLongClick: ((HomeFeedItem) -> Unit)? = null,
    rowFocusRequester: FocusRequester? = null,
    registerFocusHandler: ((suspend () -> Boolean)?) -> Unit = {},
    rowIsFocused: Boolean = false,
    rowKey: String = "",
    restoreItemKey: String? = null,
    onFocusedItemKeyChanged: ((String) -> Unit)? = null,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    bottomPadding: Dp = 20.dp,
    focusedCardScale: Float = 1.04f,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val rowHasFocusState = remember { mutableStateOf(false) }
    val isRestoringFocusState = remember { mutableStateOf(false) }
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    var focusMoveJob by remember { mutableStateOf<Job?>(null) }
    var lastFocusedIndex by rememberSaveable(rowKey.ifBlank { title }) { mutableIntStateOf(0) }
    var currentFocusedIndex by remember { mutableIntStateOf(-1) }
    // Размер ряда на момент длинного нажатия: если карточку скрыли, фокус нужно вернуть в ряд.
    var itemsSizeBeforeLongClick by remember { mutableIntStateOf(-1) }
    var lastFocusedItemKey by rememberSaveable(rowKey.ifBlank { title }) { mutableStateOf<String?>(null) }
    val rowFocusRequesterToUse = rowFocusRequester ?: remember { FocusRequester() }
    val focusRequesters = remember(items.size) { List(items.size) { FocusRequester() } }
    KeepLazyListAtStartOnNewHead(
        state = listState,
        headKey = items.firstOrNull()?.focusKey(),
        enabled = !rowHasFocusState.value,
    )

    fun restoreIndex(): Int =
        resolveHomeSectionRestoreIndex(items, restoreItemKey, lastFocusedItemKey, lastFocusedIndex)

    fun focusRequesterForItem(index: Int): FocusRequester =
        if (index == restoreIndex()) rowFocusRequesterToUse else focusRequesters[index]

    suspend fun requestItemFocus(index: Int): Boolean {
        val target = index.coerceIn(0, items.lastIndex)
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == target }) {
            listState.scrollToItem(target)
        }
        return requestFocusUntilTimeout(focusRequesterForItem(target))
    }

    fun rememberFocusedItem(index: Int) {
        currentFocusedIndex = index
        lastFocusedIndex = index
        val itemKey = items.getOrNull(index)?.focusKey()
        lastFocusedItemKey = itemKey
        itemKey?.let { onFocusedItemKeyChanged?.invoke(it) }
    }

    fun cancelPendingFocusMove() {
        focusMoveJob?.cancel()
        focusMoveJob = null
        isRestoringFocusState.value = false
    }

    HomeSectionFocusEffects(
        itemsCount = items.size,
        restoreItemKey = restoreItemKey,
        rowHasFocus = rowHasFocusState.value,
        itemsSizeBeforeLongClick = itemsSizeBeforeLongClick,
        listState = listState,
        resolveRestoreIndex = ::restoreIndex,
        requestItemFocus = ::requestItemFocus,
        onRememberFocused = ::rememberFocusedItem,
        onClearLongClickSize = { itemsSizeBeforeLongClick = -1 },
        registerFocusHandler = registerFocusHandler,
    )

    val collectionCardWidth = currentTvHomeFeedCardDimensions().width * 2
    Column {
        HomeSectionHeader(
            title = title,
            active = rowIsFocused || rowHasFocusState.value,
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
            contentPadding = PaddingValues(
                start = TvScreenPadding.Horizontal,
                end = TvScreenPadding.Horizontal,
                top = 8.dp,
                bottom = bottomPadding,
            ),
            modifier = Modifier
                .focusProperties {
                    upFocusRequester?.let { up = it }
                    downFocusRequester?.let { down = it }
                }
                .tvFocusRestorer(
                    fallback = items.getOrNull(restoreIndex())?.let {
                        focusRequesterForItem(restoreIndex())
                    } ?: FocusRequester.Default,
                )
                .onFocusChanged { state ->
                    val hadFocus = rowHasFocusState.value
                    rowHasFocusState.value = state.hasFocus
                    if (!state.hasFocus) {
                        currentFocusedIndex = -1
                        cancelPendingFocusMove()
                    } else if (!hadFocus && items.isNotEmpty()) {
                        isRestoringFocusState.value = true
                        focusMoveJob?.cancel()
                        focusMoveJob = scope.launch {
                            val target = restoreIndex()
                            requestItemFocus(target)
                            isRestoringFocusState.value = false
                            rememberFocusedItem(target)
                        }
                    }
                }
                .homeTvRowKeyNavigation(
                    resolveFocusedIndex = {
                        currentFocusedIndex.takeIf { it in items.indices } ?: lastFocusedIndex
                    },
                    mainMenuFocusRequester = mainMenuFocusRequester,
                    onCancelPendingFocusMove = ::cancelPendingFocusMove,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                ),
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.focusKey() },
                contentType = { _, item -> if (item.collection != null) "collection_card" else "feed_card" },
            ) { index, item ->
                HomeSectionItemCard(
                    item = item,
                    index = index,
                    rowKey = rowKey,
                    showYear = showYear,
                    collectionCardWidth = collectionCardWidth,
                    focusedCardScale = focusedCardScale,
                    focusRequester = focusRequesterForItem(index),
                    mainMenuFocusRequester = mainMenuFocusRequester,
                    upFocusRequester = upFocusRequester,
                    downFocusRequester = downFocusRequester,
                    onFocused = {
                        currentFocusedIndex = index
                        if (!isRestoringFocusState.value && rowHasFocusState.value) {
                            rememberFocusedItem(index)
                        }
                    },
                    onClick = {
                        rememberFocusedItem(index)
                        onItemSelected(rowKey, item)
                    },
                    onLongClick = onItemLongClick?.let { handler ->
                        {
                            rememberFocusedItem(index)
                            itemsSizeBeforeLongClick = items.size
                            handler(item)
                        }
                    },
                )
            }
        }
    }
}
