package su.afk.yummy.tv.feature.reviews.ui.desktop.list

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_best
import su.afk.yummy.tv.core.designsystem.desktop.community_close
import su.afk.yummy.tv.core.designsystem.desktop.community_empty
import su.afk.yummy.tv.core.designsystem.desktop.community_error
import su.afk.yummy.tv.core.designsystem.desktop.community_newest
import su.afk.yummy.tv.core.designsystem.desktop.community_oldest
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.community_sign_in
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.core.utils.formatting.htmlToPlainText
import su.afk.yummy.tv.domain.reviews.model.ReviewSort
import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.feature.reviews.list.ReviewsListState
import su.afk.yummy.tv.feature.reviews.resources.Res as ReviewsRes
import su.afk.yummy.tv.feature.reviews.resources.review_details_title

@Composable
fun ReviewsListDesktopScreen(
    state: ReviewsListState.State,
    effect: Flow<ReviewsListState.Effect>,
    onEvent: (ReviewsListState.Event) -> Unit,
) {
    val pagingItems = state.reviews.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(effect) {
        effect.collect { item ->
            when (item) {
                is ReviewsListState.Effect.ShowToast -> toastMessage = item.message.effectText()
            }
        }
    }

    val isLoading = pagingItems.loadState.refresh is LoadState.Loading
    val isError = pagingItems.loadState.refresh is LoadState.Error

    val nextSort = when (state.sort) {
        ReviewSort.NEW -> ReviewSort.TOP
        ReviewSort.TOP -> ReviewSort.OLD
        ReviewSort.OLD -> ReviewSort.NEW
    }

    BaseDesktopScreen(
        isLoading = isLoading && pagingItems.itemCount == 0,
        isEmpty = !isLoading && !isError && pagingItems.itemCount == 0,
        error = if (isError && pagingItems.itemCount == 0) stringResource(Res.string.community_error) else null,
        onRetry = pagingItems::retry,
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.community_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DesktopSquareIconButton(
                        icon = DesktopIcons.Back,
                        contentDescription = stringResource(Res.string.community_close),
                        onClick = { onEvent(ReviewsListState.Event.BackSelected) },
                        size = 42.dp,
                        modifier = Modifier.testTag("discussion_close"),
                    )
                    Text(
                        text = stringResource(Res.string.community_reviews),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReviewSort.entries.forEach { sort ->
                        val label = when (sort) {
                            ReviewSort.NEW -> stringResource(Res.string.community_newest)
                            ReviewSort.TOP -> stringResource(Res.string.community_best)
                            ReviewSort.OLD -> stringResource(Res.string.community_oldest)
                        }
                        DesktopFilterPill(
                            text = label,
                            selected = state.sort == sort,
                            onClick = {
                                if (!isLoading) {
                                    onEvent(
                                        ReviewsListState.Event.SortSelected(
                                            if (state.sort == sort) nextSort else sort,
                                        ),
                                    )
                                }
                            },
                            modifier = if (state.sort == sort) Modifier.testTag("discussion_sort") else Modifier,
                        )
                    }
                    DesktopSquareIconButton(
                        icon = DesktopIcons.Refresh,
                        contentDescription = stringResource(Res.string.community_refresh),
                        enabled = !isLoading,
                        onClick = { pagingItems.refresh() },
                        size = 40.dp,
                        modifier = Modifier.testTag("discussion_refresh"),
                    )
                }
            }
            toastMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (!state.isSignedIn) {
                Text(
                    text = stringResource(Res.string.community_sign_in),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                state = listState,
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items(
                    count = pagingItems.itemCount,
                    key = { index -> pagingItems.peek(index)?.id ?: "review_$index" },
                ) { index ->
                    val review = pagingItems[index] ?: return@items
                    val reactions = state.reactionOverrides[review.id] ?: review.reactions
                    val plainText = remember(review.html) { review.html.htmlToPlainText() }
                    Surface(
                        modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(
                                    onClick = { onEvent(ReviewsListState.Event.AuthorSelected(review.author.id)) },
                                    modifier = Modifier.testTag("reviewAuthor_${review.author.id}"),
                                ) {
                                    Text(
                                        text = review.author.nickname,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                DesktopTonalPill(
                                    text = stringResource(ReviewsRes.string.review_details_title),
                                    onClick = { onEvent(ReviewsListState.Event.ReviewSelected(review.id)) },
                                    height = 34.dp,
                                    modifier = Modifier.testTag("reviewDetails_${review.id}"),
                                )
                            }
                            Text(
                                text = plainText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DesktopTonalPill(
                                    text = "↑ ${reactions.likes}",
                                    enabled = state.isSignedIn && !isLoading,
                                    containerColor = if (reactions.vote == ReviewVote.LIKE) YummySemanticColors.Like.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (reactions.vote == ReviewVote.LIKE) YummySemanticColors.Like else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { onEvent(ReviewsListState.Event.VoteSelected(review, ReviewVote.LIKE)) },
                                    height = 34.dp,
                                )
                                DesktopTonalPill(
                                    text = "↓ ${reactions.dislikes}",
                                    enabled = state.isSignedIn && !isLoading,
                                    containerColor = if (reactions.vote == ReviewVote.DISLIKE) YummySemanticColors.Dislike.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (reactions.vote == ReviewVote.DISLIKE) YummySemanticColors.Dislike else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { onEvent(ReviewsListState.Event.VoteSelected(review, ReviewVote.DISLIKE)) },
                                    height = 34.dp,
                                )
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
