package su.afk.yummy.tv.feature.reviews.ui.mobile.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileReactionSelection
import su.afk.yummy.tv.core.designsystem.mobile.MobileReactionsCard
import su.afk.yummy.tv.domain.reviews.model.ReviewReactions
import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.review_reactions_title
@Composable
internal fun ReviewReactionsCard(
    reactions: ReviewReactions,
    onVote: (ReviewVote) -> Unit,
    modifier: Modifier = Modifier,
) {
    MobileReactionsCard(
        title = stringResource(Res.string.review_reactions_title),
        likes = reactions.likes,
        dislikes = reactions.dislikes,
        selection = when (reactions.vote) {
            ReviewVote.LIKE -> MobileReactionSelection.LIKE
            ReviewVote.DISLIKE -> MobileReactionSelection.DISLIKE
            ReviewVote.NONE -> MobileReactionSelection.NONE
        },
        enabled = true,
        onLikeClick = {
            onVote(if (reactions.vote == ReviewVote.LIKE) ReviewVote.NONE else ReviewVote.LIKE)
        },
        onDislikeClick = {
            onVote(
                if (reactions.vote == ReviewVote.DISLIKE) ReviewVote.NONE else ReviewVote.DISLIKE,
            )
        },
        modifier = modifier,
    )
}
