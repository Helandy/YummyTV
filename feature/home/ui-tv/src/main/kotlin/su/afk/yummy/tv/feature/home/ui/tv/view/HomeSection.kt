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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.components.lazy.KeepLazyListAtStartOnNewHead
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.components.CollectionStatBadges
import su.afk.yummy.tv.core.designsystem.dimensions.currentTvHomeFeedCardDimensions
import su.afk.yummy.tv.core.designsystem.tv.TvCollectionCard
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.ui.tv.utils.newEpisodeBadge
import su.afk.yummy.tv.feature.home.ui.tv.utils.newEpisodeSubtitle
import su.afk.yummy.tv.feature.home.ui.tv.utils.focusKey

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
    var lastFocusedItemKey by rememberSaveable(rowKey.ifBlank { title }) {
        mutableStateOf<String?>(
            null
        )
    }
    val rowFocusRequesterToUse = rowFocusRequester ?: remember { FocusRequester() }
    val focusRequesters = remember(items.size) {
        List(items.size) { FocusRequester() }
    }
    KeepLazyListAtStartOnNewHead(
        state = listState,
        headKey = items.firstOrNull()?.focusKey(),
        enabled = !rowHasFocusState.value,
    )

    fun restoreIndex(): Int {
        if (items.isEmpty()) return 0
        val targetKey = restoreItemKey ?: lastFocusedItemKey
        val keyedIndex = targetKey?.let { key ->
            items.indexOfFirst { it.focusKey() == key }
        } ?: -1
        return keyedIndex.takeIf { it >= 0 } ?: lastFocusedIndex.coerceIn(0, items.lastIndex)
    }

    fun focusRequesterForItem(index: Int): FocusRequester =
        if (index == restoreIndex()) rowFocusRequesterToUse else focusRequesters[index]

    suspend fun requestItemFocus(index: Int) {
        val target = index.coerceIn(0, items.lastIndex)
        val isVisible = listState.layoutInfo.visibleItemsInfo.any { it.index == target }
        if (!isVisible) {
            listState.scrollToItem(target)
        }
        requestFocusUntilTimeout(focusRequesterForItem(target))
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

    // Обработчик для requestRowFocus дашборда: rowFocusRequester прикреплён к карточке под
    // restoreIndex(), которая после обновления фида может быть не скомпонована в LazyRow —
    // сначала подкручиваем ряд к ней, иначе requestFocus() гарантированно фейлится.
    val restoreItemFocus by rememberUpdatedState<suspend () -> Boolean>(handler@{
        if (items.isEmpty()) return@handler false
        val target = restoreIndex()
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == target }) {
            listState.scrollToItem(target)
        }
        requestFocusUntilTimeout(focusRequesterForItem(target))
    })
    DisposableEffect(Unit) {
        registerFocusHandler { restoreItemFocus() }
        onDispose { registerFocusHandler(null) }
    }

    // Пока ряд не в фокусе, держим карточку восстановления скомпонованной: к ней прикреплён
    // rowFocusRequester, через который в ряд входят снаружи и в обход обработчика (вход
    // из бокового меню, focusProperties.up/down, fallback focusRestorer'а) — иначе после
    // обновления фида requestFocus() на отсоединённом requester'е молча фейлится.
    LaunchedEffect(items, restoreItemKey) {
        if (items.isEmpty() || rowHasFocusState.value) return@LaunchedEffect
        val target = restoreIndex()
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == target }) {
            listState.scrollToItem(target)
        }
    }

    // Карточка, на которой стоял фокус, могла исчезнуть после длинного нажатия (скрытая
    // рекомендация) — вместе с ней ряд теряет фокус, поэтому возвращаем его на соседа.
    LaunchedEffect(items) {
        val sizeBefore = itemsSizeBeforeLongClick
        if (sizeBefore < 0 || items.size >= sizeBefore) return@LaunchedEffect
        itemsSizeBeforeLongClick = -1
        if (items.isEmpty()) return@LaunchedEffect
        val target = restoreIndex()
        requestItemFocus(target)
        rememberFocusedItem(target)
    }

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
                    }
                    if (state.hasFocus && !hadFocus && items.isNotEmpty()) {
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
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> {
                            val focusedIndex = currentFocusedIndex
                                .takeIf { it in items.indices }
                                ?: lastFocusedIndex
                            if (focusedIndex <= 0) {
                                cancelPendingFocusMove()
                                mainMenuFocusRequester?.requestFocus()
                                mainMenuFocusRequester != null
                            } else {
                                false
                            }
                        }

                        Key.DirectionRight -> false

                        Key.DirectionUp -> {
                            cancelPendingFocusMove()
                            onMoveUp?.invoke()
                            onMoveUp != null
                        }

                        Key.DirectionDown -> {
                            cancelPendingFocusMove()
                            onMoveDown?.invoke()
                            onMoveDown != null
                        }

                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> false

                        else -> false
                    }
                },
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.focusKey() },
                contentType = { _, item -> if (item.collection != null) "collection_card" else "feed_card" },
            ) { index, item ->
                val wrappedOnFocused = { _: Int, _: Int? ->
                    currentFocusedIndex = index
                    if (!isRestoringFocusState.value) {
                        if (rowHasFocusState.value) {
                            rememberFocusedItem(index)
                        }
                    }
                }
                val collection = item.collection
                if (collection != null) {
                    TvCollectionCard(
                        title = item.title,
                        posterUrls = collection.posterUrls,
                        onClick = {
                            rememberFocusedItem(index)
                            onItemSelected(rowKey, item)
                        },
                        onFocused = { wrappedOnFocused(item.id, null) },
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
                            .width(collectionCardWidth)
                            .focusRequester(focusRequesterForItem(index))
                            .focusProperties {
                                if (index == 0) mainMenuFocusRequester?.let { left = it }
                                upFocusRequester?.let { up = it }
                                downFocusRequester?.let { down = it }
                            },
                    )
                    return@itemsIndexed
                }
                HomeFeedCard(
                    modifier = Modifier.focusRequester(focusRequesterForItem(index)),
                    item = item,
                    showYear = showYear,
                    subtitle = item.newEpisodeSubtitle(),
                    badge = item.newEpisodeBadge(),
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
                    onFocused = wrappedOnFocused,
                    leftFocusRequester = mainMenuFocusRequester.takeIf { index == 0 },
                    upFocusRequester = upFocusRequester,
                    downFocusRequester = downFocusRequester,
                    focusedScale = focusedCardScale,
                )
            }
        }
    }
}
