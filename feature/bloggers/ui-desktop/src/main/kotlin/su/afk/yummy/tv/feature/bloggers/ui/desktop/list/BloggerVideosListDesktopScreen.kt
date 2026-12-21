package su.afk.yummy.tv.feature.bloggers.ui.desktop.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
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
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListState
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_filters_reset
import su.afk.yummy.tv.feature.bloggers.resources.blogger_open_page
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all_bloggers
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_anime_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_empty
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_new
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_old
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_top
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_title

@Composable
fun BloggerVideosListDesktopScreen(
    state: BloggerVideosListState.State,
    effect: Flow<BloggerVideosListState.Effect>,
    onEvent: (BloggerVideosListState.Event) -> Unit,
) {
    val videos = state.videos.collectAsLazyPagingItems()
    BaseDesktopScreen(
        isLoading = videos.loadState.refresh is LoadState.Loading && videos.itemCount == 0,
        isEmpty = videos.loadState.refresh !is LoadState.Loading && videos.itemCount == 0 && videos.loadState.refresh !is LoadState.Error,
        error = if (videos.loadState.refresh is LoadState.Error && videos.itemCount == 0) stringResource(Res.string.blogger_videos_error) else null,
        onRetry = videos::retry,
        emptyContent = { Text(stringResource(Res.string.blogger_videos_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(BloggerVideosListState.Event.BackSelected) }, modifier = Modifier.testTag("bloggerVideosBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(stringResource(if (state.animeId == null) Res.string.blogger_videos_title else Res.string.blogger_videos_anime_title), style = MaterialTheme.typography.headlineSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BloggerVideoSort.entries.forEach { sort ->
                        val label = when (sort) {
                            BloggerVideoSort.NEW -> stringResource(Res.string.blogger_videos_sort_new)
                            BloggerVideoSort.TOP -> stringResource(Res.string.blogger_videos_sort_top)
                            BloggerVideoSort.OLD -> stringResource(Res.string.blogger_videos_sort_old)
                        }
                        FilterChip(selected = state.sort == sort, onClick = { onEvent(BloggerVideosListState.Event.SortSelected(sort)) }, label = { Text(label) })
                    }
                }
            }
            if (state.animeId == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = state.selectedCategory == "all", onClick = { onEvent(BloggerVideosListState.Event.CategorySelected("all")) }, label = { Text(stringResource(Res.string.blogger_videos_all)) })
                    state.categories.forEach { category ->
                        FilterChip(selected = state.selectedCategory == category.id, onClick = { onEvent(BloggerVideosListState.Event.CategorySelected(category.id)) }, label = { Text(category.title) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = state.selectedBloggerId == null, onClick = { onEvent(BloggerVideosListState.Event.BloggerSelected(null)) }, label = { Text(stringResource(Res.string.blogger_videos_all_bloggers)) })
                    state.bloggers.forEach { blogger ->
                        FilterChip(selected = state.selectedBloggerId == blogger.id, onClick = { onEvent(BloggerVideosListState.Event.BloggerSelected(blogger.id)) }, label = { Text(blogger.nickname) })
                    }
                    TextButton(onClick = { onEvent(BloggerVideosListState.Event.FiltersReset) }) { Text(stringResource(Res.string.blogger_filters_reset)) }
                }
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(videos.itemCount) { index ->
                val video = videos[index] ?: return@items
                Row(
                    Modifier.fillMaxWidth().clickable { onEvent(BloggerVideosListState.Event.VideoSelected(video.id)) }
                        .testTag("bloggerVideo_${video.id}").padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    video.previewUrl?.let { AsyncImage(model = it, contentDescription = video.title, modifier = Modifier.size(150.dp, 86.dp)) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(video.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${video.creator.nickname} · ${video.category.title}", style = MaterialTheme.typography.bodySmall)
                        Text(video.description, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onEvent(BloggerVideosListState.Event.BloggerDetailsSelected(video.creator.id)) }) { Text(stringResource(Res.string.blogger_open_page)) }
                }
            }
            if (videos.loadState.append is LoadState.Loading) item { CircularProgressIndicator(modifier = Modifier.padding(16.dp).size(24.dp), strokeWidth = 2.dp) }
            if (videos.loadState.append is LoadState.Error) item {
                TextButton(onClick = videos::retry, modifier = Modifier.testTag("retryBloggerVideos")) { Text(stringResource(DesktopRes.string.desktop_retry)) }
            }
        }
    }
}
