package su.afk.yummy.tv.feature.catalog.ui.tv.view.results

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.delay
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester

private const val SearchFocusMaxAttempts = 10
private const val SearchFocusSettleMillis = 150L

@Composable
internal fun CatalogResultsFocusEffects(
    preferredContentFocusRequester: FocusRequester,
    isSearchFocusRequested: Boolean,
    isSearchFieldFocused: () -> Boolean,
    searchFieldFocusRequester: FocusRequester,
    gridState: LazyGridState,
    onCancelRestoreFocus: () -> Unit,
    onSearchFocusHandled: () -> Unit,
    restoreFilterButtonFocusToken: Int,
    isFilterPanelOpen: Boolean,
    filterButtonFocusRequester: FocusRequester,
    onFilterButtonFocusRestored: () -> Unit,
) {
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current

    DisposableEffect(preferredContentFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(preferredContentFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }

    DisposableEffect(Unit) {
        onDispose { onCancelRestoreFocus() }
    }

    LaunchedEffect(isSearchFocusRequested) {
        if (!isSearchFocusRequested) return@LaunchedEffect
        // Запрос важнее восстановления фокуса на карточке, оставшейся от прошлого поиска.
        onCancelRestoreFocus()
        gridState.scrollToItem(0)
        // Скаффолд при входе фокуса в контент возвращает его на прошлую карточку уже после первой
        // попытки, поэтому повторяем, пока поле не удержит фокус.
        var attempts = 0
        while (!isSearchFieldFocused() && attempts < SearchFocusMaxAttempts) {
            requestFocusUntilTimeout(searchFieldFocusRequester)
            delay(SearchFocusSettleMillis)
            attempts++
        }
        onSearchFocusHandled()
    }

    LaunchedEffect(restoreFilterButtonFocusToken, isFilterPanelOpen) {
        if (restoreFilterButtonFocusToken <= 0 || isFilterPanelOpen) return@LaunchedEffect
        if (requestFocusUntilTimeout(filterButtonFocusRequester)) {
            onFilterButtonFocusRestored()
        }
    }
}
