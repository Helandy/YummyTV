package su.afk.yummy.tv.feature.comments.ui.mobile.view

import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_loading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import su.afk.yummy.tv.core.designsystem.components.ErrorBanner
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.error.uiMessage
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.paging.safeItemKey
import su.afk.yummy.tv.feature.comments.CommentsState
import su.afk.yummy.tv.feature.comments.utils.resolve

@Composable
internal fun CommentsList(
    state: CommentsState.State,
    pagingComments: LazyPagingItems<CommentsState.CommentUi>,
    appendState: LoadState,
    listState: LazyListState,
    topInset: Dp,
    onEvent: (CommentsState.Event) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .mobileContentMaxWidth()
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topInset + 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (appendState as? LoadState.Error)?.error?.let { error ->
            item(key = "soft_error") {
                ErrorBanner(
                    message = error.uiMessage(),
                    onRetry = { onEvent(CommentsState.Event.RetrySelected) },
                )
            }
        }
        itemsIndexed(
            items = state.prependedComments,
            key = { _, item -> "prepended_${item.comment.id}" },
        ) { _, item ->
            item.resolve(state)?.let { resolved ->
                CommentThread(
                    item = resolved,
                    currentUserId = state.currentUserId,
                    isModerator = state.isModerator,
                    depth = 0,
                    onReply = { onEvent(CommentsState.Event.ReplySelected(it)) },
                    onEdit = { onEvent(CommentsState.Event.EditSelected(it)) },
                    onDelete = { onEvent(CommentsState.Event.DeleteSelected(it)) },
                    onReport = { onEvent(CommentsState.Event.ReportSelected(it)) },
                    onVote = { commentId, vote ->
                        onEvent(CommentsState.Event.VoteSelected(commentId, vote))
                    },
                    onToggleChildren = {
                        onEvent(CommentsState.Event.ChildrenToggleSelected(it))
                    },
                    onLoadMoreChildren = {
                        onEvent(CommentsState.Event.LoadMoreChildrenSelected(it))
                    },
                    onAuthorSelected = {
                        onEvent(CommentsState.Event.AuthorSelected(it))
                    },
                    onAnimeSelected = { onEvent(CommentsState.Event.AnimeSelected(it)) },
                )
            }
        }
        items(
            count = pagingComments.itemCount,
            key = pagingComments.safeItemKey("comment") { it.comment.id },
        ) { index ->
            val item = pagingComments.getOrNull(index)?.resolve(state) ?: return@items
            if (state.prependedComments.any { it.comment.id == item.comment.id }) return@items
            CommentThread(
                item = item,
                currentUserId = state.currentUserId,
                isModerator = state.isModerator,
                depth = 0,
                onReply = { onEvent(CommentsState.Event.ReplySelected(it)) },
                onEdit = { onEvent(CommentsState.Event.EditSelected(it)) },
                onDelete = { onEvent(CommentsState.Event.DeleteSelected(it)) },
                onReport = { onEvent(CommentsState.Event.ReportSelected(it)) },
                onVote = { commentId, vote ->
                    onEvent(CommentsState.Event.VoteSelected(commentId, vote))
                },
                onToggleChildren = {
                    onEvent(CommentsState.Event.ChildrenToggleSelected(it))
                },
                onLoadMoreChildren = {
                    onEvent(CommentsState.Event.LoadMoreChildrenSelected(it))
                },
                onAuthorSelected = {
                    onEvent(CommentsState.Event.AuthorSelected(it))
                },
                onAnimeSelected = { onEvent(CommentsState.Event.AnimeSelected(it)) },
            )
        }
        if (appendState is LoadState.Loading) {
            item(key = "loading_more") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YummyLoadingIndicator(modifier = Modifier.padding(end = 10.dp).size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(DesignSystemRes.string.common_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
