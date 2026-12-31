package su.afk.yummy.tv.feature.posts.ui.desktop.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.utils.toDesktopArticle
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.domain.posts.model.PostVote
import su.afk.yummy.tv.feature.posts.details.PostDetailsState
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_comments
import su.afk.yummy.tv.feature.posts.resources.posts_dislike
import su.afk.yummy.tv.feature.posts.resources.posts_empty
import su.afk.yummy.tv.feature.posts.resources.posts_like
import su.afk.yummy.tv.feature.posts.resources.posts_load_error
import su.afk.yummy.tv.feature.posts.resources.posts_open_image
import su.afk.yummy.tv.feature.posts.resources.posts_publication
import su.afk.yummy.tv.feature.posts.resources.posts_reactions_title
import su.afk.yummy.tv.feature.posts.resources.posts_related_anime
import su.afk.yummy.tv.feature.posts.resources.posts_views
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostDetailsDesktopScreen(
    state: PostDetailsState.State,
    effect: Flow<PostDetailsState.Effect>,
    onEvent: (PostDetailsState.Event) -> Unit,
) {
    var notice by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(effect) {
        effect.collect { if (it is PostDetailsState.Effect.ShowToast) notice = it.message.effectText() }
    }
    BaseDesktopScreen(
        isLoading = state.loading,
        isEmpty = !state.loading && state.details == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.posts_load_error) else null,
        onRetry = { onEvent(PostDetailsState.Event.RetrySelected) },
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.posts_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = { onEvent(PostDetailsState.Event.BackSelected) },
                        modifier = Modifier.testTag("postDetailsBack"),
                    ) {
                        Icon(DesktopIcons.Back, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(stringResource(DesktopRes.string.desktop_back), modifier = Modifier.padding(start = 6.dp))
                    }
                    Text(
                        text = stringResource(Res.string.posts_publication),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
    ) {
        state.details?.let { post ->
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        Column(
                            modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = post.category.title,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                TextButton(
                                    onClick = { onEvent(PostDetailsState.Event.AuthorSelected(post.author.id)) },
                                    modifier = Modifier.testTag("postAuthor"),
                                ) {
                                    Text(post.author.nickname)
                                }
                                Text(
                                    text = stringResource(Res.string.posts_views, post.views.toString()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    post.previewImageUrl?.let { image ->
                        item {
                            Column(
                                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AsyncImage(
                                    model = image,
                                    contentDescription = post.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 440.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable { onEvent(PostDetailsState.Event.ImageSelected(image)) }
                                        .testTag("postPreviewImage"),
                                )
                                TextButton(onClick = { onEvent(PostDetailsState.Event.ImageSelected(image)) }) {
                                    Text(stringResource(Res.string.posts_open_image))
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = remember(post.contentHtml) { post.contentHtml.toDesktopArticle() },
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(20.dp).testTag("postBody"),
                            )
                        }
                    }

                    if (post.relatedAnime.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.posts_related_anime),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    post.relatedAnime.forEach { anime ->
                                        OutlinedButton(onClick = {
                                            onEvent(PostDetailsState.Event.AnimeSelected(anime.id))
                                        }) {
                                            Text(anime.title)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val reaction = post.reaction
                                    Text(
                                        text = stringResource(Res.string.posts_reactions_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedButton(
                                        onClick = { onEvent(PostDetailsState.Event.VoteSelected(PostVote.LIKE)) },
                                        enabled = !state.voting,
                                        modifier = Modifier.testTag("postLike"),
                                    ) {
                                        Text("${stringResource(Res.string.posts_like)} · ${reaction.likes}")
                                    }
                                    OutlinedButton(
                                        onClick = { onEvent(PostDetailsState.Event.VoteSelected(PostVote.DISLIKE)) },
                                        enabled = !state.voting,
                                        modifier = Modifier.testTag("postDislike"),
                                    ) {
                                        Text("${stringResource(Res.string.posts_dislike)} · ${reaction.dislikes}")
                                    }
                                }
                                Button(
                                    onClick = { onEvent(PostDetailsState.Event.CommentsSelected) },
                                    modifier = Modifier.testTag("postComments"),
                                ) {
                                    Text(stringResource(Res.string.posts_comments, post.comments.toString()))
                                }
                            }
                        }
                    }
                }
                VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(listState),
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                )
            }
        }
    }
}
