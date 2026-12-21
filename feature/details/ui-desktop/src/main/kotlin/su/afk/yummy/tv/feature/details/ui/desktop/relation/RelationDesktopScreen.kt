package su.afk.yummy.tv.feature.details.ui.desktop.relation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.feature.details.relation.RelationState

@Composable
fun RelationDesktopScreen(
    state: RelationState.State,
    effect: Flow<RelationState.Effect>,
    onEvent: (RelationState.Event) -> Unit,
) {
    val relation = state.relation
    BaseDesktopScreen(
        isLoading = state.isLoading,
        error = if (!state.isLoading && state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(RelationState.Event.RetrySelected) },
        retryTag = "relationRetry",
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(RelationState.Event.BackSelected) }, modifier = Modifier.testTag("relationBack")) {
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(relation?.title ?: stringResource(Res.string.desktop_relation_title), style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) {
        if (relation == null) {
            Text(stringResource(Res.string.desktop_empty))
        } else LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("relationList"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            relation.secondaryTitle?.takeIf { it.isNotBlank() }?.let { text -> item { Text(text) } }
            relation.description?.takeIf { it.isNotBlank() }?.let { text -> item { Text(text) } }
            itemsIndexed(relation.subGenres, key = { index, item -> "genre_${item.id}_$index" }) { _, genre ->
                TextButton(onClick = { onEvent(RelationState.Event.SubGenreSelected(genre.id)) }, modifier = Modifier.testTag("relationGenre_${genre.id}")) {
                    Text(listOfNotNull(genre.title, genre.alias?.takeIf { it.isNotBlank() }).joinToString(" · "))
                }
            }
            itemsIndexed(relation.anime, key = { index, item -> "anime_${item.animeId}_$index" }) { _, anime ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        TextButton(onClick = { onEvent(RelationState.Event.AnimeSelected(anime.animeId)) }, modifier = Modifier.testTag("relationAnime_${anime.animeId}")) {
                            Text(anime.title)
                        }
                        val meta = listOfNotNull(anime.year?.toString(), anime.rating?.toString())
                        if (meta.isNotEmpty()) Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (relation.anime.isEmpty() && relation.subGenres.isEmpty()) item { Text(stringResource(Res.string.desktop_empty)) }
        }
    }
}
