package su.afk.yummy.tv.feature.posts.ui.desktop.list

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.CircularProgressIndicator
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
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPostCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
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
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun PostsDesktopScreen(
    state: PostsListState.State,
    effect: Flow<PostsListState.Effect>,
    onEvent: (PostsListState.Event) -> Unit,
    canGoBack: Boolean = false,
) {
    val posts = state.posts.collectAsLazyPagingItems()
    val gridState = rememberLazyGridState()

    BaseDesktopScreen(
        isLoading = posts.loadState.refresh is LoadState.Loading && posts.itemCount == 0,
        isEmpty =
        posts.loadState.refresh !is LoadState.Loading && posts.itemCount == 0 &&
            posts.loadState.refresh !is LoadState.Error,
        error = if (posts.loadState.refresh is LoadState.Error &&
            posts.itemCount == 0
        ) {
            stringResource(Res.string.posts_error)
        } else {
            null
        },
        onRetry = posts::retry,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (canGoBack) {
                        DesktopSquareIconButton(
                            icon = DesktopIcons.Back,
                            contentDescription = stringResource(DesktopRes.string.desktop_back),
                            onClick = { onEvent(PostsListState.Event.BackSelected) },
                            size = 42.dp,
                            modifier = Modifier.testTag("postsBack"),
                        )
                    }
                    Text(
                        text = stringResource(Res.string.posts_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sortLabels = mapOf(
                        PostSort.NEW to stringResource(Res.string.posts_new),
                        PostSort.BEST to stringResource(Res.string.posts_best),
                        PostSort.OLD to stringResource(Res.string.posts_old),
                    )
                    PostSort.entries.forEach { sort ->
                        DesktopFilterPill(
                            text = sortLabels.getValue(sort),
                            selected = sort == state.sort,
                            onClick = { onEvent(PostsListState.Event.SortSelected(sort)) },
                        )
                    }
                }
            }
            if (state.categories.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DesktopFilterPill(
                        text = stringResource(Res.string.posts_all),
                        selected = state.selectedCategory == null,
                        onClick = { onEvent(PostsListState.Event.CategorySelected(null)) },
                    )
                    state.categories.forEach { category ->
                        DesktopFilterPill(
                            text = category.title,
                            selected = state.selectedCategory == category.uri,
                            onClick = { onEvent(PostsListState.Event.CategorySelected(category.uri)) },
                        )
                    }
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(320.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(
                    count = posts.itemCount,
                    key = { index -> posts.peek(index)?.id ?: "post_$index" },
                ) { index ->
                    val post = posts[index] ?: return@items
                    DesktopPostCard(
                        title = post.title,
                        previewImageUrl = post.previewImageUrl,
                        categoryTitle = post.category.title,
                        authorName = post.author.nickname,
                        contentPreview = post.contentPreview,
                        onClick = { onEvent(PostsListState.Event.PostSelected(post.id)) },
                        modifier = Modifier.testTag("post_${post.id}"),
                    )
                }
                if (posts.loadState.append is LoadState.Loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
                if (posts.loadState.append is LoadState.Error) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(
                                onClick = posts::retry,
                                modifier = Modifier.testTag("retryPostsPage"),
                            ) {
                                Text(stringResource(DesktopRes.string.desktop_retry))
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(gridState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
