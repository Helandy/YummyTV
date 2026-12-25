package su.afk.yummy.tv.feature.community.ui.desktop

import su.afk.yummy.tv.feature.messages.resources.messages_title
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import su.afk.yummy.tv.feature.messages.resources.Res as MessagesRes
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.core.designsystem.desktop.desktop_community
import su.afk.yummy.tv.core.designsystem.desktop.desktop_posts

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.feature.community.CommunityState
import su.afk.yummy.tv.feature.community.CommunityState.Event
import su.afk.yummy.tv.feature.community.model.CommunitySection

@Composable
fun CommunityDesktopScreen(state: CommunityState.State, onEvent: (Event) -> Unit) {
    BaseDesktopScreen(
        topBar = { Text(stringResource(Res.string.desktop_community), style = MaterialTheme.typography.headlineMedium) },
    ) {
        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommunitySection.entries.forEach { section ->
                        val label = when (section) {
                            CommunitySection.ABOUT -> Res.string.site_pages_title
                            CommunitySection.REVIEWS -> Res.string.community_reviews
                            CommunitySection.CHAT -> MessagesRes.string.messages_title
                            CommunitySection.COLLECTIONS -> Res.string.desktop_collections
                            CommunitySection.USERS -> Res.string.action_users
                            CommunitySection.GLOSSARY -> Res.string.desktop_glossary_title
                            CommunitySection.FRIENDS -> Res.string.action_friends
                            CommunitySection.SCHEDULE -> Res.string.desktop_schedule
                        }
                        val tag = when (section) {
                            CommunitySection.CHAT -> "communityMessages"
                            CommunitySection.REVIEWS -> "communityReviews"
                            else -> "community_${section.name}"
                        }
                        Button(onClick = { onEvent(Event.SectionSelected(section)) }, modifier = Modifier.testTag(tag)) {
                            Text(stringResource(label))
                        }
                    }
                    TextButton(onClick = { onEvent(Event.RefreshSelected) }, enabled = !state.isRefreshing, modifier = Modifier.testTag("communityRefresh")) {
                        Text(stringResource(Res.string.community_refresh))
                    }
                }
            }
            item {
                Button(onClick = { onEvent(Event.AllNewsSelected) }, modifier = Modifier.testTag("communityPosts")) {
                    Text(stringResource(Res.string.desktop_posts))
                }
            }
            if (state.isNewsLoading) item { LinearProgressIndicator() }
            if (state.newsError != null) item {
                TextButton(onClick = { onEvent(Event.NewsRetrySelected) }, modifier = Modifier.testTag("communityRetryNews")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
            }
            items(state.news, key = { "post_${it.id}" }) { post ->
                TextButton(onClick = { onEvent(Event.NewsSelected(post.id)) }, modifier = Modifier.testTag("communityPost_${post.id}")) {
                    Column { Text(post.title, style = MaterialTheme.typography.titleMedium); Text(post.contentPreview, maxLines = 2) }
                }
            }
            item {
                Button(onClick = { onEvent(Event.AllVideosSelected) }, modifier = Modifier.testTag("communityBloggerVideos")) {
                    Text(stringResource(Res.string.desktop_blogger_videos))
                }
            }
            if (state.isVideosLoading) item { LinearProgressIndicator() }
            if (state.videosError != null) item {
                TextButton(onClick = { onEvent(Event.VideosRetrySelected) }, modifier = Modifier.testTag("communityRetryVideos")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
            }
            items(state.videos, key = { "video_${it.id}" }) { video ->
                TextButton(onClick = { onEvent(Event.VideoSelected(video.id)) }, modifier = Modifier.testTag("communityVideo_${video.id}")) {
                    Text(video.title)
                }
            }
        }
    }
}
