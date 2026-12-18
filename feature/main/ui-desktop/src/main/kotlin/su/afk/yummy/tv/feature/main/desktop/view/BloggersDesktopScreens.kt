package su.afk.yummy.tv.feature.main.desktop.view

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoVote
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsState
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListState
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_details_load_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_details_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_open_page
import su.afk.yummy.tv.feature.bloggers.resources.blogger_subscribe
import su.afk.yummy.tv.feature.bloggers.resources.blogger_subscribers
import su.afk.yummy.tv.feature.bloggers.resources.blogger_unsubscribe
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_about
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_comments
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_details_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_load_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_like
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_dislike
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_reactions_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_spoiler
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_views
import su.afk.yummy.tv.feature.bloggers.resources.blogger_video_watch
import su.afk.yummy.tv.feature.bloggers.resources.blogger_filters_reset
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_section
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all_bloggers
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_anime_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_count
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_empty
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_new
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_old
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_top
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_title

@Composable
fun BloggerVideosListDesktopScreen(
    state: BloggerVideosListState.State,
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

@Composable
fun BloggerDetailsDesktopScreen(
    state: BloggerDetailsState.State,
    effect: Flow<BloggerDetailsState.Effect>,
    onEvent: (BloggerDetailsState.Event) -> Unit,
) {
    val blogger = state.blogger
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { if (it is BloggerDetailsState.Effect.ShowToast) notice = it.message }
    }
    BaseDesktopScreen(
        isLoading = state.loading && blogger == null,
        isEmpty = !state.loading && blogger == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.blogger_details_load_error) else null,
        onRetry = { onEvent(BloggerDetailsState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.blogger_videos_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { onEvent(BloggerDetailsState.Event.BackSelected) }, modifier = Modifier.testTag("bloggerDetailsBack")) { Text(stringResource(DesktopRes.string.desktop_back)) }
                    Text(blogger?.nickname ?: stringResource(Res.string.blogger_details_title), style = MaterialTheme.typography.headlineSmall)
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
    ) {
        blogger?.let { data ->
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.blogger_subscribers, data.subscribers), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(Res.string.blogger_videos_count, data.videosCount), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { onEvent(BloggerDetailsState.Event.SubscribeSelected) }, enabled = !state.subscribing, modifier = Modifier.testTag("bloggerSubscribe")) {
                    Text(stringResource(if (data.isSubscribed) Res.string.blogger_unsubscribe else Res.string.blogger_subscribe))
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text(stringResource(Res.string.blogger_videos_section), style = MaterialTheme.typography.titleLarge) }
                    items(state.videos, key = { it.id }) { video ->
                        Column(Modifier.fillMaxWidth().clickable { onEvent(BloggerDetailsState.Event.VideoSelected(video.id)) }.testTag("bloggerDetailsVideo_${video.id}").padding(12.dp)) {
                            Text(video.title, style = MaterialTheme.typography.titleMedium)
                            Text(video.description, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BloggerVideoDetailsDesktopScreen(
    state: su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.State,
    effect: Flow<su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Effect>,
    onEvent: (su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect, uriHandler) {
        effect.collect { event ->
            when (event) {
                is su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Effect.OpenVideo -> runCatching { uriHandler.openUri(event.url) }
                is su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Effect.ShowToast -> notice = event.message
            }
        }
    }
    val video = state.video
    BaseDesktopScreen(
        isLoading = state.loading && video == null,
        isEmpty = !state.loading && video == null && state.error == null,
        error = if (state.error != null) stringResource(Res.string.blogger_video_load_error) else null,
        onRetry = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.RetrySelected) },
        emptyContent = { Text(stringResource(Res.string.blogger_videos_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.BackSelected) }, modifier = Modifier.testTag("bloggerVideoBack")) { Text(stringResource(DesktopRes.string.desktop_back)) }
                    Text(stringResource(Res.string.blogger_video_details_title), style = MaterialTheme.typography.headlineSmall)
                }
                notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
    ) {
        video?.let { data ->
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    data.previewUrl?.let { AsyncImage(model = it, contentDescription = data.title, modifier = Modifier.fillMaxWidth().size(400.dp).clickable { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.WatchSelected) }) }
                    Text(data.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Text("${data.creator.nickname} · ${data.category.title}", style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(Res.string.blogger_video_views, data.views.toString()), style = MaterialTheme.typography.bodySmall)
                    if (data.hasSpoiler) Text(stringResource(Res.string.blogger_video_spoiler), color = MaterialTheme.colorScheme.error)
                    notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.WatchSelected) }, modifier = Modifier.testTag("watchBloggerVideo")) {
                        Text(stringResource(Res.string.blogger_video_watch))
                    }
                    OutlinedButton(onClick = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.BloggerSelected) }, modifier = Modifier.testTag("openBlogger")) {
                        Text(stringResource(Res.string.blogger_open_page))
                    }
                }
                item {
                    Text(stringResource(Res.string.blogger_video_about), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(data.description)
                }
                item {
                    Text(stringResource(Res.string.blogger_video_reactions_title), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.VoteSelected(BloggerVideoVote.LIKE)) }, enabled = !state.voting, modifier = Modifier.testTag("bloggerVideoLike")) { Text("${stringResource(Res.string.blogger_video_like)} · ${data.reaction.likes}") }
                        OutlinedButton(onClick = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.VoteSelected(BloggerVideoVote.DISLIKE)) }, enabled = !state.voting, modifier = Modifier.testTag("bloggerVideoDislike")) { Text("${stringResource(Res.string.blogger_video_dislike)} · ${data.reaction.dislikes}") }
                    }
                }
                item {
                    Button(onClick = { onEvent(su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsState.Event.CommentsSelected) }, modifier = Modifier.testTag("bloggerVideoComments")) {
                        Text(stringResource(Res.string.blogger_video_comments, data.commentsCount.toString()))
                    }
                }
            }
        }
    }
}
