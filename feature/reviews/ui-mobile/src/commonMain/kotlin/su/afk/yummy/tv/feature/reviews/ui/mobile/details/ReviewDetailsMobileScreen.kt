package su.afk.yummy.tv.feature.reviews.ui.mobile.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.isInListDetailPane
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileStateContent
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.ui.resources.common_delete
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsState
import su.afk.yummy.tv.feature.reviews.ui.mobile.utils.displayCompactReviewCount
import su.afk.yummy.tv.feature.reviews.ui.mobile.view.ReviewAnimeCard
import su.afk.yummy.tv.feature.reviews.ui.mobile.view.ReviewDetailsHeader
import su.afk.yummy.tv.feature.reviews.ui.mobile.view.ReviewMobileRemoteImage
import su.afk.yummy.tv.feature.reviews.ui.mobile.view.ReviewMobileRichParagraph
import su.afk.yummy.tv.feature.reviews.ui.mobile.view.ReviewRatingCard
import su.afk.yummy.tv.feature.reviews.ui.mobile.view.ReviewReactionsCard
import su.afk.yummy.tv.feature.reviews.model.ReviewContentBlock
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.review_comments
import su.afk.yummy.tv.feature.reviews.resources.review_delete_confirm
import su.afk.yummy.tv.feature.reviews.resources.review_details_title
import su.afk.yummy.tv.feature.reviews.resources.reviews_empty
import su.afk.yummy.tv.feature.reviews.resources.reviews_error
import su.afk.yummy.tv.feature.reviews.utils.parseReviewBlocks

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewDetailsMobileScreen(
    state: ReviewDetailsState.State,
    effect: Flow<ReviewDetailsState.Effect>,
    onEvent: (ReviewDetailsState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    var confirmDelete by remember { mutableStateOf(false) }
    effect.collectAsEffect {
        if (it is ReviewDetailsState.Effect.ShowToast) {
            showToast(it.message.effectText())
        }
    }

    if (confirmDelete) {
        MobileAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.review_delete_confirm)) },
            confirmText = stringResource(DesignSystemRes.string.common_delete),
            onConfirm = {
                confirmDelete = false
                onEvent(ReviewDetailsState.Event.DeleteConfirmed)
            },
            dismissText = stringResource(DesignSystemRes.string.common_cancel),
            onDismiss = { confirmDelete = false },
        )
    }

    BaseScreen(
        contentModifier = Modifier.navigationBarsPadding(),
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.review_details_title),
                onBack = { onEvent(ReviewDetailsState.Event.BackSelected) }.takeUnless { isInListDetailPane() },
            )
        },
    ) {
        MobileStateContent(
            isLoading = state.loading,
            error = state.error?.let { stringResource(Res.string.reviews_error) },
            onRetry = { onEvent(ReviewDetailsState.Event.RetrySelected) },
            empty = state.details == null,
            emptyText = stringResource(Res.string.reviews_empty),
        ) {
            val details = requireNotNull(state.details)
            val review = details.review
            val blocks = remember(review.html) { parseReviewBlocks(review.html) }
            LazyColumn(
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 8.dp,
                    end = 16.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    ReviewDetailsHeader(
                        review = review,
                        onAuthorClick = {
                            onEvent(ReviewDetailsState.Event.AuthorSelected(review.author.id))
                        },
                    )
                }
                item {
                    ReviewAnimeCard(
                        title = details.animeTitle.ifBlank { review.animeTitle },
                        posterUrl = details.animePosterUrl ?: review.animePosterUrl,
                        onClick = {
                            onEvent(ReviewDetailsState.Event.AnimeSelected(review.animeId))
                        },
                    )
                }
                review.rating?.let { rating ->
                    item { ReviewRatingCard(rating) }
                }
                review.checkComment?.takeIf { it.isNotBlank() }?.let { comment ->
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.error,
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Text(comment, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
                items(blocks, key = { it.id }) { block ->
                    when (block) {
                        is ReviewContentBlock.Image -> ReviewMobileRemoteImage(block.url, block.alt)
                        is ReviewContentBlock.Paragraph -> ReviewMobileRichParagraph(block)
                    }
                }
                item {
                    ReviewReactionsCard(
                        reactions = review.reactions,
                        onVote = { onEvent(ReviewDetailsState.Event.VoteSelected(it)) },
                    )
                }
                if (review.commentable) {
                    item {
                        FilledTonalButton(
                            onClick = { onEvent(ReviewDetailsState.Event.CommentsSelected) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 13.dp),
                        ) {
                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null)
                            Text(
                                text = stringResource(
                                    Res.string.review_comments,
                                    details.commentsCount.displayCompactReviewCount(),
                                ),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
                if (state.isOwner) {
                    item {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            enabled = !state.deleting,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(DesignSystemRes.string.common_delete))
                        }
                    }
                }
            }
        }
    }
}
