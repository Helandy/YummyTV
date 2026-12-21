@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.view.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.domain.account.model.UserSocialCounts
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_profile_social_collections
import su.afk.yummy.tv.feature.account.resources.account_profile_social_comments
import su.afk.yummy.tv.feature.account.resources.account_profile_social_friends
import su.afk.yummy.tv.feature.account.resources.account_profile_social_posts
import su.afk.yummy.tv.feature.account.resources.account_profile_social_reviews
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

private data class ProfileSocialItem(
    val icon: ImageVector,
    val label: String,
    val count: Int,
)

@Composable
internal fun ProfileSocialCounters(
    counts: UserSocialCounts,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        ProfileSocialItem(
            icon = Icons.Filled.Groups,
            label = stringResource(Res.string.account_profile_social_friends),
            count = counts.friends,
        ),
        ProfileSocialItem(
            icon = Icons.Filled.RateReview,
            label = stringResource(Res.string.account_profile_social_reviews),
            count = counts.reviews,
        ),
        ProfileSocialItem(
            icon = Icons.Filled.ChatBubbleOutline,
            label = stringResource(Res.string.account_profile_social_comments),
            count = counts.comments,
        ),
        ProfileSocialItem(
            icon = Icons.Filled.Article,
            label = stringResource(Res.string.account_profile_social_posts),
            count = counts.posts,
        ),
        ProfileSocialItem(
            icon = Icons.Filled.CollectionsBookmark,
            label = stringResource(Res.string.account_profile_social_collections),
            count = counts.collections,
        ),
    )
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = item.count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}
