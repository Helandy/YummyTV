package su.afk.yummy.tv.feature.home.ui.desktop.recommendations

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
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
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPosterGridSkeleton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_recommendations_title
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsState

@Composable
fun HomeRecommendationsDesktopScreen(
    state: HomeRecommendationsState.State,
    effect: Flow<HomeRecommendationsState.Effect>,
    onEvent: (HomeRecommendationsState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    val gridState = rememberLazyGridState()
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = !state.isLoading && state.error == null && state.items.isEmpty(),
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(HomeRecommendationsState.Event.RetrySelected) },
        retryTag = "recommendationsRetry",
        loadingContent = { DesktopPosterGridSkeleton(cardSize) },
        topBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(Res.string.desktop_back),
                    onClick = { onEvent(HomeRecommendationsState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("recommendationsBack"),
                )
                Text(
                    text = state.title.ifBlank { stringResource(Res.string.desktop_recommendations_title) },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(cardSize.coerceAtLeast(1).dp),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("recommendationsGrid"),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                itemsIndexed(state.items, key = { index, item -> "${item.id}:$index" }) { index, item ->
                    DesktopPosterCard(
                        title = item.title,
                        posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small,
                        year = item.year?.toString().orEmpty(),
                        rating = item.rating,
                        type = null,
                        episodesLabel = item.episodeNumber?.toString(),
                        onClick = { onEvent(HomeRecommendationsState.Event.AnimeSelected(item.id, item.title)) },
                        modifier = Modifier.testTag("recommendation_${item.id}_$index"),
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(gridState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
