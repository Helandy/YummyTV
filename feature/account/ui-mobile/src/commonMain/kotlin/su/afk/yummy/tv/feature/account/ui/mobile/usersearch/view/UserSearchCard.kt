package su.afk.yummy.tv.feature.account.ui.mobile.usersearch.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.designsystem.time.rememberNowEpochSeconds
import su.afk.yummy.tv.domain.account.model.UserSearchItem
import su.afk.yummy.tv.feature.account.ui.common.android.utils.formatProfileDate
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isOnlineAt
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_online
import su.afk.yummy.tv.feature.account.resources.user_search_last_online
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileOnlineDot

@Composable
internal fun UserSearchCard(
    item: UserSearchItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nowEpochSeconds = rememberNowEpochSeconds()
    val isOnline = item.lastOnlineSeconds.isOnlineAt(nowEpochSeconds)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box {
                AsyncImage(
                    model = item.avatarUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop,
                )
                if (item.lastOnlineSeconds > 0L) {
                    AccountMobileOnlineDot(
                        isOnline = isOnline,
                        size = 14.dp,
                        ring = 2.dp,
                        ringColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.nickname,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.lastOnlineSeconds > 0L) {
                    Text(
                        text = if (isOnline) {
                            stringResource(Res.string.user_profile_online)
                        } else {
                            stringResource(
                                Res.string.user_search_last_online,
                                item.lastOnlineSeconds.formatProfileDate(),
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOnline) {
                            YummySemanticColors.UserOnline
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}
