package su.afk.yummy.tv.feature.main.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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

@Composable
fun CommunityDesktopScreen(
    onOpenReviews: () -> Unit,
    onOpenPosts: () -> Unit,
    onOpenBloggers: () -> Unit,
) {
    BaseDesktopScreen(
        topBar = { Text(stringResource(Res.string.desktop_community), style = MaterialTheme.typography.headlineMedium) },
    ) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.desktop_community), style = MaterialTheme.typography.titleLarge)
            Button(onClick = onOpenReviews, modifier = Modifier.testTag("communityReviews")) {
                Text(stringResource(Res.string.community_reviews))
            }
            Button(onClick = onOpenPosts, modifier = Modifier.testTag("communityPosts")) {
                Text(stringResource(Res.string.desktop_posts))
            }
            Button(onClick = onOpenBloggers, modifier = Modifier.testTag("communityBloggerVideos")) {
                Text(stringResource(Res.string.desktop_blogger_videos))
            }
        }
    }
}
