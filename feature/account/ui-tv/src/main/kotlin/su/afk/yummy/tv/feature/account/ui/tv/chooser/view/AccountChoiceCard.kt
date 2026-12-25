package su.afk.yummy.tv.feature.account.ui.tv.chooser.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_active_viewer_badge
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAvatar

@Composable
internal fun AccountChoiceCard(
    account: YaniAccount,
    enabled: Boolean,
    selected: Boolean = false,
    managing: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val accent = if (managing) colors.error else colors.primary
    Column(
        modifier = modifier
            .width(170.dp)
            .onFocusChanged { focused = it.isFocused }
            .then(
                if (enabled) {
                    Modifier.tvFocusableClick(onClick = onClick, focusedBorderColor = Color.Transparent)
                } else {
                    Modifier
                },
            )
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box {
            Box(
                modifier = Modifier
                    .border(
                        width = 3.dp,
                        color = when {
                            focused && enabled -> accent
                            selected && !managing -> colors.primary.copy(alpha = 0.5f)
                            else -> Color.Transparent
                        },
                        shape = CircleShape,
                    )
                    .padding(6.dp),
            ) {
                AccountAvatar(avatarUrl = account.avatarUrl.orEmpty(), nickname = account.nickname)
            }
            if (managing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(30.dp)
                        .background(colors.error, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(Res.string.account_remove_viewer),
                        tint = colors.onError,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Text(
            text = account.nickname,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (focused && enabled) accent else colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected && !managing) {
            Text(
                text = stringResource(Res.string.account_active_viewer_badge),
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                maxLines = 1,
            )
        }
    }
}
