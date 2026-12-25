package su.afk.yummy.tv.feature.home.ui.desktop.recommendations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsState

@Composable
fun HomeRecommendationsDesktopScreen(
    state: HomeRecommendationsState.State,
    effect: Flow<HomeRecommendationsState.Effect>,
    onEvent: (HomeRecommendationsState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = !state.isLoading && state.error == null && state.items.isEmpty(),
        error = if (state.error != null) stringResource(Res.string.desktop_error) else null,
        onRetry = { onEvent(HomeRecommendationsState.Event.RetrySelected) },
        retryTag = "recommendationsRetry",
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onEvent(HomeRecommendationsState.Event.BackSelected) }, modifier = Modifier.testTag("recommendationsBack")) {
                    Text(stringResource(Res.string.desktop_back))
                }
                Text(state.title.ifBlank { stringResource(Res.string.desktop_recommendations_title) }, style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(cardSize.coerceAtLeast(1).dp),
            modifier = Modifier.fillMaxSize().testTag("recommendationsGrid"),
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
    }
}
