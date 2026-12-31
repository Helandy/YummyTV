package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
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
internal fun notificationTypeLabel(type: String): String = when (type) {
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
    else -> type
}

/** Иконка для карточки уведомления — ветки те же, что у [notificationTypeLabel]. */
internal fun notificationTypeIcon(type: String): ImageVector = when (type) {
    "news", "post" -> Icons.Filled.Campaign
    "edit", "animeupdate", "viewingorderupdate", "viewing_order_update" -> Icons.Filled.Edit
    "message" -> Icons.AutoMirrored.Filled.Message
    "comment" -> Icons.AutoMirrored.Filled.Comment
    "review" -> Icons.Filled.RateReview
    "anime_episode" -> Icons.Filled.PlayCircle
    "friend" -> Icons.Filled.PersonAdd
    "collection" -> Icons.Filled.Bookmarks
    "blogvideo" -> Icons.Filled.Videocam
    else -> Icons.Filled.Notifications
}
