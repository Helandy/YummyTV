package su.afk.yummy.tv.feature.library.ui.tv.view.grid

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.CoroutineScope
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.feature.library.mapper.toTitleListCardUi
import su.afk.yummy.tv.feature.library.model.LibraryTab
import su.afk.yummy.tv.feature.library.ui.tv.model.LibraryTvCardActions
import su.afk.yummy.tv.feature.library.ui.tv.view.LibraryAnimeCard
import su.afk.yummy.tv.feature.library.ui.tv.view.LibraryTvDeleteButton

@Composable
internal fun LibraryGridItemCell(
    tab: LibraryTab,
    item: LibraryItem,
    index: Int,
    itemCount: Int,
    gridColumnCount: Int,
    nowEpochSeconds: Long,
    showTitleYear: Boolean,
    gridState: LazyGridState,
    scope: CoroutineScope,
    focusRequesters: List<FocusRequester>,
    deleteFocusRequesters: List<FocusRequester>,
    mainMenuFocusRequester: FocusRequester?,
    selectedTabFocusRequester: FocusRequester,
    gridHasFocus: Boolean,
    isRestoringFocus: Boolean,
    onRememberFocused: (Int) -> Unit,
    onAnimeSelected: (Int, String) -> Unit,
    onRequestDelete: (Int, LibraryItem) -> Unit,
    onCardActions: (LibraryTvCardActions) -> Unit,
) {
    val stableOnClick = remember(item.animeId, index) {
        {
            onRememberFocused(index)
            onAnimeSelected(item.animeId, item.title)
        }
    }
    val stableOnFocused = remember(item.animeId, index) { { onRememberFocused(index) } }
    val posterUrls = item.poster.posterUrls()
    val card = remember(item, tab, posterUrls) { item.toTitleListCardUi(tab, posterUrls) }
    val stableOnDelete = remember(item.animeId, index) { { onRequestDelete(index, item) } }
    val stableOnLongClick = remember(item.animeId, index, stableOnClick, stableOnDelete) {
        {
            onCardActions(
                LibraryTvCardActions(
                    title = item.title,
                    open = stableOnClick,
                    remove = stableOnDelete,
                ),
            )
        }
    }

    LibraryAnimeCard(
        item = card,
        nowEpochSeconds = nowEpochSeconds,
        showYear = showTitleYear,
        onClick = stableOnClick,
        onLongClick = stableOnLongClick,
        onFocused = stableOnFocused,
        deleteButton = {
            LibraryTvDeleteButton(
                onClick = stableOnDelete,
                modifier = Modifier
                    .focusRequester(deleteFocusRequesters[index])
                    .focusProperties {
                        left = focusRequesters[index]
                        // Колонка крестиков: без явных цепочек поиск уходит на карточку ряда ниже.
                        if (index < gridColumnCount) {
                            up = selectedTabFocusRequester
                        } else {
                            deleteFocusRequesters.getOrNull(index - gridColumnCount)?.let { up = it }
                        }
                        deleteFocusRequesters.getOrNull(index + gridColumnCount)?.let { down = it }
                    }
                    // Вертикаль — по крестикам, чтобы колонка не прыгала на карточки.
                    .tvLazyGridRowFocusNavigation(
                        index = index,
                        columnCount = gridColumnCount,
                        itemCount = itemCount,
                        gridState = gridState,
                        scope = scope,
                        focusRequesterAt = deleteFocusRequesters::getOrNull,
                    ),
            )
        },
        modifier = Modifier
            .tvWholeItemBringIntoView()
            .onFocusChanged { state ->
                if (state.hasFocus && gridHasFocus && !isRestoringFocus) {
                    onRememberFocused(index)
                }
            }
            .focusRequester(focusRequesters[index])
            .focusProperties {
                if (index % gridColumnCount == 0) mainMenuFocusRequester?.let { left = it }
                if (index < gridColumnCount) up = selectedTabFocusRequester
                right = deleteFocusRequesters[index]
            }
            // Карточка — единственная цель фокуса в ячейке: колонку при DPAD-вниз
            // страхуем здесь, иначе Compose теряет её на несобранном ряду.
            .tvLazyGridRowFocusNavigation(
                index = index,
                columnCount = gridColumnCount,
                itemCount = itemCount,
                gridState = gridState,
                scope = scope,
                focusRequesterAt = focusRequesters::getOrNull,
            ),
    )
}
