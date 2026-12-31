package su.afk.yummy.tv.feature.messages.ui.mobile.view.bubble

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.ui.resources.common_delete
import su.afk.yummy.tv.domain.messages.model.ChatMessage
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_claim
import su.afk.yummy.tv.feature.messages.resources.messages_edit
import su.afk.yummy.tv.feature.messages.resources.messages_history
import su.afk.yummy.tv.feature.messages.resources.messages_reply_action
import su.afk.yummy.tv.feature.messages.resources.messages_restore
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

@Composable
internal fun ChatMessageMobileMenu(
    expanded: Boolean,
    message: ChatMessage,
    isOwn: Boolean,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onHistory: () -> Unit,
    onClaim: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = DpOffset(0.dp, 4.dp),
    ) {
        if (!message.isDeleted) {
            MessageMenuItem(stringResource(Res.string.messages_reply_action), Icons.AutoMirrored.Filled.Reply) {
                onDismiss()
                onReply()
            }
        }
        if (isOwn && !message.isDeleted) {
            MessageMenuItem(stringResource(Res.string.messages_edit), Icons.Filled.Edit) {
                onDismiss()
                onEdit()
            }
            MessageMenuItem(stringResource(DesignSystemRes.string.common_delete), Icons.Filled.Delete) {
                onDismiss()
                onDelete()
            }
        }
        if (isOwn && message.isDeleted) {
            MessageMenuItem(stringResource(Res.string.messages_restore), Icons.Filled.Restore) {
                onDismiss()
                onRestore()
            }
        }
        if (message.isEdited) {
            MessageMenuItem(stringResource(Res.string.messages_history), Icons.Filled.History) {
                onDismiss()
                onHistory()
            }
        }
        if (!isOwn && !message.isDeleted) {
            MessageMenuItem(stringResource(Res.string.messages_claim), Icons.Filled.Flag) {
                onDismiss()
                onClaim()
            }
        }
    }
}

@Composable
private fun MessageMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
    )
}
