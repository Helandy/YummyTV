package su.afk.yummy.tv.feature.posts.ui.desktop.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.posts.model.PostSort
import su.afk.yummy.tv.feature.posts.list.PostsListState
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_all
import su.afk.yummy.tv.feature.posts.resources.posts_best
import su.afk.yummy.tv.feature.posts.resources.posts_empty
import su.afk.yummy.tv.feature.posts.resources.posts_error
import su.afk.yummy.tv.feature.posts.resources.posts_new
import su.afk.yummy.tv.feature.posts.resources.posts_old
import su.afk.yummy.tv.feature.posts.resources.posts_title

@Composable
fun PostsDesktopScreen(
    state: PostsListState.State,
    effect: Flow<PostsListState.Effect>,
    onEvent: (PostsListState.Event) -> Unit,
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
                    TextButton(onClick = { onEvent(PostsListState.Event.BackSelected) }, modifier = Modifier.testTag("postsBack")) { Text(stringResource(DesktopRes.string.desktop_back)) }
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
