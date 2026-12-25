package su.afk.yummy.tv.feature.messages.ui.mobile.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.StateMessage
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.isInListDetailPane
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.designsystem.ui.resources.common_sign_in
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatManagementMobileDialogs
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatMessageMobileBubble
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatMobileActionsMenu
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatMobileComposer
import su.afk.yummy.tv.feature.messages.ui.mobile.view.DialogMobileAvatar
import su.afk.yummy.tv.feature.messages.ui.mobile.view.EditMessageMobileDialog
import su.afk.yummy.tv.feature.messages.ui.mobile.view.MessageHistoryMobileDialog
import su.afk.yummy.tv.feature.messages.ui.mobile.view.MessagesScreenLifecycleEffect
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_auth_required
import su.afk.yummy.tv.feature.messages.resources.messages_ban_failed
import su.afk.yummy.tv.feature.messages.resources.messages_banned_notice
import su.afk.yummy.tv.feature.messages.resources.messages_chat_empty
import su.afk.yummy.tv.feature.messages.resources.messages_chat_error
import su.afk.yummy.tv.feature.messages.resources.messages_claim_failed
import su.afk.yummy.tv.feature.messages.resources.messages_claim_sent
import su.afk.yummy.tv.feature.messages.resources.messages_delete_failed
import su.afk.yummy.tv.feature.messages.resources.messages_edit_failed
import su.afk.yummy.tv.feature.messages.resources.messages_global_chat
import su.afk.yummy.tv.feature.messages.resources.messages_read_failed
import su.afk.yummy.tv.feature.messages.resources.messages_restore_failed
import su.afk.yummy.tv.feature.messages.resources.messages_send_failed
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMobileScreen(
    state: ChatState.State,
    effect: Flow<ChatState.Effect>,
    onEvent: (ChatState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var previousLastMessageId by rememberSaveable { mutableIntStateOf(0) }
    var highlightedMessageId by remember { mutableStateOf<Int?>(null) }
    MessagesScreenLifecycleEffect(
        onStarted = { onEvent(ChatState.Event.ScreenStarted) },
        onStopped = { onEvent(ChatState.Event.ScreenStopped) },
    )

    fun scrollToMessage(messageId: Int) {
        val index = state.messages.indexOfFirst { it.id == messageId }
        if (index >= 0) {
            val leadingItems = if (state.isLoadingOlder) 1 else 0
            coroutineScope.launch { listState.animateScrollToItem(index + leadingItems) }
            highlightedMessageId = messageId
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1200)
            highlightedMessageId = null
        }
    }

    effect.collectAsEffect { item ->
        if (item is ChatState.Effect.ShowMessage) {
            val message = when (item.type) {
                ChatState.MessageType.SEND_FAILED -> Res.string.messages_send_failed
                ChatState.MessageType.EDIT_FAILED -> Res.string.messages_edit_failed
                ChatState.MessageType.READ_FAILED -> Res.string.messages_read_failed
                ChatState.MessageType.DELETE_FAILED -> Res.string.messages_delete_failed
                ChatState.MessageType.RESTORE_FAILED -> Res.string.messages_restore_failed
                ChatState.MessageType.CLAIM_FAILED -> Res.string.messages_claim_failed
                ChatState.MessageType.CLAIM_SENT -> Res.string.messages_claim_sent
                ChatState.MessageType.BAN_FAILED -> Res.string.messages_ban_failed
            }
            showToast(getString(message))
        }
    }
    LaunchedEffect(listState, state.canLoadOlder) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { first ->
                if (first == 0 && state.canLoadOlder) {
                    onEvent(ChatState.Event.LoadOlderSelected)
                }
            }
    }
    LaunchedEffect(state.messages.lastOrNull()?.id) {
        val lastMessageId = state.messages.lastOrNull()?.id ?: 0
        val visibleLastIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        val wasNearBottom = previousLastMessageId == 0 ||
            visibleLastIndex >= state.messages.lastIndex - 3
        if (lastMessageId != previousLastMessageId && state.messages.isNotEmpty() && wasNearBottom) {
            listState.scrollToItem(state.messages.lastIndex)
        }
        previousLastMessageId = lastMessageId
    }

    BaseScreen(
        isScroll = false,
        customTopBar = {
            val title = state.peer?.nickname?.takeIf { it.isNotBlank() }
                ?: state.fallbackNickname.takeIf { it.isNotBlank() }
                ?: if (state.userId == 0) {
                    stringResource(Res.string.messages_global_chat)
                } else {
                    stringResource(Res.string.messages_unknown_user, state.userId)
                }
            MobileTopBar(
                title = title,
                onBack = { onEvent(ChatState.Event.BackSelected) }.takeUnless { isInListDetailPane() },
                titleLeading = {
                    DialogMobileAvatar(
                        avatarUrl = state.peer?.avatarUrl?.takeIf { it.isNotBlank() } ?: state.fallbackAvatarUrl,
                        name = title,
                        size = 34.dp,
                        initialStyle = MaterialTheme.typography.titleSmall,
                    )
                },
                actions = {
                    state.peer?.let { peer ->
                        ChatMobileActionsMenu(
                            isBanned = peer.isBanned,
                            enabled = !state.isMutating,
                            onBanToggle = { onEvent(ChatState.Event.BanToggleSelected) },
                        )
                    }
                },
            )
        },
    ) {
        when {
            !state.isAuthResolved -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                YummyLoadingIndicator()
            }

            !state.isAuthorized -> StateMessage(
                title = stringResource(Res.string.messages_auth_required),
                actionLabel = stringResource(DesignSystemRes.string.common_sign_in),
                onAction = { onEvent(ChatState.Event.LoginSelected) },
                modifier = Modifier.fillMaxSize(),
            )

            else -> Column(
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
                        state.isLoading -> Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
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
                            modifier = Modifier
                                .mobileContentMaxWidth()
                                .fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                top = 12.dp,
                                end = 12.dp,
                                bottom = 12.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.isLoadingOlder) {
                                item(key = "older_loading") {
                                    Box(
                                        Modifier.fillParentMaxWidth(),
                                        contentAlignment = Alignment.Center,
                                    ) {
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
                                    onReplyClick = { id -> scrollToMessage(id) },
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
    }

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
