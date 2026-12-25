package su.afk.yummy.tv.feature.details.ui.mobile.similar.view

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterCard
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterGrid
import su.afk.yummy.tv.core.designsystem.mobile.cards.MobilePosterYear
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.core.model.anime.posterUrls
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.details.details.model.SimilarUiState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_similar_empty
private const val SIMILAR_SKELETON_COUNT = 6

@Composable
internal fun SimilarRecommendationsGrid(
    similarState: SimilarUiState,
    onAnimeSelected: (Int) -> Unit,
    onVote: (Int, AnimeRecommendationVote) -> Unit,
    pendingVoteAnimeIds: Set<Int>,
    showVoting: Boolean,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val transition = rememberInfiniteTransition(label = "similar_mobile_loading")
    val alpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "similar_mobile_loading_alpha",
    )
    val skeletonColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    MobilePosterGrid(
        contentPadding = PaddingValues(bottom = 8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        when (similarState) {
            SimilarUiState.Loading -> repeat(SIMILAR_SKELETON_COUNT) {
                item {
                    SimilarMobileSkeletonCard(alpha = alpha, color = skeletonColor)
                }
            }

            SimilarUiState.Empty -> item(span = { GridItemSpan(maxLineSpan) }) {
                MobileMessage(
                    title = stringResource(Res.string.details_mobile_similar_empty),
                    fillMaxSize = false,
                )
            }

            is SimilarUiState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                MobileMessage(
                    title = similarState.message.asString(),
                    icon = Icons.Filled.Warning,
                    actionLabel = onRetry?.let { stringResource(DesignSystemRes.string.common_retry) },
                    onAction = onRetry,
                    fillMaxSize = false,
                )
            }

            is SimilarUiState.Content -> {
                items(similarState.items, key = { lazyKey("similar", it.animeId) }) { item ->
                    MobilePosterCard(
                        title = item.title,
                        posterUrls = item.poster.posterUrls(),
                        animeId = item.animeId,
                        rating = item.rating,
                        posterOverlay = {
                            item.year?.let { MobilePosterYear(it) }
                        },
                        footer = {
                            if (showVoting) {
                                MobileSimilarVoteButtons(
                                    item = item,
                                    enabled = item.animeId !in pendingVoteAnimeIds,
                                    onVote = { vote -> onVote(item.animeId, vote) },
                                )
                            }
                        },
                        onClick = { onAnimeSelected(item.animeId) },
                    )
                }
            }
        }
    }
}
