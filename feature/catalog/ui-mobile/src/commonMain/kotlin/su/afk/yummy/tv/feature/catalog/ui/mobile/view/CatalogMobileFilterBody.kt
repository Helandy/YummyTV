package su.afk.yummy.tv.feature.catalog.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchFilters
import su.afk.yummy.tv.domain.catalog.model.SearchSort
import su.afk.yummy.tv.feature.catalog.ui.mobile.utils.ageOptions
import su.afk.yummy.tv.feature.catalog.ui.mobile.utils.label
import su.afk.yummy.tv.feature.catalog.ui.mobile.utils.seasonOptions
import su.afk.yummy.tv.feature.catalog.ui.mobile.utils.statusOptions
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filter_age
import su.afk.yummy.tv.feature.catalog.resources.search_filter_exclude_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genre_screen_title
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_season
import su.afk.yummy.tv.feature.catalog.resources.search_filter_sort
import su.afk.yummy.tv.feature.catalog.resources.search_filter_status
import su.afk.yummy.tv.feature.catalog.resources.search_filter_type
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year_from
import su.afk.yummy.tv.feature.catalog.resources.search_filter_year_to
import su.afk.yummy.tv.feature.catalog.resources.search_filters
import su.afk.yummy.tv.feature.catalog.resources.search_filters_apply
import su.afk.yummy.tv.feature.catalog.resources.search_filters_loading
import su.afk.yummy.tv.feature.catalog.resources.search_filters_reset
import su.afk.yummy.tv.feature.catalog.resources.search_mobile_filters_apply_with_count
@Composable
internal fun ColumnScope.CatalogMobileFilterBody(
    draftFilters: SearchFilters,
    filterOptions: SearchFilterOptions,
    isLoadingFilterOptions: Boolean,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenExcludedGenres: () -> Unit,
    onTypeToggled: (String) -> Unit,
    onStatusToggled: (String) -> Unit,
    onSeasonToggled: (String) -> Unit,
    onAgeRatingToggled: (Int) -> Unit,
    onFromYearChanged: (Int?) -> Unit,
    onToYearChanged: (Int?) -> Unit,
    onSortSelected: (SearchSort) -> Unit,
    onSortDirectionToggled: () -> Unit,
) {
    SheetHeader(
        title = stringResource(Res.string.search_filters),
        onBack = onBack,
        backIcon = Icons.AutoMirrored.Filled.ArrowForward,
        actionLabel = stringResource(Res.string.search_filters_reset),
        actionVisible = draftFilters.activeCount > 0,
        onClose = onReset,
    )

    if (isLoadingFilterOptions) {
        Text(
            text = stringResource(Res.string.search_filters_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FilterSection(title = stringResource(Res.string.search_filter_genre_screen_title)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterNavigationRow(
                    title = stringResource(Res.string.search_filter_genres),
                    icon = Icons.Filled.Sell,
                    selectedCount = draftFilters.genres.size,
                    onClick = onOpenGenres,
                )
                FilterNavigationRow(
                    title = stringResource(Res.string.search_filter_exclude_genres),
                    icon = Icons.Filled.Block,
                    selectedCount = draftFilters.excludedGenres.size,
                    onClick = onOpenExcludedGenres,
                )
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_sort)) {
            ChipFlow {
                SearchSort.options.forEach { sort ->
                    val selected = draftFilters.sort == sort
                    SortChip(
                        label = sort.label(),
                        selected = selected,
                        reversed = (draftFilters.sortForward != sort.defaultForward).takeIf { selected },
                        onClick = { if (selected) onSortDirectionToggled() else onSortSelected(sort) },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_type)) {
            ChipFlow {
                filterOptions.types.forEach { type ->
                    FilterChip(
                        label = type.title,
                        selected = type.id in draftFilters.types,
                        onClick = { onTypeToggled(type.id) },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_status)) {
            ChipFlow {
                statusOptions().forEach { option ->
                    FilterChip(
                        label = option.label,
                        selected = option.value in draftFilters.statuses,
                        onClick = { onStatusToggled(option.value) },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_age)) {
            ChipFlow {
                ageOptions().forEach { option ->
                    FilterChip(
                        label = option.label,
                        selected = option.value in draftFilters.ageRatings,
                        onClick = { onAgeRatingToggled(option.value) },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_season)) {
            ChipFlow {
                seasonOptions().forEach { option ->
                    FilterChip(
                        label = option.label,
                        selected = option.value in draftFilters.seasons,
                        onClick = { onSeasonToggled(option.value) },
                    )
                }
            }
        }

        FilterSection(title = stringResource(Res.string.search_filter_year)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                YearField(
                    label = stringResource(Res.string.search_filter_year_from),
                    value = draftFilters.fromYear,
                    onValueChanged = onFromYearChanged,
                    modifier = Modifier.weight(1f),
                )
                YearField(
                    label = stringResource(Res.string.search_filter_year_to),
                    value = draftFilters.toYear,
                    onValueChanged = onToYearChanged,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    Button(
        onClick = onApply,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            if (draftFilters.activeCount > 0) {
                stringResource(
                    Res.string.search_mobile_filters_apply_with_count,
                    draftFilters.activeCount,
                )
            } else {
                stringResource(Res.string.search_filters_apply)
            },
        )
    }
}
