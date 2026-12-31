package su.afk.yummy.tv.feature.collection.ui.tv.view.grid

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.CoroutineScope
import su.afk.yummy.tv.core.designsystem.focus.TvGridStartExtent
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.domain.collection.model.CollectionAnimeItem
import su.afk.yummy.tv.feature.collection.ui.tv.view.CollectionAnimeCard

@Composable
internal fun CollectionGridItemCell(
    anime: CollectionAnimeItem,
    index: Int,
    itemCount: Int,
    gridColumnCount: Int,
    isRowLayout: Boolean,
    gridState: LazyGridState,
    scope: CoroutineScope,
    gridStartExtent: TvGridStartExtent,
    focusRequesters: List<FocusRequester>,
    headerFocusRequester: FocusRequester,
    mainMenuFocusRequester: FocusRequester?,
    isRestoringFocus: Boolean,
    onRememberFocused: (Int) -> Unit,
    onAnimeSelected: (Int) -> Unit,
) {
    val stableOnClick = remember(anime.id, index) {
        {
            onRememberFocused(index)
            onAnimeSelected(anime.id)
        }
    }
    val stableOnFocused = remember(anime.id, index) { { onRememberFocused(index) } }
    CollectionAnimeCard(
        modifier = Modifier
            .focusRequester(focusRequesters[index])
            .tvWholeItemBringIntoView(gridStartExtent.takeIf { index < gridColumnCount })
            .tvLazyGridRowFocusNavigation(
                index = index,
                columnCount = gridColumnCount,
                itemCount = itemCount,
                gridState = gridState,
                scope = scope,
                focusRequesterAt = focusRequesters::getOrNull,
                // нулевой lazy-индекс занимает шапка коллекции
                lazyIndexOffset = 1,
            )
            .focusProperties {
                if (index % gridColumnCount == 0) mainMenuFocusRequester?.let { left = it }
                if (index < gridColumnCount) up = headerFocusRequester
            }
            .onFocusChanged { state ->
                if (state.hasFocus && !isRestoringFocus) onRememberFocused(index)
            },
        item = anime,
        isRowLayout = isRowLayout,
        onClick = stableOnClick,
        onFocused = stableOnFocused,
    )
}
