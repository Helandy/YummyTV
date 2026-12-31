package su.afk.yummy.tv.feature.messages.ui.desktop.view.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.desktop_cancel
import su.afk.yummy.tv.core.designsystem.desktop.desktop_more
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_chat_empty
import su.afk.yummy.tv.feature.messages.resources.messages_composer_hint
import su.afk.yummy.tv.feature.messages.resources.messages_edit_title
import su.afk.yummy.tv.feature.messages.resources.messages_reply
import su.afk.yummy.tv.feature.messages.resources.messages_save
import su.afk.yummy.tv.feature.messages.resources.messages_send
import su.afk.yummy.tv.feature.messages.ui.desktop.view.ChatMessageRow
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun ChatDesktopMessagesBody(
    state: ChatState.State,
    onEvent: (ChatState.Event) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.isLoadingOlder || state.canLoadOlder) {
            TextButton(
                onClick = { onEvent(ChatState.Event.LoadOlderSelected) },
                enabled = state.canLoadOlder && !state.isLoadingOlder,
                modifier = Modifier.testTag("loadOlderMessages"),
            ) {
                if (state.isLoadingOlder) {
                    CircularProgressIndicator(Modifier.size(16.dp))
                } else {
                    Text(stringResource(DesktopRes.string.desktop_more))
                }
            }
        }
        if (state.messages.isEmpty() && !state.isLoading) {
            Text(stringResource(Res.string.messages_chat_empty), modifier = Modifier.padding(12.dp))
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.messages, key = { it.id }) { message ->
                ChatMessageRow(
                    message = message,
                    own = message.fromUserId == state.currentUserId,
                    onAuthor = { onEvent(ChatState.Event.AuthorSelected(message.fromUserId)) },
                    onReply = { onEvent(ChatState.Event.ReplySelected(message.id)) },
                    onEdit = { onEvent(ChatState.Event.EditSelected(message.id)) },
                    onDelete = { onEvent(ChatState.Event.DeleteSelected(message.id)) },
                    onRestore = { onEvent(ChatState.Event.RestoreSelected(message.id)) },
                    onClaim = { onEvent(ChatState.Event.ClaimSelected(message.id)) },
                    onHistory = { onEvent(ChatState.Event.HistorySelected(message.id)) },
                )
            }
        }
        ChatDesktopComposer(state = state, onEvent = onEvent)
    }
}

@Composable
private fun ChatDesktopComposer(
    state: ChatState.State,
    onEvent: (ChatState.Event) -> Unit,
) {
    val replyingTo = state.replyingTo
    if (replyingTo != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.messages_reply, replyingTo.nickname), Modifier.weight(1f))
            TextButton(onClick = { onEvent(ChatState.Event.ReplyCancelled) }) {
                Text(stringResource(DesktopRes.string.desktop_cancel))
            }
        }
    }
    if (state.editingMessageId != null) {
        OutlinedTextField(
            value = state.editingText,
            onValueChange = { onEvent(ChatState.Event.EditTextChanged(it)) },
            modifier = Modifier.fillMaxWidth().testTag("editMessageText"),
            label = { Text(stringResource(Res.string.messages_edit_title)) },
            minLines = 2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onEvent(ChatState.Event.EditConfirmed) },
                enabled = !state.isMutating,
            ) { Text(stringResource(Res.string.messages_save)) }
            TextButton(onClick = { onEvent(ChatState.Event.EditCancelled) }) {
                Text(stringResource(DesktopRes.string.desktop_cancel))
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.draft,
                onValueChange = { onEvent(ChatState.Event.DraftChanged(it)) },
                modifier = Modifier.weight(1f).testTag("chatDraft"),
                label = { Text(stringResource(Res.string.messages_composer_hint)) },
                minLines = 1,
                maxLines = 5,
                enabled = !state.isMutating && state.peer?.isBanned != true,
            )
            Button(
                onClick = { onEvent(ChatState.Event.SendSelected) },
                enabled = state.draft.isNotBlank() && !state.isMutating && state.peer?.isBanned != true,
                modifier = Modifier.testTag("sendMessage"),
            ) {
                Text(stringResource(Res.string.messages_send))
            }
        }
    }
}
