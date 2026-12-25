package su.afk.yummy.tv.feature.comments.ui.mobile.view

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_loading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.domain.comments.model.CommentVote
import su.afk.yummy.tv.feature.comments.CommentsState
import su.afk.yummy.tv.feature.comments.resources.Res
import su.afk.yummy.tv.feature.comments.resources.comments_load_more_replies
@Composable
internal fun CommentThread(
    item: CommentsState.CommentUi,
    currentUserId: Int,
    isModerator: Boolean,
    depth: Int,
    onReply: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onReport: (Int) -> Unit,
    onVote: (Int, CommentVote) -> Unit,
    onToggleChildren: (Int) -> Unit,
    onLoadMoreChildren: (Int) -> Unit,
    onAuthorSelected: (Int) -> Unit,
    onAnimeSelected: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        CommentItem(
            comment = item.comment,
            currentUserId = currentUserId,
            isModerator = isModerator,
            childrenVisible = item.childrenVisible,
            onReply = onReply,
            onEdit = onEdit,
            onDelete = onDelete,
            onReport = onReport,
            onVote = onVote,
            onToggleChildren = onToggleChildren,
            onAuthorSelected = onAuthorSelected,
            onAnimeSelected = onAnimeSelected,
        )
        if (item.childrenVisible) {
            RepliesBranch(depth = depth) {
                item.children.forEach { child ->
                    CommentThread(
                        item = child,
                        currentUserId = currentUserId,
                        isModerator = isModerator,
                        depth = (depth + 1).coerceAtMost(2),
                        onReply = onReply,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        onReport = onReport,
                        onVote = onVote,
                        onToggleChildren = onToggleChildren,
                        onLoadMoreChildren = onLoadMoreChildren,
                        onAuthorSelected = onAuthorSelected,
                        onAnimeSelected = onAnimeSelected,
                    )
                }
                if (item.childrenLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        YummyLoadingIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(DesignSystemRes.string.common_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item.childrenError?.let { error ->
                    Text(
                        text = error.asString(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                if (item.childrenHasMore) {
                    InlineTextAction(
                        text = stringResource(Res.string.comments_load_more_replies),
                        onClick = { onLoadMoreChildren(item.comment.id) },
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }
        }
    }
}

internal val LikeColor = YummySemanticColors.Like
internal val DislikeColor = YummySemanticColors.Dislike
