package su.afk.yummy.tv.feature.community.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_answer
import su.afk.yummy.tv.core.designsystem.desktop.community_delete
import su.afk.yummy.tv.core.designsystem.desktop.community_deleted
import su.afk.yummy.tv.core.designsystem.desktop.community_edit
import su.afk.yummy.tv.core.designsystem.desktop.community_replies
import su.afk.yummy.tv.domain.comments.model.CommentVote
import su.afk.yummy.tv.feature.comments.CommentsState

@Composable
internal fun CommentRowCard(
    item: CommentsState.CommentUi,
    state: CommentsState.State,
    isLoading: Boolean,
    onEvent: (CommentsState.Event) -> Unit,
) {
    val comment = item.comment
    val isDeleted = comment.deletedAtEpochSeconds != null
    val isOwn = state.isSignedIn && comment.author.id == state.currentUserId

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(comment.author.name, style = MaterialTheme.typography.titleMedium)
            Text(if (isDeleted) stringResource(Res.string.community_deleted) else comment.text)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (comment.childrenCount > 0) {
                    TextButton(
                        onClick = { onEvent(CommentsState.Event.ChildrenToggleSelected(comment.id)) },
                        enabled = !isLoading,
                    ) {
                        Text(stringResource(Res.string.community_replies, comment.childrenCount))
                    }
                }
                if (!isDeleted) {
                    TextButton(
                        onClick = { onEvent(CommentsState.Event.VoteSelected(comment.id, CommentVote.LIKE)) },
                        enabled = state.isSignedIn && !isLoading,
                    ) {
                        Text((if (comment.vote == CommentVote.LIKE) "✓ " else "") + "↑ ${comment.likes}")
                    }
                    TextButton(
                        onClick = { onEvent(CommentsState.Event.VoteSelected(comment.id, CommentVote.DISLIKE)) },
                        enabled = state.isSignedIn && !isLoading,
                    ) {
                        Text((if (comment.vote == CommentVote.DISLIKE) "✓ " else "") + "↓ ${comment.dislikes}")
                    }
                    if (state.isSignedIn) {
                        TextButton(
                            onClick = { onEvent(CommentsState.Event.ReplySelected(comment.id)) },
                            enabled = !isLoading,
                        ) {
                            Text(stringResource(Res.string.community_answer))
                        }
                    }
                }
                if (isOwn && !isDeleted) {
                    TextButton(
                        onClick = { onEvent(CommentsState.Event.EditSelected(comment.id)) },
                        enabled = !isLoading,
                    ) {
                        Text(stringResource(Res.string.community_edit))
                    }
                    TextButton(
                        onClick = { onEvent(CommentsState.Event.DeleteSelected(comment.id)) },
                        enabled = !isLoading,
                    ) {
                        Text(stringResource(Res.string.community_delete))
                    }
                }
            }

            if (item.childrenVisible && item.children.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(start = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item.children.forEach { child ->
                        Text(
                            text = "${child.comment.author.name}: ${child.comment.text}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
