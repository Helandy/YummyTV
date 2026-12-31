package su.afk.yummy.tv.feature.bloggers.ui.desktop.list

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
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopVideoCard
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListState
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_filters_reset
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all_bloggers
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_anime_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_empty
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_new
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_old
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_sort_top
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_title
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun BloggerVideosListDesktopScreen(
    state: BloggerVideosListState.State,
    effect: Flow<BloggerVideosListState.Effect>,
    onEvent: (BloggerVideosListState.Event) -> Unit,
) {
    val videos = state.videos.collectAsLazyPagingItems()
    val gridState = rememberLazyGridState()

    BaseDesktopScreen(
        isLoading = videos.loadState.refresh is LoadState.Loading && videos.itemCount == 0,
        isEmpty =
        videos.loadState.refresh !is LoadState.Loading && videos.itemCount == 0 &&
            videos.loadState.refresh !is LoadState.Error,
        error = if (videos.loadState.refresh is LoadState.Error &&
            videos.itemCount == 0
        ) {
            stringResource(Res.string.blogger_videos_error)
        } else {
            null
        },
        onRetry = videos::retry,
        emptyContent = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.blogger_videos_empty),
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
                    DesktopSquareIconButton(
                        icon = DesktopIcons.Back,
                        contentDescription = stringResource(DesktopRes.string.desktop_back),
                        onClick = { onEvent(BloggerVideosListState.Event.BackSelected) },
                        size = 42.dp,
                        modifier = Modifier.testTag("bloggerVideosBack"),
                    )
                    Text(
                        text = stringResource(
                            if (state.animeId ==
                                null
                            ) {
                                Res.string.blogger_videos_title
                            } else {
                                Res.string.blogger_videos_anime_title
                            },
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BloggerVideoSort.entries.forEach { sort ->
                        val label = when (sort) {
                            BloggerVideoSort.NEW -> stringResource(Res.string.blogger_videos_sort_new)
                            BloggerVideoSort.TOP -> stringResource(Res.string.blogger_videos_sort_top)
                            BloggerVideoSort.OLD -> stringResource(Res.string.blogger_videos_sort_old)
                        }
                        DesktopFilterPill(
                            text = label,
                            selected = state.sort == sort,
                            onClick = { onEvent(BloggerVideosListState.Event.SortSelected(sort)) },
                        )
                    }
                }
            }
            if (state.animeId == null && (state.categories.isNotEmpty() || state.bloggers.isNotEmpty())) {
                if (state.categories.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DesktopFilterPill(
                            text = stringResource(Res.string.blogger_videos_all),
                            selected = state.selectedCategory == "all",
                            onClick = { onEvent(BloggerVideosListState.Event.CategorySelected("all")) },
                        )
                        state.categories.forEach { category ->
                            DesktopFilterPill(
                                text = category.title,
                                selected = state.selectedCategory == category.id,
                                onClick = { onEvent(BloggerVideosListState.Event.CategorySelected(category.id)) },
                            )
                        }
                    }
                }
                if (state.bloggers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DesktopFilterPill(
                            text = stringResource(Res.string.blogger_videos_all_bloggers),
                            selected = state.selectedBloggerId == null,
                            onClick = { onEvent(BloggerVideosListState.Event.BloggerSelected(null)) },
                        )
                        state.bloggers.forEach { blogger ->
                            DesktopFilterPill(
                                text = blogger.nickname,
                                selected = state.selectedBloggerId == blogger.id,
                                onClick = { onEvent(BloggerVideosListState.Event.BloggerSelected(blogger.id)) },
                            )
                        }
                        if (state.selectedCategory != "all" || state.selectedBloggerId != null) {
                            TextButton(onClick = { onEvent(BloggerVideosListState.Event.FiltersReset) }) {
                                Text(
                                    stringResource(Res.string.blogger_filters_reset),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(300.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(
                    count = videos.itemCount,
                    key = { index -> videos.peek(index)?.id ?: "video_$index" },
                ) { index ->
                    val video = videos[index] ?: return@items
                    DesktopVideoCard(
                        title = video.title,
                        previewUrl = video.previewUrl,
                        creatorName = video.creator.nickname,
                        categoryTitle = video.category.title,
                        viewsCount = video.views,
                        onClick = { onEvent(BloggerVideosListState.Event.VideoSelected(video.id)) },
                        modifier = Modifier.testTag("bloggerVideo_${video.id}"),
                    )
                }
                if (videos.loadState.append is LoadState.Loading) {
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
                if (videos.loadState.append is LoadState.Error) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(
                                onClick = videos::retry,
                                modifier = Modifier.testTag("retryBloggerVideos"),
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
