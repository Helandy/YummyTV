package su.afk.yummy.tv.feature.collection.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopListRowCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.collection.CollectionState
import su.afk.yummy.tv.feature.collection.ui.desktop.view.collection.CollectionDesktopDialogs
import su.afk.yummy.tv.feature.collection.ui.desktop.view.collection.CollectionDesktopHeader

@Composable
fun CollectionDesktopScreen(
    state: CollectionState.State,
    effect: Flow<CollectionState.Effect>,
    onEvent: (CollectionState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    val collection = state.collection
    var notice by remember(effect) { mutableStateOf("") }
    LaunchedEffect(effect) {
        effect.collect { if (it is CollectionState.Effect.ShowToast) notice = it.message.effectText() }
    }
    BaseDesktopScreen(
        isLoading = state.isLoading && collection == null,
        isEmpty = !state.isLoading && collection == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(CollectionState.Event.RetrySelected) },
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.desktop_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        topBar = { CollectionDesktopHeader(state = state, notice = notice, onEvent = onEvent) },
    ) {
        collection?.let { data ->
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (data.description.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.widthIn(max = 920.dp),
                    ) {
                        Text(
                            text = data.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                    }
                }
                val grid = rememberLazyGridState(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
                LaunchedEffect(grid) {
                    snapshotFlow { grid.firstVisibleItemIndex to grid.firstVisibleItemScrollOffset }
                        .collect { (index, offset) -> onEvent(CollectionState.Event.GridScrolled(index, offset)) }
                }
                val rows = state.titleCardLayout == TitleCardLayout.ROW
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        columns = if (rows) GridCells.Fixed(1) else GridCells.Adaptive(cardSize.dp),
                        state = grid,
                        modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(data.animes, key = { it.id }) { anime ->
                            val open = { onEvent(CollectionState.Event.AnimeSelected(anime.id)) }
                            val tag = Modifier.testTag("collectionAnime_${anime.id}")
                            val posterUrl = anime.poster?.big ?: anime.poster?.medium ?: anime.poster?.small
                            if (rows) {
                                DesktopListRowCard(
                                    title = anime.title,
                                    posterUrl = posterUrl,
                                    year = anime.year?.toString().orEmpty(),
                                    rating = anime.rating,
                                    subtitle = anime.description.take(120),
                                    onClick = open,
                                    modifier = tag,
                                )
                            } else {
                                DesktopPosterCard(
                                    title = anime.title,
                                    posterUrl = posterUrl,
                                    rating = anime.rating,
                                    year = anime.year?.toString().orEmpty(),
                                    modifier = tag,
                                    onClick = open,
                                )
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
    }
    CollectionDesktopDialogs(state = state, onEvent = onEvent)
}
