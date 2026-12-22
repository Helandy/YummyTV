package su.afk.yummy.tv.feature.posts.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.MobileReactionSelection
import su.afk.yummy.tv.core.designsystem.mobile.MobileReactionsCard
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.domain.posts.model.PostReaction
import su.afk.yummy.tv.domain.posts.model.PostVote
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_comments
import su.afk.yummy.tv.feature.posts.resources.posts_reactions_title
@Composable
internal fun PostEngagementPanel(
    reaction: PostReaction,
    comments: Int,
    voting: Boolean,
    onVote: (PostVote) -> Unit,
    onCommentsClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MobileReactionsCard(
            title = stringResource(Res.string.posts_reactions_title),
            likes = reaction.likes,
            dislikes = reaction.dislikes,
            selection = when (reaction.vote) {
                PostVote.LIKE -> MobileReactionSelection.LIKE
                PostVote.DISLIKE -> MobileReactionSelection.DISLIKE
                PostVote.NONE -> MobileReactionSelection.NONE
            },
            enabled = !voting,
            onLikeClick = { onVote(PostVote.LIKE) },
            onDislikeClick = { onVote(PostVote.DISLIKE) },
        )
        FilledTonalButton(
            onClick = onCommentsClick,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 13.dp),
        ) {
            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null)
            Text(
                text = stringResource(Res.string.posts_comments, comments.toCompactCount()),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
