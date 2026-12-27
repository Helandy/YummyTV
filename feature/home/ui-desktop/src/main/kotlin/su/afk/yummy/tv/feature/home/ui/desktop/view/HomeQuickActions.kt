package su.afk.yummy.tv.feature.home.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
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
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DesktopTonalPill(
            text = stringResource(Res.string.desktop_search),
            icon = DesktopIcons.Search,
            onClick = { onEvent(HomeState.Event.SearchSelected) },
            modifier = Modifier.testTag("homeSearch"),
        )
        DesktopTonalPill(
            text = stringResource(Res.string.desktop_schedule),
            icon = DesktopIcons.Schedule,
            onClick = { onEvent(HomeState.Event.ScheduleSelected) },
            modifier = Modifier.testTag("homeSchedule"),
        )
        DesktopTonalPill(
            text = stringResource(Res.string.desktop_collections),
            icon = DesktopIcons.Collections,
            onClick = { onEvent(HomeState.Event.CollectionsCatalogSelected) },
            modifier = Modifier.testTag("homeCollections"),
        )
        DesktopTonalPill(
            text = stringResource(Res.string.community_reviews),
            icon = DesktopIcons.Star,
            onClick = { onEvent(HomeState.Event.ReviewsSelected) },
            modifier = Modifier.testTag("openReviewsFeed"),
        )
        DesktopTonalPill(
            text = stringResource(Res.string.desktop_posts),
            icon = DesktopIcons.Article,
            onClick = { onEvent(HomeState.Event.PostsSelected) },
            modifier = Modifier.testTag("openPosts"),
        )
        DesktopTonalPill(
            text = stringResource(Res.string.desktop_blogger_videos),
            icon = DesktopIcons.Video,
            onClick = { onEvent(HomeState.Event.BloggersSelected) },
            modifier = Modifier.testTag("openBloggerVideos"),
        )
    }
}
