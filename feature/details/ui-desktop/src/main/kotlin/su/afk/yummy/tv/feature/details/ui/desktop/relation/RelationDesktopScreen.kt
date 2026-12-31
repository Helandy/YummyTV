package su.afk.yummy.tv.feature.details.ui.desktop.relation

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_relation_title
import su.afk.yummy.tv.feature.details.relation.RelationState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationDesktopScreen(
    state: RelationState.State,
    effect: Flow<RelationState.Effect>,
    onEvent: (RelationState.Event) -> Unit,
) {
    val relation = state.relation
    val cardSize = LocalDesktopCardSize.current
    val gridState = rememberLazyGridState()

    BaseDesktopScreen(
        isLoading = state.isLoading,
        error = if (!state.isLoading && state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(RelationState.Event.RetrySelected) },
        retryTag = "relationRetry",
        loadingContent = { DesktopPosterGridSkeleton(cardSize) },
        topBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    onClick = { onEvent(RelationState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("relationBack"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = relation?.title ?: stringResource(Res.string.desktop_relation_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    relation?.secondaryTitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) {
        if (relation == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.desktop_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(cardSize.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("relationList"),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    relation.description?.takeIf { it.isNotBlank() }?.let { text ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            )
                        }
                    }
                    if (relation.subGenres.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                relation.subGenres.forEach { genre ->
                                    val label = listOfNotNull(
                                        genre.title,
                                        genre.alias?.takeIf {
                                            it.isNotBlank()
                                        },
                                    ).joinToString(" · ")
                                    DesktopFilterPill(
                                        text = label,
                                        selected = false,
                                        onClick = { onEvent(RelationState.Event.SubGenreSelected(genre.id)) },
                                        modifier = Modifier.testTag("relationGenre_${genre.id}"),
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(relation.anime, key = { index, item -> "anime_${item.animeId}_$index" }) { _, anime ->
                        val posterUrl = anime.poster?.big ?: anime.poster?.medium ?: anime.poster?.small
                        DesktopPosterCard(
                            title = anime.title,
                            posterUrl = posterUrl,
                            year = anime.year?.toString().orEmpty(),
                            rating = anime.rating,
                            type = null,
                            onClick = { onEvent(RelationState.Event.AnimeSelected(anime.animeId)) },
                            modifier = Modifier.testTag("relationAnime_${anime.animeId}"),
                        )
                    }
                    if (relation.anime.isEmpty() && relation.subGenres.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                stringResource(Res.string.desktop_empty),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(gridState),
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                )
            }
        }
    }
}
