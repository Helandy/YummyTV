package su.afk.yummy.tv.feature.bloggers.ui.mobile.view

import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_reactions_title
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileReactionSelection
import su.afk.yummy.tv.core.designsystem.mobile.MobileReactionsCard
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoReaction
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoVote

@Composable
internal fun BloggerVideoReactions(
    reaction: BloggerVideoReaction,
    enabled: Boolean,
    onVote: (BloggerVideoVote) -> Unit,
    modifier: Modifier = Modifier,
) {
    MobileReactionsCard(
        title = stringResource(Res.string.blogger_video_reactions_title),
        likes = reaction.likes,
        dislikes = reaction.dislikes,
        selection = when (reaction.vote) {
            BloggerVideoVote.LIKE -> MobileReactionSelection.LIKE
            BloggerVideoVote.DISLIKE -> MobileReactionSelection.DISLIKE
            BloggerVideoVote.NONE -> MobileReactionSelection.NONE
        },
        enabled = enabled,
        onLikeClick = { onVote(BloggerVideoVote.LIKE) },
        onDislikeClick = { onVote(BloggerVideoVote.DISLIKE) },
        modifier = modifier,
    )
}
