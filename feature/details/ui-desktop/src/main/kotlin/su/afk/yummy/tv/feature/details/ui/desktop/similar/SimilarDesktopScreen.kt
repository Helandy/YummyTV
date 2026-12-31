package su.afk.yummy.tv.feature.details.ui.desktop.similar

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopCardSize
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_ai
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_dislike
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_dismiss
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_hide
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_like
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_restore
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_similar_users
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.details.details.model.SimilarUiState
import su.afk.yummy.tv.feature.details.similar.SimilarState

@Composable
fun SimilarDesktopScreen(
    state: SimilarState.State,
    effect: Flow<SimilarState.Effect>,
    onEvent: (SimilarState.Event) -> Unit,
) {
    val cardSize = LocalDesktopCardSize.current
    val gridState = rememberLazyGridState()
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is SimilarState.Effect.ShowToast -> notice = action.message.effectText()
            }
        }
    }

    BaseDesktopScreen(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DesktopSquareIconButton(
                        icon = DesktopIcons.Back,
                        contentDescription = stringResource(Res.string.desktop_back),
                        onClick = { onEvent(SimilarState.Event.BackSelected) },
                        size = 42.dp,
                        modifier = Modifier.testTag("similarBack"),
                    )
                    Text(
                        text = stringResource(Res.string.desktop_similar_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DesktopFilterPill(
                        text = stringResource(Res.string.desktop_similar_users),
                        selected = !state.fromAi,
                        onClick = { if (state.fromAi) onEvent(SimilarState.Event.SourceSelected(false)) },
                        modifier = Modifier.testTag("similarUsers"),
                    )
                    DesktopFilterPill(
                        text = stringResource(Res.string.desktop_similar_ai),
                        selected = state.fromAi,
                        onClick = { if (!state.fromAi) onEvent(SimilarState.Event.SourceSelected(true)) },
                        modifier = Modifier.testTag("similarAi"),
                    )
                    DesktopTonalPill(
                        text = stringResource(
                            if (state.isRecommendationIgnored) {
                                Res.string.desktop_similar_restore
                            } else {
                                Res.string.desktop_similar_hide
                            },
                        ),
                        enabled = !state.isRecommendationMutationPending,
                        onClick = { onEvent(SimilarState.Event.RecommendationVisibilityToggled) },
                        height = 36.dp,
                        modifier = Modifier.testTag("similarVisibility"),
                    )
                }
            }
            notice?.let { message ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { notice = null }) { Text(stringResource(Res.string.desktop_similar_dismiss)) }
                }
            }
        },
    ) {
        when (val content = state.similarState) {
            SimilarUiState.Loading -> DesktopPosterGridSkeleton(cardSize)
            SimilarUiState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(Res.string.desktop_similar_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is SimilarUiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(Res.string.desktop_error), color = MaterialTheme.colorScheme.error)
                    DesktopPrimaryPill(
                        text = stringResource(Res.string.desktop_retry),
                        icon = DesktopIcons.Refresh,
                        onClick = { onEvent(SimilarState.Event.RetrySelected) },
                        modifier = Modifier.testTag("similarRetry"),
                    )
                }
            }

            is SimilarUiState.Content -> Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive((cardSize + 20).coerceAtLeast(184).dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("similarList"),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(content.items, key = { it.animeId }) { item ->
                        val posterUrl = item.poster?.big ?: item.poster?.medium ?: item.poster?.small
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DesktopPosterCard(
                                title = item.title,
                                posterUrl = posterUrl,
                                year = item.year?.toString().orEmpty(),
                                rating = item.rating,
                                type = item.type,
                                onClick = { onEvent(SimilarState.Event.AnimeSelected(item.animeId)) },
                                modifier = Modifier.testTag("similarOpen_${item.animeId}"),
                            )
                            if (!state.fromAi) {
                                val enabled = item.animeId !in state.pendingVoteAnimeIds
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    DesktopTonalPill(
                                        text = "↑ ${item.likes}",
                                        enabled = enabled,
                                        containerColor = if (item.vote ==
                                            AnimeRecommendationVote.LIKE
                                        ) {
                                            YummySemanticColors.Like.copy(alpha = 0.22f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        contentColor = if (item.vote ==
                                            AnimeRecommendationVote.LIKE
                                        ) {
                                            YummySemanticColors.Like
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        onClick = {
                                            onEvent(
                                                SimilarState.Event.VoteSelected(
                                                    item.animeId,
                                                    AnimeRecommendationVote.LIKE,
                                                ),
                                            )
                                        },
                                        height = 32.dp,
                                        modifier = Modifier.weight(1f).testTag("similarLike_${item.animeId}"),
                                    )
                                    DesktopTonalPill(
                                        text = "↓ ${item.dislikes}",
                                        enabled = enabled,
                                        containerColor = if (item.vote ==
                                            AnimeRecommendationVote.DISLIKE
                                        ) {
                                            YummySemanticColors.Dislike.copy(alpha = 0.22f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        contentColor = if (item.vote ==
                                            AnimeRecommendationVote.DISLIKE
                                        ) {
                                            YummySemanticColors.Dislike
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        onClick = {
                                            onEvent(
                                                SimilarState.Event.VoteSelected(
                                                    item.animeId,
                                                    AnimeRecommendationVote.DISLIKE,
                                                ),
                                            )
                                        },
                                        height = 32.dp,
                                        modifier = Modifier.weight(1f).testTag("similarDislike_${item.animeId}"),
                                    )
                                }
                            }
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
