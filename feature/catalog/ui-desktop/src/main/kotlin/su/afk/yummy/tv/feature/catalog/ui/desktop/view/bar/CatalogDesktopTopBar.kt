package su.afk.yummy.tv.feature.catalog.ui.desktop.view.bar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.catalog_clear_history
import su.afk.yummy.tv.core.designsystem.desktop.catalog_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_random
import su.afk.yummy.tv.core.designsystem.desktop.catalog_reset_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_asc
import su.afk.yummy.tv.core.designsystem.desktop.catalog_sort_desc
import su.afk.yummy.tv.core.designsystem.desktop.desktop_search
import su.afk.yummy.tv.core.designsystem.desktop.visit_catalog
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.CatalogState
import su.afk.yummy.tv.feature.catalog.ui.desktop.utils.labelRes
import su.afk.yummy.tv.feature.catalog.ui.desktop.utils.testTagName
import su.afk.yummy.tv.feature.catalog.ui.desktop.view.CatalogFilterPanel

@Composable
internal fun CatalogDesktopTopBar(
    state: CatalogState.State,
    isLoading: Boolean,
    searchFocus: FocusRequester,
    onRefresh: () -> Unit,
    onEvent: (CatalogState.Event) -> Unit,
) {
    CatalogDesktopSearchRow(
        state = state,
        isLoading = isLoading,
        searchFocus = searchFocus,
        onRefresh = onRefresh,
        onEvent = onEvent,
    )
    CatalogDesktopSortRow(state = state, onEvent = onEvent)

    AnimatedVisibility(visible = state.isFilterPanelOpen) {
        CatalogFilterPanel(state = state, onEvent = onEvent)
    }

    if (state.query.isBlank() && state.searchHistory.isNotEmpty()) {
        CatalogDesktopSearchHistoryRow(
            history = state.searchHistory,
            onSelect = { onEvent(CatalogState.Event.SearchHistorySelected(it)) },
            onClear = { onEvent(CatalogState.Event.SearchHistoryCleared) },
        )
    }
}

@Composable
private fun CatalogDesktopSearchRow(
    state: CatalogState.State,
    isLoading: Boolean,
    searchFocus: FocusRequester,
    onRefresh: () -> Unit,
    onEvent: (CatalogState.Event) -> Unit,
) {
    // TV-стиль: единая верхняя строка — поиск + Фильтры + Случайное + Обновить
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = { onEvent(CatalogState.Event.QueryChanged(it)) },
            modifier = Modifier
                .weight(1f)
                .focusRequester(searchFocus)
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter && event.type == KeyEventType.KeyDown) {
                        onEvent(CatalogState.Event.SearchSubmitted)
                        true
                    } else {
                        false
                    }
                }
                .testTag("search"),
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(Res.string.desktop_search),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = DesktopIcons.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            },
            trailingIcon = if (state.query.isNotEmpty()) {
                {
                    IconButton(onClick = { onEvent(CatalogState.Event.QueryChanged("")) }) {
                        Icon(
                            imageVector = DesktopIcons.Clear,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                null
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            ),
        )

        DesktopSquareIconButton(
            icon = DesktopIcons.Sliders,
            contentDescription = stringResource(Res.string.catalog_filters),
            selected = state.isFilterPanelOpen || state.filters.activeCount > 0,
            badgeCount = state.filters.activeCount,
            onClick = {
                if (state.isFilterPanelOpen) {
                    onEvent(CatalogState.Event.CloseFilters)
                } else {
                    onEvent(CatalogState.Event.OpenFilters)
                }
            },
            size = 52.dp,
            modifier = Modifier.testTag("catalogFilters"),
        )

        DesktopSquareIconButton(
            icon = DesktopIcons.Dice,
            contentDescription = stringResource(Res.string.catalog_random),
            enabled = !state.isRandomAnimeLoading,
            onClick = { onEvent(CatalogState.Event.RandomAnimeSelected) },
            size = 52.dp,
            modifier = Modifier.testTag("catalogRandom"),
        )

        DesktopSquareIconButton(
            icon = DesktopIcons.Refresh,
            contentDescription = stringResource(Res.string.visit_catalog),
            enabled = !isLoading,
            onClick = onRefresh,
            size = 52.dp,
            modifier = Modifier.testTag("catalogRefresh"),
        )
    }
}

@Composable
private fun CatalogDesktopSortRow(
    state: CatalogState.State,
    onEvent: (CatalogState.Event) -> Unit,
) {
    // Компактная полоса сортировки (одна строка, без нагромождения Material FilterChip)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchSort.options.forEach { sort ->
            DesktopFilterPill(
                text = stringResource(sort.labelRes()),
                selected = state.filters.sort == sort,
                onClick = {
                    onEvent(CatalogState.Event.SortSelected(sort))
                    onEvent(CatalogState.Event.ApplyFilters)
                },
                modifier = Modifier.testTag(sort.testTagName()),
            )
        }
        DesktopFilterPill(
            text = stringResource(
                if (state.filters.sortForward) Res.string.catalog_sort_asc else Res.string.catalog_sort_desc,
            ),
            selected = !state.filters.sortForward,
            onClick = {
                onEvent(CatalogState.Event.SortDirectionToggled)
                onEvent(CatalogState.Event.ApplyFilters)
            },
            modifier = Modifier.testTag("catalogSortDirection"),
        )
        if (state.filters.activeCount > 0) {
            TextButton(
                onClick = { onEvent(CatalogState.Event.ResetFilters) },
                modifier = Modifier.testTag("catalogReset"),
            ) {
                Text(
                    text = stringResource(Res.string.catalog_reset_filters),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun CatalogDesktopSearchHistoryRow(
    history: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        history.forEach { entry ->
            DesktopTonalPill(
                text = entry,
                icon = DesktopIcons.History,
                onClick = { onSelect(entry) },
                height = 32.dp,
            )
        }
        TextButton(
            onClick = onClear,
            modifier = Modifier.testTag("catalogClearHistory"),
        ) {
            Text(
                text = stringResource(Res.string.catalog_clear_history),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
