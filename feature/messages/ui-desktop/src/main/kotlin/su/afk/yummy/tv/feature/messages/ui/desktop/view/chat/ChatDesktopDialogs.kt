package su.afk.yummy.tv.feature.messages.ui.desktop.view.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.messages.model.MessageHistoryChangeType
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_ban
import su.afk.yummy.tv.feature.messages.resources.messages_ban_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_ban_title
import su.afk.yummy.tv.feature.messages.resources.messages_claim
import su.afk.yummy.tv.feature.messages.resources.messages_claim_description
import su.afk.yummy.tv.feature.messages.resources.messages_claim_title
import su.afk.yummy.tv.feature.messages.resources.messages_delete_action
import su.afk.yummy.tv.feature.messages.resources.messages_delete_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_delete_title
import su.afk.yummy.tv.feature.messages.resources.messages_history_added
import su.afk.yummy.tv.feature.messages.resources.messages_history_changed
import su.afk.yummy.tv.feature.messages.resources.messages_history_edited
import su.afk.yummy.tv.feature.messages.resources.messages_history_empty
import su.afk.yummy.tv.feature.messages.resources.messages_history_new_text
import su.afk.yummy.tv.feature.messages.resources.messages_history_old_text
import su.afk.yummy.tv.feature.messages.resources.messages_history_restored
import su.afk.yummy.tv.feature.messages.resources.messages_history_title
import su.afk.yummy.tv.feature.messages.resources.messages_unban
import su.afk.yummy.tv.feature.messages.resources.messages_unban_confirmation
import su.afk.yummy.tv.feature.messages.resources.messages_unban_title
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun ChatDesktopDialogs(
    state: ChatState.State,
    onEvent: (ChatState.Event) -> Unit,
) {
    if (state.pendingDeleteMessageId != null) {
        AlertDialog(
            onDismissRequest = { onEvent(ChatState.Event.DeleteDismissed) },
            title = { Text(stringResource(Res.string.messages_delete_title)) },
            text = { Text(stringResource(Res.string.messages_delete_confirmation)) },
            confirmButton = {
                TextButton(onClick = { onEvent(ChatState.Event.DeleteConfirmed) }) {
                    Text(stringResource(Res.string.messages_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ChatState.Event.DeleteDismissed) }) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
            },
        )
    }
    if (state.pendingClaimMessageId != null) {
        AlertDialog(
            onDismissRequest = { onEvent(ChatState.Event.ClaimDismissed) },
            title = { Text(stringResource(Res.string.messages_claim_title)) },
            text = { Text(stringResource(Res.string.messages_claim_description)) },
            confirmButton = {
                TextButton(onClick = { onEvent(ChatState.Event.ClaimConfirmed) }) {
                    Text(stringResource(Res.string.messages_claim))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ChatState.Event.ClaimDismissed) }) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
            },
        )
    }
    if (state.isBanConfirmationVisible) {
        val isBanned = state.peer?.isBanned == true
        AlertDialog(
            onDismissRequest = { onEvent(ChatState.Event.BanToggleDismissed) },
            title = {
                Text(stringResource(if (isBanned) Res.string.messages_unban_title else Res.string.messages_ban_title))
            },
            text = {
                Text(
                    stringResource(
                        if (isBanned) Res.string.messages_unban_confirmation else Res.string.messages_ban_confirmation,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { onEvent(ChatState.Event.BanToggleConfirmed) }) {
                    Text(stringResource(if (isBanned) Res.string.messages_unban else Res.string.messages_ban))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ChatState.Event.BanToggleDismissed) }) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
            },
        )
    }
    if (state.historyMessageId != null) {
        ChatDesktopHistoryDialog(state = state, onEvent = onEvent)
    }
}

@Composable
private fun ChatDesktopHistoryDialog(
    state: ChatState.State,
    onEvent: (ChatState.Event) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onEvent(ChatState.Event.HistoryDismissed) },
        title = { Text(stringResource(Res.string.messages_history_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    state.isHistoryLoading -> CircularProgressIndicator()
                    state.hasHistoryError -> TextButton(onClick = {
                        onEvent(ChatState.Event.HistoryRetrySelected)
                    }) { Text(stringResource(DesktopRes.string.desktop_retry)) }
                    state.messageHistory.isEmpty() -> Text(stringResource(Res.string.messages_history_empty))
                    else -> state.messageHistory.forEach { entry ->
                        val title = when (entry.changeType) {
                            MessageHistoryChangeType.ADD -> Res.string.messages_history_added
                            MessageHistoryChangeType.EDIT -> Res.string.messages_history_edited
                            MessageHistoryChangeType.RESTORE -> Res.string.messages_history_restored
                            else -> Res.string.messages_history_changed
                        }
                        Text("${stringResource(title)} · ${entry.nickname}")
                        if (entry.oldText.isNotBlank()) {
                            Text(stringResource(Res.string.messages_history_old_text, entry.oldText))
                        }
                        if (entry.newText.isNotBlank()) {
                            Text(stringResource(Res.string.messages_history_new_text, entry.newText))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(ChatState.Event.HistoryDismissed) }) {
                Text(stringResource(DesktopRes.string.desktop_back))
            }
        },
    )
}
