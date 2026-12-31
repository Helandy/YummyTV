package su.afk.yummy.tv.feature.messages.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.messages.model.ChatMessage
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_ban_failed
import su.afk.yummy.tv.feature.messages.resources.messages_claim
import su.afk.yummy.tv.feature.messages.resources.messages_claim_failed
import su.afk.yummy.tv.feature.messages.resources.messages_claim_sent
import su.afk.yummy.tv.feature.messages.resources.messages_delete_failed
import su.afk.yummy.tv.feature.messages.resources.messages_delete_title
import su.afk.yummy.tv.feature.messages.resources.messages_deleted
import su.afk.yummy.tv.feature.messages.resources.messages_edit
import su.afk.yummy.tv.feature.messages.resources.messages_edit_failed
import su.afk.yummy.tv.feature.messages.resources.messages_edited
import su.afk.yummy.tv.feature.messages.resources.messages_history
import su.afk.yummy.tv.feature.messages.resources.messages_read_failed
import su.afk.yummy.tv.feature.messages.resources.messages_reply_action
import su.afk.yummy.tv.feature.messages.resources.messages_restore
import su.afk.yummy.tv.feature.messages.resources.messages_restore_failed
import su.afk.yummy.tv.feature.messages.resources.messages_send_failed

@Composable
internal fun ChatMessageRow(
    message: ChatMessage,
    own: Boolean,
    onAuthor: () -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onClaim: () -> Unit,
    onHistory: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = if (own) Alignment.End else Alignment.Start,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onAuthor) { Text(message.nickname.ifBlank { "#${message.fromUserId}" }) }
            if (message.isEdited) {
                Text(
                    stringResource(Res.string.messages_edited),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Text(
            text = if (message.isDeleted) stringResource(Res.string.messages_deleted) else message.text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = if (message.isDeleted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onReply) { Text(stringResource(Res.string.messages_reply_action)) }
            if (own && !message.isDeleted) {
                TextButton(onClick = onEdit) { Text(stringResource(Res.string.messages_edit)) }
                TextButton(onClick = onDelete) { Text(stringResource(Res.string.messages_delete_title)) }
            }
            if (own &&
                message.isDeleted
            ) {
                TextButton(onClick = onRestore) { Text(stringResource(Res.string.messages_restore)) }
            }
            if (!own &&
                !message.isDeleted
            ) {
                TextButton(onClick = onClaim) { Text(stringResource(Res.string.messages_claim)) }
            }
            TextButton(onClick = onHistory) { Text(stringResource(Res.string.messages_history)) }
        }
    }
}

internal fun messageNotice(type: ChatState.MessageType) = when (type) {
    ChatState.MessageType.SEND_FAILED -> Res.string.messages_send_failed
    ChatState.MessageType.EDIT_FAILED -> Res.string.messages_edit_failed
    ChatState.MessageType.READ_FAILED -> Res.string.messages_read_failed
    ChatState.MessageType.DELETE_FAILED -> Res.string.messages_delete_failed
    ChatState.MessageType.RESTORE_FAILED -> Res.string.messages_restore_failed
    ChatState.MessageType.CLAIM_FAILED -> Res.string.messages_claim_failed
    ChatState.MessageType.CLAIM_SENT -> Res.string.messages_claim_sent
    ChatState.MessageType.BAN_FAILED -> Res.string.messages_ban_failed
}
