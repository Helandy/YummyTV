package su.afk.yummy.tv.feature.home.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.community_reviews
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.core.designsystem.desktop.desktop_collections
import su.afk.yummy.tv.core.designsystem.desktop.desktop_posts
import su.afk.yummy.tv.core.designsystem.desktop.desktop_schedule
import su.afk.yummy.tv.core.designsystem.desktop.desktop_search
import su.afk.yummy.tv.feature.home.HomeState

@Composable
internal fun HomeQuickActions(onEvent: (HomeState.Event) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onEvent(HomeState.Event.SearchSelected) }, modifier = Modifier.testTag("homeSearch")) {
            Text(stringResource(Res.string.desktop_search))
        }
        OutlinedButton(onClick = { onEvent(HomeState.Event.ScheduleSelected) }, modifier = Modifier.testTag("homeSchedule")) {
            Text(stringResource(Res.string.desktop_schedule))
        }
        OutlinedButton(onClick = { onEvent(HomeState.Event.CollectionsCatalogSelected) }, modifier = Modifier.testTag("homeCollections")) {
            Text(stringResource(Res.string.desktop_collections))
        }
        OutlinedButton(onClick = { onEvent(HomeState.Event.ReviewsSelected) }, modifier = Modifier.testTag("openReviewsFeed")) {
            Text(stringResource(Res.string.community_reviews))
        }
        OutlinedButton(onClick = { onEvent(HomeState.Event.PostsSelected) }, modifier = Modifier.testTag("openPosts")) {
            Text(stringResource(Res.string.desktop_posts))
        }
        OutlinedButton(onClick = { onEvent(HomeState.Event.BloggersSelected) }, modifier = Modifier.testTag("openBloggerVideos")) {
            Text(stringResource(Res.string.desktop_blogger_videos))
        }
    }
}
