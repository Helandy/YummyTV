package su.afk.yummy.tv.feature.comments.ui.desktop.view.card

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_answer
import su.afk.yummy.tv.core.designsystem.desktop.community_delete
import su.afk.yummy.tv.core.designsystem.desktop.community_edit
import su.afk.yummy.tv.core.designsystem.desktop.community_replies
import su.afk.yummy.tv.core.designsystem.desktop.community_report
import su.afk.yummy.tv.domain.comments.model.Comment
import su.afk.yummy.tv.domain.comments.model.CommentVote
import su.afk.yummy.tv.feature.comments.CommentsState

@Composable
internal fun CommentRowActionsBar(
    comment: Comment,
    isDeleted: Boolean,
    isOwn: Boolean,
    isSignedIn: Boolean,
    isModerator: Boolean,
    isLoading: Boolean,
    onEvent: (CommentsState.Event) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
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
                enabled = isSignedIn && !isLoading,
            ) {
                Text((if (comment.vote == CommentVote.LIKE) "✓ " else "") + "↑ ${comment.likes}")
            }
            TextButton(
                onClick = { onEvent(CommentsState.Event.VoteSelected(comment.id, CommentVote.DISLIKE)) },
                enabled = isSignedIn && !isLoading,
            ) {
                Text((if (comment.vote == CommentVote.DISLIKE) "✓ " else "") + "↓ ${comment.dislikes}")
            }
            if (isSignedIn) {
                TextButton(
                    onClick = { onEvent(CommentsState.Event.ReplySelected(comment.id)) },
                    enabled = !isLoading,
                ) {
                    Text(stringResource(Res.string.community_answer))
                }
                TextButton(
                    onClick = { onEvent(CommentsState.Event.ReportSelected(comment.id)) },
                    enabled = !isLoading,
                    modifier = Modifier.testTag("discussion_report_${comment.id}"),
                ) { Text(stringResource(Res.string.community_report)) }
            }
            if (isOwn || isModerator) {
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
                    Text(stringResource(Res.string.community_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
