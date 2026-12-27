package su.afk.yummy.tv.feature.comments.ui.desktop.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_answer
import su.afk.yummy.tv.core.designsystem.desktop.community_delete
import su.afk.yummy.tv.core.designsystem.desktop.community_deleted
import su.afk.yummy.tv.core.designsystem.desktop.community_edit
import su.afk.yummy.tv.core.designsystem.desktop.community_error
import su.afk.yummy.tv.core.designsystem.desktop.community_load_more_replies
import su.afk.yummy.tv.core.designsystem.desktop.community_replies
import su.afk.yummy.tv.core.designsystem.desktop.community_report
import su.afk.yummy.tv.core.designsystem.desktop.community_retry_replies
import su.afk.yummy.tv.domain.comments.model.CommentVote
import su.afk.yummy.tv.feature.comments.CommentsState

@Composable
internal fun CommentRowCard(
    item: CommentsState.CommentUi,
    state: CommentsState.State,
    isLoading: Boolean,
    onEvent: (CommentsState.Event) -> Unit,
    depth: Int = 0,
) {
    val comment = item.comment
    val isDeleted = comment.deletedAtEpochSeconds != null
    val isOwn = state.isSignedIn && comment.author.id == state.currentUserId

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (depth == 0) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = { onEvent(CommentsState.Event.AuthorSelected(comment.author.id)) },
                    enabled = comment.author.id > 0 && !isLoading,
                    modifier = Modifier.testTag("discussion_author_${comment.author.id}"),
                ) {
                    Text(
                        text = comment.author.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!isDeleted) {
                    comment.item?.let { anime ->
                        TextButton(
                            onClick = { onEvent(CommentsState.Event.AnimeSelected(anime.animeId)) },
                            modifier = Modifier.testTag("commentAnime_${comment.id}"),
                        ) {
                            Text(
                                text = anime.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Text(
                text = if (isDeleted) stringResource(Res.string.community_deleted) else comment.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDeleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )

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
                if (state.isSignedIn && !isDeleted) {
                    TextButton(
                        onClick = { onEvent(CommentsState.Event.ReportSelected(comment.id)) },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("discussion_report_${comment.id}"),
                    ) { Text(stringResource(Res.string.community_report)) }
                }
                if ((isOwn || state.isModerator) && !isDeleted) {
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

            if (item.childrenVisible) {
                Column(
                    modifier = Modifier.padding(start = if (depth < 2) 16.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item.children.forEach { child ->
                        CommentRowCard(
                            item = child,
                            state = state,
                            isLoading = isLoading,
                            onEvent = onEvent,
                            depth = depth + 1,
                        )
                    }
                    if (item.childrenLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (item.childrenError != null) {
                        Text(stringResource(Res.string.community_error), color = MaterialTheme.colorScheme.error)
                    }
                    if (item.childrenHasMore || item.childrenError != null) {
                        TextButton(
                            onClick = { onEvent(CommentsState.Event.LoadMoreChildrenSelected(comment.id)) },
                            enabled = !isLoading && !item.childrenLoading,
                            modifier = Modifier.testTag("discussion_replies_more_${comment.id}"),
                        ) {
                            Text(
                                stringResource(
                                    if (item.childrenError != null) Res.string.community_retry_replies else Res.string.community_load_more_replies,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
