package su.afk.yummy.tv.feature.community.ui.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPostCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopVideoCard
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopWideWindow
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_refresh
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.core.designsystem.desktop.desktop_community
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_posts
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.feature.community.CommunityState
import su.afk.yummy.tv.feature.community.CommunityState.Event
import su.afk.yummy.tv.feature.community.model.CommunitySection
import su.afk.yummy.tv.feature.community.resources.community_all
import su.afk.yummy.tv.feature.community.ui.desktop.utils.desktopIcon
import su.afk.yummy.tv.feature.community.ui.desktop.utils.desktopLabelRes
import su.afk.yummy.tv.feature.community.ui.desktop.utils.desktopTestTag
import su.afk.yummy.tv.feature.community.ui.desktop.view.CommunitySectionTile
import su.afk.yummy.tv.feature.community.resources.Res as CommunityRes

@Composable
fun CommunityDesktopScreen(
    state: CommunityState.State,
    onEvent: (Event) -> Unit,
) {
    val listState = rememberLazyListState()
    val wide = LocalDesktopWideWindow.current
    val tileColumns = if (wide) 4 else 2
    val cardColumns = if (wide) 3 else 2

    BaseDesktopScreen(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.desktop_community),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                DesktopSquareIconButton(
                    icon = DesktopIcons.Refresh,
                    contentDescription = stringResource(Res.string.community_refresh),
                    enabled = !state.isRefreshing,
                    onClick = { onEvent(Event.RefreshSelected) },
                    size = 44.dp,
                    modifier = Modifier.testTag("communityRefresh"),
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item(key = "sections") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CommunitySection.entries.chunked(tileColumns).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEach { section ->
                                    CommunitySectionTile(
                                        title = stringResource(section.desktopLabelRes()),
                                        icon = section.desktopIcon(),
                                        onClick = { onEvent(Event.SectionSelected(section)) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag(section.desktopTestTag()),
                                    )
                                }
                                repeat(tileColumns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                item(key = "news_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DesktopSectionHeader(
                            title = stringResource(Res.string.desktop_posts),
                            action = {
                                TextButton(
                                    onClick = { onEvent(Event.AllNewsSelected) },
                                    modifier = Modifier.testTag("communityPosts"),
                                ) {
                                    Text(stringResource(CommunityRes.string.community_all))
                                }
                            },
                        )
                        if (state.isNewsLoading && state.news.isEmpty()) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        if (state.newsError != null && state.news.isEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.desktop_error),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    TextButton(
                                        onClick = { onEvent(Event.NewsRetrySelected) },
                                        modifier = Modifier.testTag("communityRetryNews"),
                                    ) {
                                        Text(stringResource(Res.string.desktop_retry))
                                    }
                                }
                            }
                        }
                        state.news.chunked(cardColumns).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                row.forEach { post ->
                                    DesktopPostCard(
                                        title = post.title,
                                        previewImageUrl = post.previewImageUrl,
                                        categoryTitle = post.category.title,
                                        authorName = post.author.nickname,
                                        contentPreview = post.contentPreview,
                                        onClick = { onEvent(Event.NewsSelected(post.id)) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("communityPost_${post.id}"),
                                    )
                                }
                                repeat(cardColumns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                item(key = "videos_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DesktopSectionHeader(
                            title = stringResource(Res.string.desktop_blogger_videos),
                            action = {
                                TextButton(
                                    onClick = { onEvent(Event.AllVideosSelected) },
                                    modifier = Modifier.testTag("communityBloggerVideos"),
                                ) {
                                    Text(stringResource(CommunityRes.string.community_all))
                                }
                            },
                        )
                        if (state.isVideosLoading && state.videos.isEmpty()) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        if (state.videosError != null && state.videos.isEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.desktop_error),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    TextButton(
                                        onClick = { onEvent(Event.VideosRetrySelected) },
                                        modifier = Modifier.testTag("communityRetryVideos"),
                                    ) {
                                        Text(stringResource(Res.string.desktop_retry))
                                    }
                                }
                            }
                        }
                        state.videos.chunked(cardColumns).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                row.forEach { video ->
                                    DesktopVideoCard(
                                        title = video.title,
                                        previewUrl = video.previewUrl,
                                        creatorName = video.creator.nickname,
                                        categoryTitle = video.category.title,
                                        viewsCount = video.views,
                                        onClick = { onEvent(Event.VideoSelected(video.id)) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("communityVideo_${video.id}"),
                                    )
                                }
                                repeat(cardColumns - row.size) { Spacer(Modifier.weight(1f)) }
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
