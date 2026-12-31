package su.afk.yummy.tv.feature.bloggers.ui.tv.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.ErrorBanner
import su.afk.yummy.tv.core.designsystem.dimensions.TvCardSpacing
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingFooter
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListState
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_open_page
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_all_bloggers
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_anime_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_empty
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_error
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_title
import su.afk.yummy.tv.feature.bloggers.ui.tv.view.BloggerVideoTvCard
import su.afk.yummy.tv.feature.bloggers.utils.labelRes

private const val ALL_CATEGORY_ID = "all"

@Composable
fun BloggerVideosListTvScreen(
    state: BloggerVideosListState.State,
    effect: Flow<BloggerVideosListState.Effect>,
    onEvent: (BloggerVideosListState.Event) -> Unit,
) {
    BackHandler { onEvent(BloggerVideosListState.Event.BackSelected) }
    val videos = state.videos.collectAsLazyPagingItems()
    Column(
        Modifier
            .fillMaxSize()
            .padding(
                horizontal = TvScreenPadding.Horizontal,
                vertical = TvScreenPadding.Vertical,
            ),
        verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical),
    ) {
        Text(
            stringResource(
                if (state.animeId ==
                    null
                ) {
                    Res.string.blogger_videos_title
                } else {
                    Res.string.blogger_videos_anime_title
                },
            ),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (state.animeId == null) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
            ) {
                FilterChip(
                    state.selectedCategory == ALL_CATEGORY_ID,
                    { onEvent(BloggerVideosListState.Event.CategorySelected(ALL_CATEGORY_ID)) },
                    { Text(stringResource(Res.string.blogger_videos_all)) },
                )
                state.categories.forEach { category ->
                    FilterChip(
                        state.selectedCategory == category.id,
                        { onEvent(BloggerVideosListState.Event.CategorySelected(category.id)) },
                        { Text(category.title) },
                    )
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
            ) {
                BloggerVideoSort.entries.forEach { sort ->
                    FilterChip(
                        state.sort == sort,
                        { onEvent(BloggerVideosListState.Event.SortSelected(sort)) },
                        { Text(stringResource(sort.labelRes())) },
                    )
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(TvCardSpacing.Horizontal),
            ) {
                FilterChip(
                    state.selectedBloggerId == null,
                    { onEvent(BloggerVideosListState.Event.BloggerSelected(null)) },
                    { Text(stringResource(Res.string.blogger_videos_all_bloggers)) },
                )
                state.bloggers.forEach { blogger ->
                    FilterChip(
                        state.selectedBloggerId == blogger.id,
                        { onEvent(BloggerVideosListState.Event.BloggerSelected(blogger.id)) },
                        { Text(blogger.nickname) },
                    )
                }
                state.selectedBloggerId?.let { bloggerId ->
                    FilterChip(
                        false,
                        { onEvent(BloggerVideosListState.Event.BloggerDetailsSelected(bloggerId)) },
                        { Text(stringResource(Res.string.blogger_open_page)) },
                    )
                }
            }
        }
        val refresh = videos.loadState.refresh
        when {
            refresh is LoadState.Loading -> TvLoadingScreen(Modifier.weight(1f))

            refresh is LoadState.Error -> Box(
                Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                TvStateMessage(
                    title = stringResource(Res.string.blogger_videos_error),
                    icon = Icons.Filled.Warning,
                    onRetry = videos::retry,
                )
            }

            videos.itemCount == 0 -> Box(
                Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                TvStateMessage(
                    title = stringResource(Res.string.blogger_videos_empty),
                    icon = Icons.Filled.OndemandVideo,
                )
            }

            else -> {
                val firstCardFocus = remember { FocusRequester() }
                LaunchedEffect(Unit) { runCatching { firstCardFocus.requestFocus() } }
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = TvCardSpacing.Vertical,
                        bottom = TvScreenPadding.Vertical,
                    ),
                    verticalArrangement = Arrangement.spacedBy(TvCardSpacing.Vertical),
                    modifier = Modifier
                        .weight(1f)
                        .tvFocusRestorer(fallback = firstCardFocus),
                ) {
                    items(
                        videos.itemCount,
                        key = { index -> lazyKey("bloggervideo", videos[index]?.id, index) },
                    ) { index ->
                        videos[index]?.let { video ->
                            BloggerVideoTvCard(
                                video,
                                { onEvent(BloggerVideosListState.Event.VideoSelected(video.id)) },
                                modifier = if (index == 0) {
                                    Modifier.focusRequester(firstCardFocus)
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                    when (videos.loadState.append) {
                        is LoadState.Loading -> item { TvLoadingFooter() }

                        is LoadState.Error -> item {
                            ErrorBanner(
                                tv = true,
                                message = stringResource(Res.string.blogger_videos_error),
                                onRetry = videos::retry,
                            )
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}
