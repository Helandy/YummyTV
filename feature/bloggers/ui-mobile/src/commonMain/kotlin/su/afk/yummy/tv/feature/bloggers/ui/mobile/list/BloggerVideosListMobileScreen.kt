package su.afk.yummy.tv.feature.bloggers.ui.mobile.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.MobileSwipeableTabsPager
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.rememberMobileSwipeableTabsState
import su.afk.yummy.tv.core.designsystem.platform.PlatformBackHandler
import su.afk.yummy.tv.domain.bloggers.model.BloggerVideoSort
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListState
import su.afk.yummy.tv.feature.bloggers.resources.Res
import su.afk.yummy.tv.feature.bloggers.resources.blogger_filters
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_anime_title
import su.afk.yummy.tv.feature.bloggers.resources.blogger_videos_title
import su.afk.yummy.tv.feature.bloggers.ui.mobile.view.BloggerVideosFilters
import su.afk.yummy.tv.feature.bloggers.ui.mobile.view.BloggerVideosPagedList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloggerVideosListMobileScreen(
    state: BloggerVideosListState.State,
    effect: Flow<BloggerVideosListState.Effect>,
    onEvent: (BloggerVideosListState.Event) -> Unit,
) {
    val videos = state.videos.collectAsLazyPagingItems()
    val sorts = BloggerVideoSort.entries
    val tabsState = rememberMobileSwipeableTabsState(
        selectedPage = sorts.indexOf(state.sort).coerceAtLeast(0),
        pageCount = sorts.size,
        onPageSelected = { page ->
            sorts.getOrNull(page)?.let { onEvent(BloggerVideosListState.Event.SortSelected(it)) }
        },
    )
    var showFilters by remember { mutableStateOf(false) }
    val activeFiltersCount = listOf(
        state.categories.any { it.id == state.selectedCategory },
        state.bloggers.any { it.id == state.selectedBloggerId },
    ).count { it }
    PlatformBackHandler { onEvent(BloggerVideosListState.Event.BackSelected) }
    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(
                    if (state.animeId ==
                        null
                    ) {
                        Res.string.blogger_videos_title
                    } else {
                        Res.string.blogger_videos_anime_title
                    },
                ),
                onBack = { onEvent(BloggerVideosListState.Event.BackSelected) },
                actions = {
                    if (state.animeId == null) {
                        IconButton(onClick = { showFilters = true }) {
                            BadgedBox(
                                badge = { if (activeFiltersCount > 0) Badge { Text(activeFiltersCount.toString()) } },
                            ) {
                                Icon(
                                    Icons.Default.FilterList,
                                    contentDescription = stringResource(Res.string.blogger_filters),
                                )
                            }
                        }
                    }
                },
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            if (state.animeId == null) {
                BloggerVideosFilters(
                    state = state,
                    onCategorySelected = {
                        onEvent(BloggerVideosListState.Event.CategorySelected(it))
                    },
                    onBloggerSelected = {
                        onEvent(BloggerVideosListState.Event.BloggerSelected(it))
                    },
                    onSortSelected = { sort ->
                        tabsState.selectPage(sorts.indexOf(sort))
                    },
                    onOpenBlogger = {
                        onEvent(BloggerVideosListState.Event.BloggerDetailsSelected(it))
                    },
                    onReset = {
                        onEvent(BloggerVideosListState.Event.FiltersReset)
                    },
                    showFilters = showFilters,
                    onFiltersDismiss = { showFilters = false },
                    sortTransition = tabsState::tabTransition,
                )
                MobileSwipeableTabsPager(
                    state = tabsState,
                    modifier = Modifier.weight(1f),
                    key = { page -> sorts[page].name },
                ) { _ ->
                    BloggerVideosPagedList(videos, onEvent)
                }
            } else {
                BloggerVideosPagedList(videos, onEvent)
            }
        }
    }
}
