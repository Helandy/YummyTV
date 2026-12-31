package su.afk.yummy.tv.feature.home.ui.tv.view.row

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import su.afk.yummy.tv.domain.home.model.HomeFeedItem
import su.afk.yummy.tv.feature.home.ui.tv.utils.focusKey

internal fun resolveHomeSectionRestoreIndex(
    items: List<HomeFeedItem>,
    restoreItemKey: String?,
    lastFocusedItemKey: String?,
    lastFocusedIndex: Int,
): Int {
    if (items.isEmpty()) return 0
    val targetKey = restoreItemKey ?: lastFocusedItemKey
    val keyedIndex = targetKey?.let { key -> items.indexOfFirst { it.focusKey() == key } } ?: -1
    return keyedIndex.takeIf { it >= 0 } ?: lastFocusedIndex.coerceIn(0, items.lastIndex)
}

@Composable
internal fun HomeSectionFocusEffects(
    itemsCount: Int,
    restoreItemKey: String?,
    rowHasFocus: Boolean,
    itemsSizeBeforeLongClick: Int,
    listState: LazyListState,
    resolveRestoreIndex: () -> Int,
    requestItemFocus: suspend (Int) -> Boolean,
    onRememberFocused: (Int) -> Unit,
    onClearLongClickSize: () -> Unit,
    registerFocusHandler: ((suspend () -> Boolean)?) -> Unit,
) {
    // Обработчик для requestRowFocus дашборда: rowFocusRequester прикреплён к карточке под
    // restoreIndex(), которая после обновления фида может быть не скомпонована в LazyRow —
    // сначала подкручиваем ряд к ней, иначе requestFocus() гарантированно фейлится.
    val restoreItemFocus by rememberUpdatedState<suspend () -> Boolean>(
        handler@{
            if (itemsCount == 0) return@handler false
            requestItemFocus(resolveRestoreIndex())
        },
    )
    DisposableEffect(Unit) {
        registerFocusHandler { restoreItemFocus() }
        onDispose { registerFocusHandler(null) }
    }

    // Пока ряд не в фокусе, держим карточку восстановления скомпонованной: к ней прикреплён
    // rowFocusRequester, через который в ряд входят снаружи и в обход обработчика (вход
    // из бокового меню, focusProperties.up/down, fallback focusRestorer'а) — иначе после
    // обновления фида requestFocus() на отсоединённом requester'е молча фейлится.
    LaunchedEffect(itemsCount, restoreItemKey) {
        if (itemsCount == 0 || rowHasFocus) return@LaunchedEffect
        val target = resolveRestoreIndex()
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == target }) {
            listState.scrollToItem(target)
        }
    }

    // Карточка, на которой стоял фокус, могла исчезнуть после длинного нажатия (скрытая
    // рекомендация) — вместе с ней ряд теряет фокус, поэтому возвращаем его на соседа.
    LaunchedEffect(itemsCount) {
        if (itemsSizeBeforeLongClick < 0 || itemsCount >= itemsSizeBeforeLongClick) return@LaunchedEffect
        onClearLongClickSize()
        if (itemsCount == 0) return@LaunchedEffect
        val target = resolveRestoreIndex()
        requestItemFocus(target)
        onRememberFocused(target)
    }
}
