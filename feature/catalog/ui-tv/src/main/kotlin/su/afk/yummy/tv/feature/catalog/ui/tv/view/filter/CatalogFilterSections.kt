package su.afk.yummy.tv.feature.catalog.ui.tv.view.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Sell
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchFilters
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.model.GenrePickerMode
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genre_screen_title
import su.afk.yummy.tv.feature.catalog.resources.search_filter_open_exclude_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_open_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_season
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort
import su.afk.yummy.tv.feature.catalog.resources.search_filter_status
import su.afk.yummy.tv.feature.catalog.resources.search_filter_type
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year_from
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year_to
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.ageOptions
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.label
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.seasonOptions
import su.afk.yummy.tv.feature.catalog.ui.tv.utils.statusOptions
import su.afk.yummy.tv.feature.catalog.ui.tv.view.ChipFlow
import su.afk.yummy.tv.feature.catalog.ui.tv.view.FilterSection
import su.afk.yummy.tv.feature.catalog.ui.tv.view.SelectableRow
import su.afk.yummy.tv.feature.catalog.ui.tv.view.SortRow
import su.afk.yummy.tv.feature.catalog.ui.tv.view.YearField

@Composable
internal fun CatalogFilterSections(
    draftFilters: SearchFilters,
    filterOptions: SearchFilterOptions,
    initialFocusRequester: FocusRequester,
    includeGenresFocusRequester: FocusRequester,
    excludeGenresFocusRequester: FocusRequester,
    onOpenGenrePicker: (GenrePickerMode) -> Unit,
    onTypeToggled: (String) -> Unit,
    onStatusToggled: (String) -> Unit,
    onSeasonToggled: (String) -> Unit,
    onAgeRatingToggled: (Int) -> Unit,
    onFromYearChanged: (Int?) -> Unit,
    onToYearChanged: (Int?) -> Unit,
    onSortSelected: (SearchSort) -> Unit,
    onSortDirectionToggled: () -> Unit,
) {
    val firstSortFocusRequester = remember { FocusRequester() }
    val lastSortFocusRequester = remember { FocusRequester() }
    val fromYearFocusRequester = remember { FocusRequester() }
    val toYearFocusRequester = remember { FocusRequester() }
    val firstTypeFocusRequester = remember { FocusRequester() }
    val firstStatusFocusRequester = remember { FocusRequester() }
    val firstSeasonFocusRequester = remember { FocusRequester() }
    val firstAgeFocusRequester = remember { FocusRequester() }
    // Под сортировкой идут типы, а если их нет, то статусы
    val belowSortFocusRequester = if (filterOptions.types.isNotEmpty()) {
        firstTypeFocusRequester
    } else {
        firstStatusFocusRequester
    }
    val aboveStatusFocusRequester = if (filterOptions.types.isNotEmpty()) {
        firstTypeFocusRequester
    } else {
        lastSortFocusRequester
    }

    FilterSection(title = stringResource(Res.string.search_filter_genre_screen_title)) {
        ChipFlow {
            SelectableRow(
                label = stringResource(Res.string.search_filter_open_genres, draftFilters.genres.size),
                selected = draftFilters.genres.isNotEmpty(),
                leadingIcon = Icons.Filled.Sell,
                onClick = { onOpenGenrePicker(GenrePickerMode.INCLUDE) },
                modifier = Modifier
                    .focusRequester(includeGenresFocusRequester)
                    .focusProperties {
                        up = initialFocusRequester
                        down = firstSortFocusRequester
                        right = excludeGenresFocusRequester
                    },
            )
            SelectableRow(
                label = stringResource(
                    Res.string.search_filter_open_exclude_genres,
                    draftFilters.excludedGenres.size,
                ),
                selected = draftFilters.excludedGenres.isNotEmpty(),
                leadingIcon = Icons.Filled.Block,
                onClick = { onOpenGenrePicker(GenrePickerMode.EXCLUDE) },
                modifier = Modifier
                    .focusRequester(excludeGenresFocusRequester)
                    .focusProperties {
                        up = initialFocusRequester
                        down = firstSortFocusRequester
                        left = includeGenresFocusRequester
                    },
            )
        }
    }

    FilterSection(title = stringResource(Res.string.search_filter_sort)) {
        ChipFlow {
            SearchSort.options.forEachIndexed { index, sort ->
                val selected = draftFilters.sort == sort
                SortRow(
                    label = sort.label(),
                    selected = selected,
                    reversed = (draftFilters.sortForward != sort.defaultForward).takeIf { selected },
                    onClick = { if (selected) onSortDirectionToggled() else onSortSelected(sort) },
                    modifier = Modifier
                        .then(
                            when (index) {
                                0 -> Modifier.focusRequester(firstSortFocusRequester)
                                SearchSort.options.lastIndex -> Modifier.focusRequester(lastSortFocusRequester)
                                else -> Modifier
                            },
                        )
                        .focusProperties {
                            up = includeGenresFocusRequester
                            down = belowSortFocusRequester
                        },
                )
            }
        }
    }

    CatalogOptionChipSection(
        title = stringResource(Res.string.search_filter_type),
        options = filterOptions.types.map { it.id to it.title },
        selectedValues = draftFilters.types,
        firstFocusRequester = firstTypeFocusRequester,
        upFocusRequester = lastSortFocusRequester,
        downFocusRequester = firstStatusFocusRequester,
        onToggle = onTypeToggled,
    )

    CatalogOptionChipSection(
        title = stringResource(Res.string.search_filter_status),
        options = statusOptions().map { it.value to it.label },
        selectedValues = draftFilters.statuses,
        firstFocusRequester = firstStatusFocusRequester,
        upFocusRequester = aboveStatusFocusRequester,
        downFocusRequester = firstAgeFocusRequester,
        onToggle = onStatusToggled,
    )

    CatalogOptionChipSection(
        title = stringResource(Res.string.search_filter_age),
        options = ageOptions().map { it.value to it.label },
        selectedValues = draftFilters.ageRatings,
        firstFocusRequester = firstAgeFocusRequester,
        upFocusRequester = firstStatusFocusRequester,
        downFocusRequester = firstSeasonFocusRequester,
        onToggle = onAgeRatingToggled,
    )

    CatalogOptionChipSection(
        title = stringResource(Res.string.search_filter_season),
        options = seasonOptions().map { it.value to it.label },
        selectedValues = draftFilters.seasons,
        firstFocusRequester = firstSeasonFocusRequester,
        upFocusRequester = firstAgeFocusRequester,
        downFocusRequester = fromYearFocusRequester,
        onToggle = onSeasonToggled,
    )

    FilterSection(title = stringResource(Res.string.search_filter_year)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            YearField(
                label = stringResource(Res.string.search_filter_year_from),
                value = draftFilters.fromYear,
                onValueChanged = onFromYearChanged,
                focusRequester = fromYearFocusRequester,
                upFocusRequester = firstSeasonFocusRequester,
                rightFocusRequester = toYearFocusRequester,
                modifier = Modifier.weight(1f),
            )
            YearField(
                label = stringResource(Res.string.search_filter_year_to),
                value = draftFilters.toYear,
                onValueChanged = onToYearChanged,
                focusRequester = toYearFocusRequester,
                upFocusRequester = firstSeasonFocusRequester,
                leftFocusRequester = fromYearFocusRequester,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun <T> CatalogOptionChipSection(
    title: String,
    options: List<Pair<T, String>>,
    selectedValues: Set<T>,
    firstFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onToggle: (T) -> Unit,
) {
    FilterSection(title = title) {
        ChipFlow {
            options.forEachIndexed { index, (value, label) ->
                SelectableRow(
                    label = label,
                    selected = value in selectedValues,
                    onClick = { onToggle(value) },
                    modifier = Modifier
                        .then(if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier)
                        .focusProperties {
                            up = upFocusRequester
                            down = downFocusRequester
                        },
                )
            }
        }
    }
}
