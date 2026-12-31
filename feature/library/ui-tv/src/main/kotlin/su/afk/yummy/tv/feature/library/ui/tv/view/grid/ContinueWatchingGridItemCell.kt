package su.afk.yummy.tv.feature.library.ui.tv.view.grid

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.focus.tvLazyGridRowFocusNavigation
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_episode
import su.afk.yummy.tv.feature.library.resources.library_episode_number
import su.afk.yummy.tv.feature.library.ui.tv.view.ContinueWatchingGridCard

@Composable
internal fun ContinueWatchingGridItemCell(
    entry: HomeContinueWatchingItem,
    index: Int,
    itemCount: Int,
    gridColumnCount: Int,
    adaptiveCardWidth: Dp,
    launchingAnimeId: Int?,
    gridState: LazyGridState,
    scope: CoroutineScope,
    focusRequesters: List<FocusRequester>,
    detailsFocusRequester: FocusRequester,
    deleteFocusRequester: FocusRequester,
    mainMenuFocusRequester: FocusRequester?,
    selectedTabFocusRequester: FocusRequester,
    gridHasFocus: Boolean,
    isRestoringFocus: Boolean,
    onRememberFocused: (Int) -> Unit,
    onEntrySelected: (HomeContinueWatchingItem) -> Unit,
    onDetailsSelected: (HomeContinueWatchingItem) -> Unit,
    onRequestDelete: (Int, HomeContinueWatchingItem) -> Unit,
) {
    val episodeLabel = if (entry.episode.isNotBlank()) {
        stringResource(Res.string.library_episode_number, entry.episode)
    } else {
        stringResource(Res.string.library_episode)
    }
    val stableOnClick = remember(entry, index) {
        {
            onRememberFocused(index)
            onEntrySelected(entry)
        }
    }
    val stableOnDetails = remember(entry, index) {
        {
            onRememberFocused(index)
            onDetailsSelected(entry)
        }
    }
    val stableOnFocused = remember(entry.animeId, index) { { onRememberFocused(index) } }
    val stableOnDelete = remember(entry.animeId, index) { { onRequestDelete(index, entry) } }
    val isFirstCol = index % gridColumnCount == 0
    val isFirstRow = index < gridColumnCount

    ContinueWatchingGridCard(
        entry = entry,
        episodeLabel = episodeLabel,
        isLoading = entry.animeId == launchingAnimeId,
        onClick = stableOnClick,
        onFocused = stableOnFocused,
        onDetails = stableOnDetails,
        onDelete = stableOnDelete,
        cardWidth = adaptiveCardWidth,
        modifier = Modifier
            .tvWholeItemBringIntoView()
            .onFocusChanged { state ->
                if (state.hasFocus && gridHasFocus && !isRestoringFocus) {
                    onRememberFocused(index)
                }
            }
            .tvFocusRestorer(fallback = focusRequesters[index]),
        cardModifier = Modifier
            .focusRequester(focusRequesters[index])
            .focusProperties {
                if (isFirstCol) mainMenuFocusRequester?.let { left = it }
                if (isFirstRow) up = selectedTabFocusRequester
            },
        detailsModifier = Modifier
            .focusRequester(detailsFocusRequester)
            .focusProperties {
                up = focusRequesters[index]
                right = deleteFocusRequester
                if (isFirstCol) mainMenuFocusRequester?.let { left = it }
            }
            .tvLazyGridRowFocusNavigation(
                index = index,
                columnCount = gridColumnCount,
                itemCount = itemCount,
                gridState = gridState,
                scope = scope,
                focusRequesterAt = focusRequesters::getOrNull,
            ),
        deleteModifier = Modifier
            .focusRequester(deleteFocusRequester)
            .focusProperties {
                left = detailsFocusRequester
                up = focusRequesters[index]
            }
            .tvLazyGridRowFocusNavigation(
                index = index,
                columnCount = gridColumnCount,
                itemCount = itemCount,
                gridState = gridState,
                scope = scope,
                focusRequesterAt = focusRequesters::getOrNull,
            ),
        leftFocusRequester = mainMenuFocusRequester.takeIf { isFirstCol },
        rightFocusRequester = null,
        upFocusRequester = selectedTabFocusRequester.takeIf { isFirstRow },
        downFocusRequester = detailsFocusRequester,
    )
}
