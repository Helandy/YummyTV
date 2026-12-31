package su.afk.yummy.tv.feature.reviews.ui.desktop.list.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.utils.formatting.htmlToPlainText
import su.afk.yummy.tv.domain.reviews.model.AnimeReviewSummary
import su.afk.yummy.tv.domain.reviews.model.ReviewReactions
import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.feature.reviews.list.ReviewsListState
import su.afk.yummy.tv.feature.reviews.resources.review_details_title
import su.afk.yummy.tv.feature.reviews.resources.Res as ReviewsRes

@Composable
internal fun ReviewDesktopCard(
    review: AnimeReviewSummary,
    reactions: ReviewReactions,
    isSignedIn: Boolean,
    isLoading: Boolean,
    onEvent: (ReviewsListState.Event) -> Unit,
) {
    val plainText = remember(review.html) { review.html.htmlToPlainText() }
    val isLiked = reactions.vote == ReviewVote.LIKE
    val isDisliked = reactions.vote == ReviewVote.DISLIKE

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
                    enabled = isSignedIn && !isLoading,
                    containerColor = if (isLiked) {
                        YummySemanticColors.Like.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (isLiked) {
                        YummySemanticColors.Like
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = { onEvent(ReviewsListState.Event.VoteSelected(review, ReviewVote.LIKE)) },
                    height = 34.dp,
                )
                DesktopTonalPill(
                    text = "↓ ${reactions.dislikes}",
                    enabled = isSignedIn && !isLoading,
                    containerColor = if (isDisliked) {
                        YummySemanticColors.Dislike.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (isDisliked) {
                        YummySemanticColors.Dislike
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = { onEvent(ReviewsListState.Event.VoteSelected(review, ReviewVote.DISLIKE)) },
                    height = 34.dp,
                )
            }
        }
    }
}
