package su.afk.yummy.tv.feature.catalog.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.domain.catalog.model.SearchGenre
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genre_screen_title
import su.afk.yummy.tv.feature.catalog.resources.search_filter_selected_count
@Composable
internal fun GenresSection(
    title: String,
    selectedIds: Set<String>,
    filterOptions: SearchFilterOptions,
    onGenreToggled: (String) -> Unit,
) {
    FilterSection(title = title) {
        val genresByGroup = remember(filterOptions.genres) { filterOptions.genres.groupBy { it.groupId } }
        filterOptions.genreGroups.forEach { group ->
            val genres = genresByGroup[group.id].orEmpty()
            if (genres.isNotEmpty()) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                ChipFlow {
                    genres.forEach { genre ->
                        GenreRow(
                            genre = genre,
                            selected = genre.id in selectedIds,
                            onClick = { onGenreToggled(genre.id) },
                        )
                    }
                }
            }
        }
        val ungroupedGenres = filterOptions.genres
            .filter { genre -> filterOptions.genreGroups.none { it.id == genre.groupId } }
        if (ungroupedGenres.isNotEmpty()) {
            ChipFlow {
                ungroupedGenres.forEach { genre ->
                    GenreRow(
                        genre = genre,
                        selected = genre.id in selectedIds,
                        onClick = { onGenreToggled(genre.id) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun GenrePickerScreen(
    title: String,
    selectedIds: Set<String>,
    filterOptions: SearchFilterOptions,
    onGenreToggled: (String) -> Unit,
    backFocusRequester: FocusRequester,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(Res.string.search_filter_selected_count, selectedIds.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SelectableRow(
            label = androidStringResource(CoreR.string.common_back),
            selected = false,
            onClick = onBack,
            modifier = Modifier.focusRequester(backFocusRequester),
        )
    }
    GenresSection(
        title = stringResource(Res.string.search_filter_genre_screen_title),
        selectedIds = selectedIds,
        filterOptions = filterOptions,
        onGenreToggled = onGenreToggled,
    )
}

@Composable
private fun GenreRow(
    genre: SearchGenre,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SelectableRow(
        label = genre.title,
        selected = selected,
        onClick = onClick,
    )
}
