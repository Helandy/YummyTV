package su.afk.yummy.tv.feature.reviews.ui.tv.details

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.TvFocusedGridBringIntoViewSpec
import su.afk.yummy.tv.core.designsystem.focus.tvFocusHighlight
import su.afk.yummy.tv.core.designsystem.focus.tvFocusIndicator
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.core.utils.formatting.toCompactCount
import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsState
import su.afk.yummy.tv.feature.reviews.model.ReviewContentBlock
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.review_comments
import su.afk.yummy.tv.feature.reviews.resources.reviews_empty
import su.afk.yummy.tv.feature.reviews.resources.reviews_error
import su.afk.yummy.tv.feature.reviews.ui.tv.utils.reviewStatusColor
import su.afk.yummy.tv.feature.reviews.ui.tv.utils.reviewStatusLabel
import su.afk.yummy.tv.feature.reviews.ui.tv.view.ReviewActionButton
import su.afk.yummy.tv.feature.reviews.ui.tv.view.ReviewReactionButton
import su.afk.yummy.tv.feature.reviews.ui.tv.view.ReviewRemoteImage
import su.afk.yummy.tv.feature.reviews.ui.tv.view.ReviewRichParagraph
import su.afk.yummy.tv.feature.reviews.utils.parseReviewBlocks

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReviewDetailsTvScreen(
    state: ReviewDetailsState.State,
    effect: Flow<ReviewDetailsState.Effect>,
    onEvent: (ReviewDetailsState.Event) -> Unit,
) {
    val context = LocalContext.current
    effect.collectAsEffect {
        if (it is ReviewDetailsState.Effect.ShowToast) {
            Toast.makeText(context, it.message.effectText(), Toast.LENGTH_SHORT).show()
        }
    }

    when {
        state.loading -> TvLoadingScreen()

        state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TvStateMessage(
                title = stringResource(Res.string.reviews_error),
                icon = Icons.Filled.Warning,
                onRetry = { onEvent(ReviewDetailsState.Event.RetrySelected) },
            )
        }

        state.details == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TvStateMessage(
                title = stringResource(Res.string.reviews_empty),
                icon = Icons.Filled.RateReview,
            )
        }

        else -> {
            val details = requireNotNull(state.details)
            val blocks = remember(details.review.html) { parseReviewBlocks(details.review.html) }
            val topFocus = remember { FocusRequester() }
            LaunchedEffect(details.review.id) { runCatching { topFocus.requestFocus() } }
            CompositionLocalProvider(
                LocalBringIntoViewSpec provides TvFocusedGridBringIntoViewSpec,
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(TvScreenPadding.Horizontal),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Text(
                            text = details.review.author.nickname,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(topFocus)
                                .tvFocusHighlight(
                                    onClick = {
                                        onEvent(ReviewDetailsState.Event.AuthorSelected(details.review.author.id))
                                    },
                                ),
                        )
                    }
                    item {
                        Text(
                            details.review.status.reviewStatusLabel(),
                            color = details.review.status.reviewStatusColor(),
                            modifier = Modifier.tvFocusHighlight(),
                        )
                    }
                    details.review.rating?.let { rating ->
                        item {
                            Box(Modifier.tvFocusHighlight()) {
                                Column {
                                    Text(
                                        "${rating.average ?: 0} / 10",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    rating.categories.forEach {
                                        Text(
                                            "${it.name}: ${it.score}/10",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    details.review.checkComment?.takeIf { it.isNotBlank() }?.let { comment ->
                        item {
                            Text(
                                comment,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.tvFocusHighlight(),
                            )
                        }
                    }
                    items(blocks, key = { it.id }) { block ->
                        val focusModifier = when (block) {
                            is ReviewContentBlock.Image -> Modifier.tvFocusIndicator()
                            is ReviewContentBlock.Paragraph -> Modifier.tvFocusHighlight()
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .then(focusModifier),
                        ) {
                            when (block) {
                                is ReviewContentBlock.Image -> ReviewRemoteImage(
                                    block.url,
                                    block.alt,
                                )

                                is ReviewContentBlock.Paragraph -> ReviewRichParagraph(block)
                            }
                        }
                    }
                    item {
                        val reactions = details.review.reactions
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ReviewReactionButton(
                                icon = Icons.Filled.ThumbUp,
                                count = reactions.likes,
                                color = YummySemanticColors.Like,
                                selected = reactions.vote == ReviewVote.LIKE,
                                onClick = {
                                    onEvent(
                                        ReviewDetailsState.Event.VoteSelected(
                                            if (reactions.vote == ReviewVote.LIKE) ReviewVote.NONE else ReviewVote.LIKE,
                                        ),
                                    )
                                },
                            )
                            ReviewReactionButton(
                                icon = Icons.Filled.ThumbDown,
                                count = reactions.dislikes,
                                color = YummySemanticColors.Dislike,
                                selected = reactions.vote == ReviewVote.DISLIKE,
                                onClick = {
                                    onEvent(
                                        ReviewDetailsState.Event.VoteSelected(
                                            if (reactions.vote ==
                                                ReviewVote.DISLIKE
                                            ) {
                                                ReviewVote.NONE
                                            } else {
                                                ReviewVote.DISLIKE
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    if (details.review.commentable) {
                        item {
                            ReviewActionButton(
                                label = stringResource(
                                    Res.string.review_comments,
                                    details.commentsCount.toCompactCount(),
                                ),
                                onClick = { onEvent(ReviewDetailsState.Event.CommentsSelected) },
                            )
                        }
                    }
                }
            }
        }
    }
}
