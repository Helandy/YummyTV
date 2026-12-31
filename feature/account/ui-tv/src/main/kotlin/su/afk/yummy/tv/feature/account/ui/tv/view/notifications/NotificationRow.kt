package su.afk.yummy.tv.feature.account.ui.tv.view.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.domain.account.model.ProfileNotification
import su.afk.yummy.tv.domain.account.model.commentSubjectTitle
import su.afk.yummy.tv.domain.account.model.hasOpenAction
import su.afk.yummy.tv.domain.account.model.isExpandable
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_mark_read
import su.afk.yummy.tv.feature.account.resources.account_notification_collapse
import su.afk.yummy.tv.feature.account.resources.account_notification_expand
import su.afk.yummy.tv.feature.account.resources.account_open
import su.afk.yummy.tv.feature.account.ui.common.android.utils.formatDate
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.ui.tv.utils.notificationTypeIcon
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction
import androidx.compose.ui.res.stringResource as androidStringResource
import su.afk.yummy.tv.core.designsystem.R as CoreR

@Composable
internal fun NotificationRow(
    notification: ProfileNotification,
    onClick: () -> Unit,
    onRead: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    readModifier: Modifier = Modifier,
    deleteModifier: Modifier = Modifier,
    onReadDirectionRight: (() -> Boolean)? = null,
    onDeleteDirectionLeft: (() -> Boolean)? = null,
    expanded: Boolean = false,
    onOpen: () -> Unit = {},
    openModifier: Modifier = Modifier,
    onLinkClick: (slug: String) -> Unit = {},
    linkModifier: (index: Int) -> Modifier = { Modifier },
) {
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isOpenable = notification.hasOpenAction
    val rowModifier = Modifier
        .tvWholeItemBringIntoView()
        .then(modifier)
        .fillMaxWidth()
        .tvFocusableClick(
            onClick = if (notification.isExpandable) {
                onClick
            } else if (isOpenable) {
                onOpen
            } else {
                ({ })
            },
            interactionSource = interactionSource,
            shape = shape,
            focusedScale = 1.01f,
        )

    Surface(
        modifier = rowModifier,
        shape = shape,
        color = if (notification.viewed) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = notificationTypeIcon(notification.type),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = notification.title.ifBlank { notification.type },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (notification.viewed) FontWeight.Medium else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                notification.commentSubjectTitle?.let { subjectTitle ->
                    Text(
                        text = subjectTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = notification.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (expanded && isOpenable) {
                    AccountAction(
                        label = stringResource(Res.string.account_open),
                        icon = Icons.Filled.PlayCircle,
                        onClick = onOpen,
                        modifier = openModifier.padding(top = 6.dp),
                    )
                }
                if (expanded) {
                    notification.links.forEachIndexed { linkIndex, link ->
                        AccountAction(
                            label = link.label,
                            icon = Icons.Filled.PlayCircle,
                            labelMaxLines = 2,
                            onClick = { onLinkClick(link.slug) },
                            modifier = linkModifier(linkIndex).padding(top = 6.dp),
                        )
                    }
                }
                Text(
                    text = notification.dateSeconds.formatDate(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            if (notification.isExpandable) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) {
                            Res.string.account_notification_collapse
                        } else {
                            Res.string.account_notification_expand
                        },
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
            }
            // IntrinsicSize.Min + aspectRatio: корзина ровно квадратная и той же высоты,
            // что и «Прочитать», без подгонки размеров руками.
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (!notification.viewed) {
                    AccountAction(
                        label = stringResource(Res.string.account_mark_read),
                        onClick = onRead,
                        modifier = readModifier.width(170.dp),
                        onDirectionRight = onReadDirectionRight,
                    )
                }
                AccountAction(
                    label = androidStringResource(CoreR.string.common_delete),
                    icon = Icons.Outlined.DeleteOutline,
                    onClick = onDelete,
                    modifier = deleteModifier
                        .fillMaxHeight()
                        .aspectRatio(1f),
                    iconOnly = true,
                    onDirectionLeft = onDeleteDirectionLeft,
                )
            }
        }
    }
}
