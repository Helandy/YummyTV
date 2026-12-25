package su.afk.yummy.tv.feature.catalog.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.domain.catalog.model.SearchFilterOptions
import su.afk.yummy.tv.feature.catalog.model.GenrePickerMode
import su.afk.yummy.tv.feature.catalog.resources.Res
import su.afk.yummy.tv.feature.catalog.resources.search_filter_exclude_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genre_screen_title
import su.afk.yummy.tv.feature.catalog.resources.search_filter_genres
import su.afk.yummy.tv.feature.catalog.resources.search_filter_selected_count
@Composable
internal fun ColumnScope.CatalogMobileGenrePickerBody(
    mode: GenrePickerMode,
    selectedIds: Set<String>,
    filterOptions: SearchFilterOptions,
    onGenreToggled: (String) -> Unit,
    onBack: () -> Unit,
) {
    SheetHeader(
        title = when (mode) {
            GenrePickerMode.INCLUDE -> stringResource(Res.string.search_filter_genres)
            GenrePickerMode.EXCLUDE -> stringResource(Res.string.search_filter_exclude_genres)
        },
        onBack = onBack,
        backIcon = Icons.AutoMirrored.Filled.ArrowForward,
    )
    Text(
        text = stringResource(Res.string.search_filter_selected_count, selectedIds.size),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val genresByGroup = remember(filterOptions.genres) { filterOptions.genres.groupBy { it.groupId } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        filterOptions.genreGroups.forEach { group ->
            val genres = genresByGroup[group.id].orEmpty()
            if (genres.isNotEmpty()) {
                CatalogMobileGenreGroup(
                    title = group.title,
                    genres = genres,
                    selectedIds = selectedIds,
                    onGenreToggled = onGenreToggled,
                )
            }
        }

        val ungroupedGenres = remember(filterOptions.genres, filterOptions.genreGroups) {
            val groupIds = filterOptions.genreGroups.mapTo(HashSet()) { it.id }
            filterOptions.genres.filter { genre -> genre.groupId !in groupIds }
        }
        if (ungroupedGenres.isNotEmpty()) {
            CatalogMobileGenreGroup(
                title = stringResource(Res.string.search_filter_genre_screen_title),
                genres = ungroupedGenres,
                selectedIds = selectedIds,
                onGenreToggled = onGenreToggled,
            )
        }
    }
}
