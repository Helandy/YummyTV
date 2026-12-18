package su.afk.yummy.tv.feature.catalog.desktop.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.catalog_apply_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_genres
import su.afk.yummy.tv.core.designsystem.desktop.catalog_reset_filters
import su.afk.yummy.tv.core.designsystem.desktop.catalog_types
import su.afk.yummy.tv.feature.catalog.CatalogState

@Composable
internal fun CatalogFilterPanel(
    state: CatalogState.State,
    onEvent: (CatalogState.Event) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.isLoadingFilterOptions) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (state.filterOptions.types.isNotEmpty()) {
                Text(stringResource(Res.string.catalog_types), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.filterOptions.types.forEach { type ->
                        FilterChip(
                            selected = type.id in state.draftFilters.types,
                            onClick = { onEvent(CatalogState.Event.TypeToggled(type.id)) },
                            label = { Text(type.title) },
                        )
                    }
                }
            }
            if (state.filterOptions.genres.isNotEmpty()) {
                Text(stringResource(Res.string.catalog_genres), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.filterOptions.genres.forEach { genre ->
                        FilterChip(
                            selected = genre.id in state.draftFilters.genres,
                            onClick = { onEvent(CatalogState.Event.GenreToggled(genre.id)) },
                            label = { Text(genre.title) },
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onEvent(CatalogState.Event.ApplyFilters) }) {
                    Text(stringResource(Res.string.catalog_apply_filters))
                }
                OutlinedButton(onClick = { onEvent(CatalogState.Event.ResetFilters) }) {
                    Text(stringResource(Res.string.catalog_reset_filters))
                }
            }
        }
    }
}
