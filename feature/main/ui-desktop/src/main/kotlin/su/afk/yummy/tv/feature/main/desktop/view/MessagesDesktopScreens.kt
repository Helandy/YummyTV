package su.afk.yummy.tv.feature.main.desktop.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_cancel
import su.afk.yummy.tv.core.designsystem.desktop.desktop_more
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.messages.model.ChatMessage
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.domain.messages.model.MessageHistoryChangeType
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.dialogs.DialogsState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_auth_required
import su.afk.yummy.tv.feature.messages.resources.messages_ban
import su.afk.yummy.tv.feature.messages.resources.messages_ban_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_ban_failed
import su.afk.yummy.tv.feature.messages.resources.messages_ban_title
import su.afk.yummy.tv.feature.messages.resources.messages_banned_notice
import su.afk.yummy.tv.feature.messages.resources.messages_chat_empty
import su.afk.yummy.tv.feature.messages.resources.messages_chat_error
import su.afk.yummy.tv.feature.messages.resources.messages_claim
import su.afk.yummy.tv.feature.messages.resources.messages_claim_description
import su.afk.yummy.tv.feature.messages.resources.messages_claim_failed
import su.afk.yummy.tv.feature.messages.resources.messages_claim_sent
import su.afk.yummy.tv.feature.messages.resources.messages_claim_title
import su.afk.yummy.tv.feature.messages.resources.messages_composer_hint
import su.afk.yummy.tv.feature.messages.resources.messages_delete_action
import su.afk.yummy.tv.feature.messages.resources.messages_delete_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_delete_failed
import su.afk.yummy.tv.feature.messages.resources.messages_delete_title
import su.afk.yummy.tv.feature.messages.resources.messages_deleted
import su.afk.yummy.tv.feature.messages.resources.messages_edit
import su.afk.yummy.tv.feature.messages.resources.messages_edit_failed
import su.afk.yummy.tv.feature.messages.resources.messages_edit_title
import su.afk.yummy.tv.feature.messages.resources.messages_edited
import su.afk.yummy.tv.feature.messages.resources.messages_empty
import su.afk.yummy.tv.feature.messages.resources.messages_error
import su.afk.yummy.tv.feature.messages.resources.messages_global_chat
import su.afk.yummy.tv.feature.messages.resources.messages_history
import su.afk.yummy.tv.feature.messages.resources.messages_history_added
import su.afk.yummy.tv.feature.messages.resources.messages_history_changed
import su.afk.yummy.tv.feature.messages.resources.messages_history_empty
import su.afk.yummy.tv.feature.messages.resources.messages_history_edited
import su.afk.yummy.tv.feature.messages.resources.messages_history_new_text
import su.afk.yummy.tv.feature.messages.resources.messages_history_old_text
import su.afk.yummy.tv.feature.messages.resources.messages_history_restored
import su.afk.yummy.tv.feature.messages.resources.messages_history_title
import su.afk.yummy.tv.feature.messages.resources.messages_read_failed
import su.afk.yummy.tv.feature.messages.resources.messages_reply
import su.afk.yummy.tv.feature.messages.resources.messages_reply_action
import su.afk.yummy.tv.feature.messages.resources.messages_restore
import su.afk.yummy.tv.feature.messages.resources.messages_restore_failed
import su.afk.yummy.tv.feature.messages.resources.messages_save
import su.afk.yummy.tv.feature.messages.resources.messages_send
import su.afk.yummy.tv.feature.messages.resources.messages_send_failed
import su.afk.yummy.tv.feature.messages.resources.messages_title
import su.afk.yummy.tv.feature.messages.resources.messages_unban
import su.afk.yummy.tv.feature.messages.resources.messages_unban_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_unban_title
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user
import su.afk.yummy.tv.feature.messages.resources.messages_unread_count

