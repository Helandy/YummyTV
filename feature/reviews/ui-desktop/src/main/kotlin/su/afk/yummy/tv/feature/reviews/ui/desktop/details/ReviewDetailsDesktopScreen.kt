package su.afk.yummy.tv.feature.reviews.ui.desktop.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.utils.toDesktopArticle
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.domain.reviews.model.ReviewVote
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsState
import su.afk.yummy.tv.feature.reviews.resources.Res
import su.afk.yummy.tv.feature.reviews.resources.review_anime_label
import su.afk.yummy.tv.feature.reviews.resources.review_anime_open
import su.afk.yummy.tv.feature.reviews.resources.review_comments
import su.afk.yummy.tv.feature.reviews.resources.review_delete_action
import su.afk.yummy.tv.feature.reviews.resources.review_delete_confirm
import su.afk.yummy.tv.feature.reviews.resources.review_details_title
import su.afk.yummy.tv.feature.reviews.resources.review_dislike
import su.afk.yummy.tv.feature.reviews.resources.review_like
import su.afk.yummy.tv.feature.reviews.resources.review_rating_title
import su.afk.yummy.tv.feature.reviews.resources.review_reactions_title
import su.afk.yummy.tv.feature.reviews.resources.review_status_approved
import su.afk.yummy.tv.feature.reviews.resources.review_status_declined
import su.afk.yummy.tv.feature.reviews.resources.review_status_waiting
import su.afk.yummy.tv.feature.reviews.resources.review_views
import su.afk.yummy.tv.feature.reviews.resources.reviews_empty
import su.afk.yummy.tv.feature.reviews.resources.reviews_error
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun ReviewDetailsDesktopScreen(
    state: ReviewDetailsState.State,
    effect: Flow<ReviewDetailsState.Effect>,
    onEvent: (ReviewDetailsState.Event) -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { event ->
            if (event is ReviewDetailsState.Effect.ShowToast) notice = event.message.effectText()
        }
    }

    BaseDesktopScreen(
        isLoading = state.loading,
        isEmpty = !state.loading && state.details == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.reviews_error) else null,
        onRetry = { onEvent(ReviewDetailsState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.reviews_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = {
                        onEvent(ReviewDetailsState.Event.BackSelected)
                    }, modifier = Modifier.testTag("reviewDetailsBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(
                        stringResource(Res.string.review_details_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
    ) {
        state.details?.let { data ->
            val review = data.review
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        TextButton(
                            onClick = { onEvent(ReviewDetailsState.Event.AuthorSelected(review.author.id)) },
                            modifier = Modifier.testTag("reviewAuthor").padding(vertical = 2.dp),
                        ) {
                            Text(
                                review.author.nickname,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            stringResource(Res.string.review_views, review.views.toString()),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        val status = when (review.status) {
                            su.afk.yummy.tv.domain.reviews.model.ReviewStatus.APPROVED ->
                                Res.string.review_status_approved
                            su.afk.yummy.tv.domain.reviews.model.ReviewStatus.WAITING ->
                                Res.string.review_status_waiting
                            su.afk.yummy.tv.domain.reviews.model.ReviewStatus.DECLINED ->
                                Res.string.review_status_declined
                        }
                        Text(
                            stringResource(status),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(Res.string.review_anime_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(data.animeTitle.ifBlank { review.animeTitle }, style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = {
                            onEvent(ReviewDetailsState.Event.AnimeSelected(review.animeId))
                        }, modifier = Modifier.testTag("reviewOpenAnime")) {
                            Text(stringResource(Res.string.review_anime_open))
                        }
                    }
                }
                review.rating?.let { rating ->
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                stringResource(Res.string.review_rating_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            rating.average?.let { Text("$it / 10", style = MaterialTheme.typography.headlineSmall) }
                            rating.categories.forEach { category -> Text("${category.name}: ${category.score}") }
                        }
                    }
                }
                review.checkComment?.takeIf { it.isNotBlank() }?.let { warning ->
                    item {
                        Text(
                            warning,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                        )
                    }
                }
                item {
                    val readableText = remember(review.html) { review.html.toDesktopArticle() }
                    Text(
                        readableText,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("reviewBody"),
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(Res.string.review_reactions_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                onEvent(ReviewDetailsState.Event.VoteSelected(ReviewVote.LIKE))
                            }, modifier = Modifier.testTag("reviewLike")) {
                                Text("${stringResource(Res.string.review_like)} · ${review.reactions.likes}")
                            }
                            OutlinedButton(onClick = {
                                onEvent(ReviewDetailsState.Event.VoteSelected(ReviewVote.DISLIKE))
                            }, modifier = Modifier.testTag("reviewDislike")) {
                                Text("${stringResource(Res.string.review_dislike)} · ${review.reactions.dislikes}")
                            }
                        }
                    }
                }
                if (review.commentable) {
                    item {
                        OutlinedButton(
                            onClick = { onEvent(ReviewDetailsState.Event.CommentsSelected) },
                            modifier = Modifier.testTag("reviewComments"),
                        ) {
                            Text(stringResource(Res.string.review_comments, data.commentsCount.toString()))
                        }
                    }
                }
                if (state.isOwner) {
                    item {
                        OutlinedButton(onClick = {
                            confirmDelete = true
                        }, enabled = !state.deleting, modifier = Modifier.testTag("deleteReview")) {
                            Text(stringResource(Res.string.review_delete_action))
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!state.deleting) confirmDelete = false },
            title = { Text(stringResource(Res.string.review_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onEvent(ReviewDetailsState.Event.DeleteConfirmed)
                }, enabled = !state.deleting) {
                    Text(stringResource(Res.string.review_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }, enabled = !state.deleting) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
            },
        )
    }
}
