package su.afk.yummy.tv.feature.reviews.ui.desktop.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_best
import su.afk.yummy.tv.core.designsystem.desktop.community_close
import su.afk.yummy.tv.core.designsystem.desktop.community_empty
import su.afk.yummy.tv.core.designsystem.desktop.community_error
import su.afk.yummy.tv.core.designsystem.desktop.community_newest
import su.afk.yummy.tv.core.designsystem.desktop.community_oldest
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.community_sign_in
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

    val sortRes = when (state.sort) {
        ReviewSort.NEW -> Res.string.community_newest
        ReviewSort.TOP -> Res.string.community_best
        ReviewSort.OLD -> Res.string.community_oldest
    }
    val nextSort = when (state.sort) {
        ReviewSort.NEW -> ReviewSort.TOP
        ReviewSort.TOP -> ReviewSort.OLD
        ReviewSort.OLD -> ReviewSort.NEW
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { onEvent(ReviewsListState.Event.SortSelected(nextSort)) },
                modifier = Modifier.testTag("discussion_sort"),
                enabled = !isLoading,
            ) {
                Text(stringResource(sortRes))
            }
            TextButton(
                onClick = { pagingItems.refresh() },
                modifier = Modifier.testTag("discussion_refresh"),
                enabled = !isLoading,
            ) {
                Text(stringResource(Res.string.community_refresh))
            }
            TextButton(
                onClick = { onEvent(ReviewsListState.Event.BackSelected) },
                modifier = Modifier.testTag("discussion_close"),
            ) {
                Text(stringResource(Res.string.community_close))
            }
        }

        if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (isError) Text(stringResource(Res.string.community_error), color = MaterialTheme.colorScheme.error)
        toastMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }

        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isError && !isLoading && pagingItems.itemCount == 0) {
                item { Text(stringResource(Res.string.community_empty)) }
            }

            items(pagingItems.itemCount) { index ->
                val review = pagingItems[index] ?: return@items
                val reactions = state.reactionOverrides[review.id] ?: review.reactions
                val plainText = remember(review.html) { review.html.htmlToPlainText() }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TextButton(
                            onClick = { onEvent(ReviewsListState.Event.AuthorSelected(review.author.id)) },
                            modifier = Modifier.testTag("reviewAuthor_${review.author.id}"),
                        ) { Text(review.author.nickname, style = MaterialTheme.typography.titleMedium) }
                        Text(plainText)
                        TextButton(
                            onClick = { onEvent(ReviewsListState.Event.ReviewSelected(review.id)) },
                            modifier = Modifier.testTag("reviewDetails_${review.id}"),
                        ) { Text(stringResource(ReviewsRes.string.review_details_title)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = { onEvent(ReviewsListState.Event.VoteSelected(review, ReviewVote.LIKE)) },
                                enabled = state.isSignedIn && !isLoading,
                            ) {
                                Text((if (reactions.vote == ReviewVote.LIKE) "✓ " else "") + "↑ ${reactions.likes}")
                            }
                            TextButton(
                                onClick = { onEvent(ReviewsListState.Event.VoteSelected(review, ReviewVote.DISLIKE)) },
                                enabled = state.isSignedIn && !isLoading,
                            ) {
                                Text((if (reactions.vote == ReviewVote.DISLIKE) "✓ " else "") + "↓ ${reactions.dislikes}")
                            }
                        }
                    }
                }
            }
        }

        if (!state.isSignedIn) {
            Text(stringResource(Res.string.community_sign_in))
        }
    }
}
