@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.view.notifications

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.domain.account.model.NotificationCount
import su.afk.yummy.tv.feature.account.presentation.R

@Composable
internal fun NotificationTypeBadges(counts: List<NotificationCount>) {
    val positiveCounts = counts.filter { it.count > 0 }
    if (positiveCounts.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        positiveCounts.forEach { item ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer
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
    "news" -> stringResource(R.string.account_notification_type_news)
    "edit" -> stringResource(R.string.account_notification_type_edit)
    "message" -> stringResource(R.string.account_notification_type_message)
    "comment" -> stringResource(R.string.account_profile_social_comments)
    "animeupdate" -> stringResource(R.string.account_notification_type_animeupdate)
    "review" -> stringResource(R.string.account_profile_social_reviews)
    "viewingorderupdate", "viewing_order_update" -> stringResource(R.string.account_notification_type_viewing_order_update)
    "anime_episode" -> stringResource(R.string.account_notification_type_anime_episode)
    "friend" -> stringResource(R.string.account_profile_social_friends)
    "collection" -> stringResource(R.string.account_profile_social_collections)
    "post" -> stringResource(R.string.account_notification_type_post)
    "blogvideo" -> stringResource(R.string.account_notification_type_blogvideo)
    else -> type.replaceFirstChar { it.uppercase() }
}