@Composable
fun DialogsDesktopScreen(
    state: DialogsState.State,
    onEvent: (DialogsState.Event) -> Unit,
    onChat: (userId: Int, nickname: String, avatarUrl: String?) -> Unit,
) {
    val dialogs = state.dialogs.collectAsLazyPagingItems()
    DisposableEffect(Unit) {
        onEvent(DialogsState.Event.ScreenStarted)
        onDispose { onEvent(DialogsState.Event.ScreenStopped) }
    }
    BaseDesktopScreen(
        isLoading = !state.isAuthResolved,
        error = if (state.isAuthResolved && state.isAuthorized && dialogs.loadState.refresh is LoadState.Error) stringResource(Res.string.messages_error) else null,
        onRetry = dialogs::retry,
        topBar = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(DialogsState.Event.BackSelected) }, modifier = Modifier.testTag("dialogsBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(stringResource(Res.string.messages_title), style = MaterialTheme.typography.headlineSmall)
                }
                TextButton(onClick = dialogs::refresh, enabled = state.isAuthorized, modifier = Modifier.testTag("refreshDialogs")) {
                    Text(stringResource(DesktopRes.string.desktop_retry))
                }
            }
        },
    ) {
        when {
            !state.isAuthResolved -> CircularProgressIndicator()
            !state.isAuthorized -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(Res.string.messages_auth_required))
                Button(onClick = { onEvent(DialogsState.Event.LoginSelected) }, modifier = Modifier.testTag("messagesLogin")) {
                    Text(stringResource(DesktopRes.string.account_sign_in))
                }
            }
            dialogs.loadState.refresh is LoadState.Loading -> CircularProgressIndicator()
            dialogs.loadState.refresh is LoadState.Error -> Button(onClick = dialogs::retry) { Text(stringResource(DesktopRes.string.desktop_retry)) }
            dialogs.itemCount == 0 -> Text(stringResource(Res.string.messages_empty), modifier = Modifier.padding(24.dp))
            else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dialogs.itemCount) { index ->
                    dialogs[index]?.let { dialog ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onChat(dialog.userId, dialog.nickname, dialog.avatarUrl) }.testTag("dialog_${dialog.userId}").padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (dialog.avatarUrl != null) AsyncImage(dialog.avatarUrl, null, Modifier.size(48.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val name = if (dialog.userId == GLOBAL_CHAT_USER_ID) stringResource(Res.string.messages_global_chat)
                                    else dialog.nickname.ifBlank { stringResource(Res.string.messages_unknown_user, dialog.userId) }
                                Text(name, fontWeight = FontWeight.SemiBold)
                                Text(dialog.lastMessage, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                            if (dialog.unreadCount > 0) Text(stringResource(Res.string.messages_unread_count, dialog.unreadCount), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (dialogs.loadState.append is LoadState.Loading) item { CircularProgressIndicator() }
                if (dialogs.loadState.append is LoadState.Error) item { TextButton(onClick = dialogs::retry) { Text(stringResource(DesktopRes.string.desktop_retry)) } }
            }
        }
    }
}

@Composable
fun ChatDesktopScreen(
    state: ChatState.State,
    effect: Flow<ChatState.Effect>,
    onEvent: (ChatState.Event) -> Unit,
) {
    var notice by remember { mutableStateOf<ChatState.MessageType?>(null) }
    LaunchedEffect(effect) {
        effect.collect { item ->
            when (item) {
                is ChatState.Effect.ShowMessage -> notice = item.type
            }
        }
    }
    DisposableEffect(state.userId) {
        onEvent(ChatState.Event.ScreenStarted)
        onDispose { onEvent(ChatState.Event.ScreenStopped) }
    }
    val peerName = if (state.userId == GLOBAL_CHAT_USER_ID) {
        stringResource(Res.string.messages_global_chat)
    } else {
        state.peer?.nickname?.takeIf { it.isNotBlank() }
            ?: state.fallbackNickname.takeIf { it.isNotBlank() }
            ?: stringResource(Res.string.messages_unknown_user, state.userId)
    }
    if (state.pendingDeleteMessageId != null) {
        AlertDialog(
            onDismissRequest = { onEvent(ChatState.Event.DeleteDismissed) },
            title = { Text(stringResource(Res.string.messages_delete_title)) },
            text = { Text(stringResource(Res.string.messages_delete_confirmation)) },
            confirmButton = { TextButton(onClick = { onEvent(ChatState.Event.DeleteConfirmed) }) { Text(stringResource(Res.string.messages_delete_action)) } },
            dismissButton = { TextButton(onClick = { onEvent(ChatState.Event.DeleteDismissed) }) { Text(stringResource(DesktopRes.string.desktop_back)) } },
        )
    }
    if (state.pendingClaimMessageId != null) {
        AlertDialog(
            onDismissRequest = { onEvent(ChatState.Event.ClaimDismissed) },
            title = { Text(stringResource(Res.string.messages_claim_title)) },
            text = { Text(stringResource(Res.string.messages_claim_description)) },
            confirmButton = { TextButton(onClick = { onEvent(ChatState.Event.ClaimConfirmed) }) { Text(stringResource(Res.string.messages_claim)) } },
            dismissButton = { TextButton(onClick = { onEvent(ChatState.Event.ClaimDismissed) }) { Text(stringResource(DesktopRes.string.desktop_back)) } },
        )
    }
    if (state.isBanConfirmationVisible) {
        val isBanned = state.peer?.isBanned == true
        AlertDialog(
            onDismissRequest = { onEvent(ChatState.Event.BanToggleDismissed) },
            title = { Text(stringResource(if (isBanned) Res.string.messages_unban_title else Res.string.messages_ban_title)) },
            text = { Text(stringResource(if (isBanned) Res.string.messages_unban_confirmation else Res.string.messages_ban_confirmation)) },
            confirmButton = { TextButton(onClick = { onEvent(ChatState.Event.BanToggleConfirmed) }) { Text(stringResource(if (isBanned) Res.string.messages_unban else Res.string.messages_ban)) } },
            dismissButton = { TextButton(onClick = { onEvent(ChatState.Event.BanToggleDismissed) }) { Text(stringResource(DesktopRes.string.desktop_back)) } },
        )
    }
    if (state.historyMessageId != null) {
        AlertDialog(
            onDismissRequest = { onEvent(ChatState.Event.HistoryDismissed) },
            title = { Text(stringResource(Res.string.messages_history_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        state.isHistoryLoading -> CircularProgressIndicator()
                        state.hasHistoryError -> TextButton(onClick = { onEvent(ChatState.Event.HistoryRetrySelected) }) { Text(stringResource(DesktopRes.string.desktop_retry)) }
                        state.messageHistory.isEmpty() -> Text(stringResource(Res.string.messages_history_empty))
                        else -> state.messageHistory.forEach { entry ->
                            val title = when (entry.changeType) {
                                MessageHistoryChangeType.ADD -> Res.string.messages_history_added
                                MessageHistoryChangeType.EDIT -> Res.string.messages_history_edited
                                MessageHistoryChangeType.RESTORE -> Res.string.messages_history_restored
                                else -> Res.string.messages_history_changed
                            }
                            Text("${stringResource(title)} · ${entry.nickname}")
                            if (entry.oldText.isNotBlank()) Text(stringResource(Res.string.messages_history_old_text, entry.oldText))
                            if (entry.newText.isNotBlank()) Text(stringResource(Res.string.messages_history_new_text, entry.newText))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onEvent(ChatState.Event.HistoryDismissed) }) { Text(stringResource(DesktopRes.string.desktop_back)) } },
        )
    }
    BaseDesktopScreen(
        isLoading = !state.isAuthResolved || (state.isAuthorized && state.isLoading && state.messages.isEmpty()),
        error = if (state.isAuthResolved && state.isAuthorized && state.hasLoadError && state.messages.isEmpty()) stringResource(Res.string.messages_chat_error) else null,
        onRetry = { onEvent(ChatState.Event.RefreshSelected) },
        topBar = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(ChatState.Event.BackSelected) }, modifier = Modifier.testTag("chatBack")) { Text(stringResource(DesktopRes.string.desktop_back)) }
                    Column {
                        Text(peerName, style = MaterialTheme.typography.headlineSmall)
                        notice?.let { Text(stringResource(messageNotice(it)), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                if (state.userId != GLOBAL_CHAT_USER_ID && state.isAuthorized) {
                    TextButton(onClick = { onEvent(ChatState.Event.BanToggleSelected) }, modifier = Modifier.testTag("toggleDialogBan")) {
                        Text(stringResource(if (state.peer?.isBanned == true) Res.string.messages_unban else Res.string.messages_ban))
                    }
                }
            }
        },
    ) {
        when {
            !state.isAuthResolved -> CircularProgressIndicator()
            !state.isAuthorized -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(Res.string.messages_auth_required))
                Button(onClick = { onEvent(ChatState.Event.LoginSelected) }, modifier = Modifier.testTag("chatLogin")) { Text(stringResource(DesktopRes.string.account_sign_in)) }
            }
            state.peer?.isBanned == true && state.currentUserId == state.userId -> Text(stringResource(Res.string.messages_banned_notice), modifier = Modifier.padding(16.dp))
            else -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.isLoadingOlder || state.canLoadOlder) {
                    TextButton(onClick = { onEvent(ChatState.Event.LoadOlderSelected) }, enabled = state.canLoadOlder && !state.isLoadingOlder, modifier = Modifier.testTag("loadOlderMessages")) {
                        if (state.isLoadingOlder) CircularProgressIndicator(Modifier.size(16.dp)) else Text(stringResource(DesktopRes.string.desktop_more))
                    }
                }
                if (state.messages.isEmpty() && !state.isLoading) Text(stringResource(Res.string.messages_chat_empty), modifier = Modifier.padding(12.dp))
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
                val replyingTo = state.replyingTo
                if (replyingTo != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.messages_reply, replyingTo.nickname), Modifier.weight(1f))
                        TextButton(onClick = { onEvent(ChatState.Event.ReplyCancelled) }) { Text(stringResource(DesktopRes.string.desktop_cancel)) }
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
                        Button(onClick = { onEvent(ChatState.Event.EditConfirmed) }, enabled = !state.isMutating) { Text(stringResource(Res.string.messages_save)) }
                        TextButton(onClick = { onEvent(ChatState.Event.EditCancelled) }) { Text(stringResource(DesktopRes.string.desktop_cancel)) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.draft,
                            onValueChange = { onEvent(ChatState.Event.DraftChanged(it)) },
                            modifier = Modifier.weight(1f).testTag("chatDraft"),
                            label = { Text(stringResource(Res.string.messages_composer_hint)) },
                            minLines = 1,
                            maxLines = 5,
                            enabled = !state.isMutating && state.peer?.isBanned != true,
                        )
                        Button(onClick = { onEvent(ChatState.Event.SendSelected) }, enabled = state.draft.isNotBlank() && !state.isMutating && state.peer?.isBanned != true, modifier = Modifier.testTag("sendMessage")) {
                            Text(stringResource(Res.string.messages_send))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageRow(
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
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = if (own) Alignment.End else Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onAuthor) { Text(message.nickname.ifBlank { "#${message.fromUserId}" }) }
            if (message.isEdited) Text(stringResource(Res.string.messages_edited), style = MaterialTheme.typography.labelSmall)
        }
        Text(
            text = if (message.isDeleted) stringResource(Res.string.messages_deleted) else message.text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = if (message.isDeleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onReply) { Text(stringResource(Res.string.messages_reply_action)) }
            if (own && !message.isDeleted) {
                TextButton(onClick = onEdit) { Text(stringResource(Res.string.messages_edit)) }
                TextButton(onClick = onDelete) { Text(stringResource(Res.string.messages_delete_title)) }
            }
            if (own && message.isDeleted) TextButton(onClick = onRestore) { Text(stringResource(Res.string.messages_restore)) }
            if (!own && !message.isDeleted) TextButton(onClick = onClaim) { Text(stringResource(Res.string.messages_claim)) }
            TextButton(onClick = onHistory) { Text(stringResource(Res.string.messages_history)) }
        }
    }
}

private fun messageNotice(type: ChatState.MessageType) = when (type) {
    ChatState.MessageType.SEND_FAILED -> Res.string.messages_send_failed
    ChatState.MessageType.EDIT_FAILED -> Res.string.messages_edit_failed
    ChatState.MessageType.READ_FAILED -> Res.string.messages_read_failed
    ChatState.MessageType.DELETE_FAILED -> Res.string.messages_delete_failed
    ChatState.MessageType.RESTORE_FAILED -> Res.string.messages_restore_failed
    ChatState.MessageType.CLAIM_FAILED -> Res.string.messages_claim_failed
    ChatState.MessageType.CLAIM_SENT -> Res.string.messages_claim_sent
    ChatState.MessageType.BAN_FAILED -> Res.string.messages_ban_failed
}
