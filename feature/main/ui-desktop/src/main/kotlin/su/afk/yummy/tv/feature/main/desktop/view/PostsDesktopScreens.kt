package su.afk.yummy.tv.feature.main.desktop.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.posts.model.PostSort
import su.afk.yummy.tv.domain.posts.model.PostVote
import su.afk.yummy.tv.feature.posts.details.PostDetailsState
import su.afk.yummy.tv.feature.posts.list.PostsListState
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_all
import su.afk.yummy.tv.feature.posts.resources.posts_best
import su.afk.yummy.tv.feature.posts.resources.posts_comments
import su.afk.yummy.tv.feature.posts.resources.posts_empty
import su.afk.yummy.tv.feature.posts.resources.posts_error
import su.afk.yummy.tv.feature.posts.resources.posts_new
import su.afk.yummy.tv.feature.posts.resources.posts_old
import su.afk.yummy.tv.feature.posts.resources.posts_publication
import su.afk.yummy.tv.feature.posts.resources.posts_like
import su.afk.yummy.tv.feature.posts.resources.posts_dislike
import su.afk.yummy.tv.feature.posts.resources.posts_open_image
import su.afk.yummy.tv.feature.posts.resources.posts_reactions_title
import su.afk.yummy.tv.feature.posts.resources.posts_related_anime
import su.afk.yummy.tv.feature.posts.resources.posts_title
import su.afk.yummy.tv.feature.posts.resources.posts_views
import su.afk.yummy.tv.feature.posts.resources.posts_load_error

@Composable
fun PostsListDesktopScreen(
    state: PostsListState.State,
    onEvent: (PostsListState.Event) -> Unit,
    onBack: () -> Unit,
) {
    val posts = state.posts.collectAsLazyPagingItems()
    BaseDesktopScreen(
        isLoading = posts.loadState.refresh is LoadState.Loading && posts.itemCount == 0,
        isEmpty = posts.loadState.refresh !is LoadState.Loading && posts.itemCount == 0 && posts.loadState.refresh !is LoadState.Error,
        error = if (posts.loadState.refresh is LoadState.Error && posts.itemCount == 0) stringResource(Res.string.posts_error) else null,
        onRetry = posts::retry,
        emptyContent = { Text(stringResource(Res.string.posts_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("postsBack")) { Text(stringResource(DesktopRes.string.desktop_back)) }
                    Text(stringResource(Res.string.posts_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sortLabels = mapOf(
                        PostSort.NEW to stringResource(Res.string.posts_new),
                        PostSort.BEST to stringResource(Res.string.posts_best),
                        PostSort.OLD to stringResource(Res.string.posts_old),
                    )
                    PostSort.entries.forEach { sort ->
                        FilterChip(selected = sort == state.sort, onClick = { onEvent(PostsListState.Event.SortSelected(sort)) }, label = { Text(sortLabels.getValue(sort)) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.selectedCategory == null, onClick = { onEvent(PostsListState.Event.CategorySelected(null)) }, label = { Text(stringResource(Res.string.posts_all)) })
                state.categories.forEach { category ->
                    FilterChip(selected = state.selectedCategory == category.uri, onClick = { onEvent(PostsListState.Event.CategorySelected(category.uri)) }, label = { Text(category.title) })
                }
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(posts.itemCount) { index ->
                val post = posts[index] ?: return@items
                Column(
                    Modifier.fillMaxWidth().clickable { onEvent(PostsListState.Event.PostSelected(post.id)) }
                        .testTag("post_${post.id}").padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(post.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("${post.category.title} · ${post.author.nickname}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (post.contentPreview.isNotBlank()) Text(post.contentPreview, maxLines = 3)
                }
            }
            if (posts.loadState.append is LoadState.Loading) item { Text("…", modifier = Modifier.padding(16.dp)) }
            if (posts.loadState.append is LoadState.Error) item {
                TextButton(onClick = posts::retry, modifier = Modifier.testTag("retryPostsPage")) { Text(stringResource(DesktopRes.string.desktop_retry)) }
            }
        }
    }
}

@Composable
fun PostDetailsDesktopScreen(
    state: PostDetailsState.State,
    effect: Flow<PostDetailsState.Effect>,
    onEvent: (PostDetailsState.Event) -> Unit,
) {
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { if (it is PostDetailsState.Effect.ShowToast) notice = it.message }
    }
    BaseDesktopScreen(
        isLoading = state.loading,
        isEmpty = !state.loading && state.details == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.posts_load_error) else null,
        onRetry = { onEvent(PostDetailsState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.posts_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(PostDetailsState.Event.BackSelected) }, modifier = Modifier.testTag("postDetailsBack")) { Text(stringResource(DesktopRes.string.desktop_back)) }
                    Text(stringResource(Res.string.posts_publication), style = MaterialTheme.typography.headlineSmall)
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
    ) {
        state.details?.let { post ->
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(post.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { onEvent(PostDetailsState.Event.AuthorSelected(post.author.id)) }, modifier = Modifier.testTag("postAuthor")) {
                            Text("${post.category.title} · ${post.author.nickname}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(stringResource(Res.string.posts_views, post.views.toString()), style = MaterialTheme.typography.bodySmall)
                    }
                }
                post.previewImageUrl?.let { image -> item {
                    AsyncImage(
                        model = image,
                        contentDescription = post.title,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).clickable {
                            onEvent(PostDetailsState.Event.ImageSelected(image))
                        }.testTag("postPreviewImage"),
                    )
                    TextButton(onClick = { onEvent(PostDetailsState.Event.ImageSelected(image)) }) {
                        Text(stringResource(Res.string.posts_open_image))
                    }
                } }
                item { Text(postHtmlToPlainText(post.contentHtml), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("postBody")) }
                if (post.relatedAnime.isNotEmpty()) item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(Res.string.posts_related_anime), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        post.relatedAnime.forEach { anime ->
                            TextButton(onClick = { onEvent(PostDetailsState.Event.AnimeSelected(anime.id)) }) { Text(anime.title) }
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Res.string.posts_reactions_title), style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val reaction = post.reaction
                            OutlinedButton(onClick = { onEvent(PostDetailsState.Event.VoteSelected(PostVote.LIKE)) }, enabled = !state.voting, modifier = Modifier.testTag("postLike")) {
                                Text("${stringResource(Res.string.posts_like)} · ${reaction.likes}")
                            }
                            OutlinedButton(onClick = { onEvent(PostDetailsState.Event.VoteSelected(PostVote.DISLIKE)) }, enabled = !state.voting, modifier = Modifier.testTag("postDislike")) {
                                Text("${stringResource(Res.string.posts_dislike)} · ${reaction.dislikes}")
                            }
                        }
                    }
                }
                item {
                    Button(onClick = { onEvent(PostDetailsState.Event.CommentsSelected) }, modifier = Modifier.testTag("postComments")) {
                        Text(stringResource(Res.string.posts_comments, post.comments.toString()))
                    }
                }
            }
        }
    }
}

private fun postHtmlToPlainText(html: String): String = html
    .replace(Regex("""(?is)<(script|style)[^>]*>.*?</\1>"""), "")
    .replace(Regex("""(?i)<br\s*/?>"""), "\n")
    .replace(Regex("""(?i)</(p|div|li|blockquote|h[1-6])\s*>"""), "\n\n")
    .replace(Regex("<[^>]*>"), "")
    .replace("&nbsp;", " ")
    .replace("&amp;", "&")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .trim()
