package su.afk.yummy.tv.feature.messages.ui.mobile.view.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.components.StateMessage
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_banned_notice
import su.afk.yummy.tv.feature.messages.resources.messages_chat_empty
import su.afk.yummy.tv.feature.messages.resources.messages_chat_error
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatManagementMobileDialogs
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatMessageMobileBubble
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatMobileComposer
import su.afk.yummy.tv.feature.messages.ui.mobile.view.EditMessageMobileDialog
import su.afk.yummy.tv.feature.messages.ui.mobile.view.MessageHistoryMobileDialog
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatMobileAuthorizedBody(
    state: ChatState.State,
    listState: LazyListState,
    highlightedMessageId: Int?,
    onScrollToMessage: (Int) -> Unit,
    onEvent: (ChatState.Event) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(ChatState.Event.RefreshSelected) },
            modifier = Modifier.weight(1f),
        ) {
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    YummyLoadingIndicator()
                }

                state.hasLoadError && state.messages.isEmpty() -> StateMessage(
                    title = stringResource(Res.string.messages_chat_error),
                    actionLabel = stringResource(DesignSystemRes.string.common_retry),
                    onAction = { onEvent(ChatState.Event.RefreshSelected) },
                    modifier = Modifier.fillMaxSize(),
                )

                state.messages.isEmpty() -> StateMessage(
                    title = stringResource(Res.string.messages_chat_empty),
                    modifier = Modifier.fillMaxSize(),
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.mobileContentMaxWidth().fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.isLoadingOlder) {
                        item(key = "older_loading") {
                            Box(Modifier.fillParentMaxWidth(), contentAlignment = Alignment.Center) {
                                YummyLoadingIndicator()
                            }
                        }
                    }
                    items(state.messages, key = { lazyKey("message", it.id) }) { message ->
                        ChatMessageMobileBubble(
                            message = message,
                            isOwn = message.fromUserId == state.currentUserId,
                            onEdit = { onEvent(ChatState.Event.EditSelected(message.id)) },
                            onDelete = { onEvent(ChatState.Event.DeleteSelected(message.id)) },
                            onRestore = { onEvent(ChatState.Event.RestoreSelected(message.id)) },
                            onHistory = { onEvent(ChatState.Event.HistorySelected(message.id)) },
                            onClaim = { onEvent(ChatState.Event.ClaimSelected(message.id)) },
                            showAuthor = state.userId == GLOBAL_CHAT_USER_ID,
                            onReply = { onEvent(ChatState.Event.ReplySelected(message.id)) },
                            onReplyClick = onScrollToMessage,
                            onAuthorClick = { onEvent(ChatState.Event.AuthorSelected(message.fromUserId)) },
                            isHighlighted = message.id == highlightedMessageId,
                        )
                    }
                }
            }
        }
        if (state.peer?.isBanned == true) {
            Text(
                text = stringResource(Res.string.messages_banned_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        ChatMobileComposer(
            text = state.draft,
            enabled = !state.isMutating && state.peer?.isBanned != true,
            onTextChange = { onEvent(ChatState.Event.DraftChanged(it)) },
            onSend = { onEvent(ChatState.Event.SendSelected) },
            replyingToNickname = state.replyingTo?.nickname,
            replyingToText = state.replyingTo?.text?.lineSequence()?.firstOrNull(),
            onCancelReply = { onEvent(ChatState.Event.ReplyCancelled) },
        )
    }
}

@Composable
internal fun ChatMobileDialogsHost(
    state: ChatState.State,
    onEvent: (ChatState.Event) -> Unit,
) {
    if (state.editingMessageId != null) {
        EditMessageMobileDialog(
            text = state.editingText,
            enabled = !state.isMutating,
            onTextChange = { onEvent(ChatState.Event.EditTextChanged(it)) },
            onConfirm = { onEvent(ChatState.Event.EditConfirmed) },
            onDismiss = { onEvent(ChatState.Event.EditCancelled) },
        )
    }

    ChatManagementMobileDialogs(
        showDeleteConfirmation = state.pendingDeleteMessageId != null,
        showClaimConfirmation = state.pendingClaimMessageId != null,
        showBanConfirmation = state.isBanConfirmationVisible,
        isBanned = state.peer?.isBanned == true,
        isMutating = state.isMutating,
        onDeleteConfirm = { onEvent(ChatState.Event.DeleteConfirmed) },
        onDeleteDismiss = { onEvent(ChatState.Event.DeleteDismissed) },
        onClaimConfirm = { onEvent(ChatState.Event.ClaimConfirmed) },
        onClaimDismiss = { onEvent(ChatState.Event.ClaimDismissed) },
        onBanConfirm = { onEvent(ChatState.Event.BanToggleConfirmed) },
        onBanDismiss = { onEvent(ChatState.Event.BanToggleDismissed) },
    )

    if (state.historyMessageId != null) {
        MessageHistoryMobileDialog(
            entries = state.messageHistory,
            isLoading = state.isHistoryLoading,
            hasError = state.hasHistoryError,
            onRetry = { onEvent(ChatState.Event.HistoryRetrySelected) },
            onDismiss = { onEvent(ChatState.Event.HistoryDismissed) },
        )
    }
}
