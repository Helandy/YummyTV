package su.afk.yummy.tv.feature.home.desktop

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_details
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_find_similar
import su.afk.yummy.tv.core.designsystem.desktop.desktop_home
import su.afk.yummy.tv.core.designsystem.desktop.desktop_new_selection
import su.afk.yummy.tv.domain.home.model.HomeFeedItemAction
import su.afk.yummy.tv.feature.home.HomeState

@Composable
fun HomeDesktopScreen(
    state: HomeState.State,
    effect: Flow<HomeState.Effect>,
    onEvent: (HomeState.Event) -> Unit,
    cardSize: Int,
    grid: LazyGridState,
    onOpenAnime: (animeId: Int, title: String, posterUrl: String?, year: String, rating: Double?, description: String) -> Unit,
    onSearchSimilar: (String) -> Unit,
) {
    val detailsLabel = stringResource(Res.string.desktop_details)
    val findSimilarLabel = stringResource(Res.string.desktop_find_similar)

    LaunchedEffect(effect) {
        effect.collect {}
    }

    val sections = state.feed?.sections.orEmpty().filter { it.items.isNotEmpty() }
    val hasContent = sections.isNotEmpty() || state.continueWatching.isNotEmpty()

    BaseDesktopScreen(
        isLoading = state.isLoading && !hasContent,
        isEmpty = !state.isLoading && !hasContent && state.error == null,
        error = if (state.error != null && !hasContent) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(HomeState.Event.RetrySelected) },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.desktop_home),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedButton(
                    onClick = { onEvent(HomeState.Event.RefreshRequested) },
                    modifier = Modifier.testTag("newSelection"),
                ) {
                    Icon(DesktopIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.desktop_new_selection))
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(cardSize.dp),
                state = grid,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.continueWatching.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(Res.string.desktop_continue_watching),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    items(state.continueWatching, key = { "cw_${it.animeId}" }) { entry ->
                        val posterUrl = entry.poster?.big ?: entry.poster?.medium ?: entry.poster?.small
                        DesktopPosterCard(
                            title = entry.animeTitle,
                            posterUrl = posterUrl,
                            year = "",
                            rating = null,
                            type = null,
                            episodesLabel = entry.episode.takeIf { it.isNotBlank() },
                            onClick = {
                                onEvent(HomeState.Event.ContinueWatchingSelected(entry))
                                onOpenAnime(entry.animeId, entry.animeTitle, posterUrl, "", null, entry.description)
                            },
                            modifier = Modifier.testTag("title_${entry.animeId}"),
                        )
                    }
                }

                sections.forEach { section ->
                    val animeItems = section.items.filter { it.action is HomeFeedItemAction.OpenSeries }
                    if (animeItems.isNotEmpty()) {
                        item(key = "sec_${section.type.name}", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = section.title,
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        items(animeItems, key = { "${section.type.name}_${it.id}" }) { item ->
                            val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                            val yearStr = item.year?.toString().orEmpty()
                            ContextMenuArea(items = {
                                listOf(
                                    ContextMenuItem(detailsLabel) {
                                        onEvent(HomeState.Event.AnimeSelected(item.id, item.title))
                                        onOpenAnime(item.id, item.title, posterUrl, yearStr, item.rating, item.description)
                                    },
                                    ContextMenuItem(findSimilarLabel) { onSearchSimilar(item.title) },
                                )
                            }) {
                                DesktopPosterCard(
                                    title = item.title,
                                    posterUrl = posterUrl,
                                    year = yearStr,
                                    rating = item.rating,
                                    type = null,
                                    episodesLabel = item.episodeNumber?.toString(),
                                    onClick = {
                                        onEvent(HomeState.Event.AnimeSelected(item.id, item.title))
                                        onOpenAnime(item.id, item.title, posterUrl, yearStr, item.rating, item.description)
                                    },
                                    modifier = Modifier.testTag("title_${item.id}"),
                                )
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(grid),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
