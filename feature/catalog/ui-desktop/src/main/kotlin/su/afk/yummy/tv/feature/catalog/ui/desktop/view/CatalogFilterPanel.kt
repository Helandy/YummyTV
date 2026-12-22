package su.afk.yummy.tv.feature.catalog.ui.desktop.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.feature.catalog.CatalogState

@Composable
internal fun CatalogFilterPanel(state: CatalogState.State, onEvent: (CatalogState.Event) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.isLoadingFilterOptions) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.filterOptions.types.isNotEmpty()) {
                Text(stringResource(Res.string.catalog_types), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.filterOptions.types.forEach { type ->
                        FilterChip(selected = type.id in state.draftFilters.types,
                            onClick = { onEvent(CatalogState.Event.TypeToggled(type.id)) }, label = { Text(type.title) })
                    }
                }
            }
            if (state.filterOptions.genres.isNotEmpty()) {
                Text(stringResource(Res.string.catalog_genres), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.filterOptions.genres.forEach { genre ->
                        FilterChip(selected = genre.id in state.draftFilters.genres,
                            onClick = { onEvent(CatalogState.Event.GenreToggled(genre.id)) }, label = { Text(genre.title) })
                    }
                }
                Text(stringResource(Res.string.catalog_excluded_genres), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.filterOptions.genres.forEach { genre ->
                        FilterChip(selected = genre.id in state.draftFilters.excludedGenres,
                            onClick = { onEvent(CatalogState.Event.ExcludedGenreToggled(genre.id)) }, label = { Text(genre.title) })
                    }
                }
            }
            Text(stringResource(Res.string.catalog_statuses), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "released" to stringResource(Res.string.catalog_status_released),
                    "ongoing" to stringResource(Res.string.catalog_status_ongoing),
                    "announcement" to stringResource(Res.string.catalog_status_announcement),
                ).forEach { (id, label) ->
                    FilterChip(selected = id in state.draftFilters.statuses,
                        onClick = { onEvent(CatalogState.Event.StatusToggled(id)) }, label = { Text(label) })
                }
            }
            Text(stringResource(Res.string.catalog_season), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "winter" to stringResource(Res.string.catalog_season_winter),
                    "spring" to stringResource(Res.string.catalog_season_spring),
                    "summer" to stringResource(Res.string.catalog_season_summer),
                    "fall" to stringResource(Res.string.catalog_season_fall),
                ).forEach { (id, label) ->
                    FilterChip(selected = id in state.draftFilters.seasons,
                        onClick = { onEvent(CatalogState.Event.SeasonToggled(id)) }, label = { Text(label) })
                }
            }
            Text(stringResource(Res.string.catalog_age), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "G", 2 to "PG", 3 to "PG-13", 4 to "R-17", 5 to "R+").forEach { (id, label) ->
                    FilterChip(selected = id in state.draftFilters.ageRatings,
                        onClick = { onEvent(CatalogState.Event.AgeRatingToggled(id)) }, label = { Text(label) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.draftFilters.fromYear?.toString().orEmpty(),
                    onValueChange = { onEvent(CatalogState.Event.FromYearChanged(it.filter(Char::isDigit).take(4).toIntOrNull())) },
                    label = { Text(stringResource(Res.string.catalog_year_from)) }, singleLine = true,
                    modifier = Modifier.weight(1f).testTag("catalogYearFrom"),
                )
                OutlinedTextField(
                    value = state.draftFilters.toYear?.toString().orEmpty(),
                    onValueChange = { onEvent(CatalogState.Event.ToYearChanged(it.filter(Char::isDigit).take(4).toIntOrNull())) },
                    label = { Text(stringResource(Res.string.catalog_year_to)) }, singleLine = true,
                    modifier = Modifier.weight(1f).testTag("catalogYearTo"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onEvent(CatalogState.Event.ApplyFilters) }) { Text(stringResource(Res.string.catalog_apply_filters)) }
                OutlinedButton(onClick = { onEvent(CatalogState.Event.ResetDraftFilters) }) { Text(stringResource(Res.string.catalog_reset_filters)) }
            }
        }
    }
}
