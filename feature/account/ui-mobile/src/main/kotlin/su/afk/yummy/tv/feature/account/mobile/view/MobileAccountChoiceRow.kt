package su.afk.yummy.tv.feature.account.mobile.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.presentation.R

@Composable
internal fun MobileAccountChoiceRow(
    account: YaniAccount,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .testTag("mobile_account_profile_${account.id}")
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { this.selected = selected },
        leadingContent = {
            val avatar = account.avatarUrl
            if (avatar.isNullOrBlank()) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(36.dp))
            } else {
                AsyncImage(
                    model = avatar,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape),
                )
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected) Icon(Icons.Default.Check, contentDescription = null)
                IconButton(
                    onClick = onRemove,
                    enabled = enabled,
                    modifier = Modifier.testTag("mobile_account_remove_${account.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.account_remove_viewer),
                    )
                }
            }
        },
        content = { Text(account.nickname) },
    )
}
