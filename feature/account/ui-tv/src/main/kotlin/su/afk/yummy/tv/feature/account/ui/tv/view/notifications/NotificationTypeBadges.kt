@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.view.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.NotificationCount
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_notification_type_anime_episode
import su.afk.yummy.tv.feature.account.resources.account_notification_type_animeupdate
import su.afk.yummy.tv.feature.account.resources.account_notification_type_blogvideo
import su.afk.yummy.tv.feature.account.resources.account_notification_type_edit
import su.afk.yummy.tv.feature.account.resources.account_notification_type_message
import su.afk.yummy.tv.feature.account.resources.account_notification_type_news
import su.afk.yummy.tv.feature.account.resources.account_notification_type_post
import su.afk.yummy.tv.feature.account.resources.account_notification_type_viewing_order_update
import su.afk.yummy.tv.feature.account.resources.account_profile_social_collections
import su.afk.yummy.tv.feature.account.resources.account_profile_social_comments
import su.afk.yummy.tv.feature.account.resources.account_profile_social_friends
import su.afk.yummy.tv.feature.account.resources.account_profile_social_reviews
@Composable
internal fun NotificationTypeBadges(counts: List<NotificationCount>) {
    val positiveCounts = counts.filter { it.count > 0 }
    if (positiveCounts.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        positiveCounts.forEach { item ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = notificationTypeTitle(item.type),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(if (item.count > 99) "99+" else item.count.toString())
                    }
                }
            }
        }
    }
}

@Composable
private fun notificationTypeTitle(type: String): String = when (type) {
    "news" -> stringResource(Res.string.account_notification_type_news)
    "edit" -> stringResource(Res.string.account_notification_type_edit)
    "message" -> stringResource(Res.string.account_notification_type_message)
    "comment" -> stringResource(Res.string.account_profile_social_comments)
    "animeupdate" -> stringResource(Res.string.account_notification_type_animeupdate)
    "review" -> stringResource(Res.string.account_profile_social_reviews)
    "viewingorderupdate", "viewing_order_update" -> stringResource(
        Res.string.account_notification_type_viewing_order_update,
    )
    "anime_episode" -> stringResource(Res.string.account_notification_type_anime_episode)
    "friend" -> stringResource(Res.string.account_profile_social_friends)
    "collection" -> stringResource(Res.string.account_profile_social_collections)
    "post" -> stringResource(Res.string.account_notification_type_post)
    "blogvideo" -> stringResource(Res.string.account_notification_type_blogvideo)
    else -> type.replaceFirstChar { it.uppercase() }
}
