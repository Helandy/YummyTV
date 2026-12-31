package su.afk.yummy.tv.feature.messages.ui.mobile.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.StateMessage
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.isInListDetailPane
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.core.designsystem.ui.resources.common_sign_in
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_auth_required
import su.afk.yummy.tv.feature.messages.resources.messages_global_chat
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user
import su.afk.yummy.tv.feature.messages.ui.mobile.mapper.toMessageStringRes
import su.afk.yummy.tv.feature.messages.ui.mobile.view.ChatMobileActionsMenu
import su.afk.yummy.tv.feature.messages.ui.mobile.view.DialogMobileAvatar
import su.afk.yummy.tv.feature.messages.ui.mobile.view.MessagesScreenLifecycleEffect
import su.afk.yummy.tv.feature.messages.ui.mobile.view.chat.ChatMobileAuthorizedBody
import su.afk.yummy.tv.feature.messages.ui.mobile.view.chat.ChatMobileDialogsHost
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes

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

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1200)
            highlightedMessageId = null
        }
    }

    effect.collectAsEffect { item ->
        if (item is ChatState.Effect.ShowMessage) {
            showToast(getString(item.type.toMessageStringRes()))
        }
    }
    LaunchedEffect(listState, state.canLoadOlder) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { first ->
                if (first == 0 && state.canLoadOlder) onEvent(ChatState.Event.LoadOlderSelected)
            }
    }
    LaunchedEffect(state.messages.lastOrNull()?.id) {
        val lastMessageId = state.messages.lastOrNull()?.id ?: 0
        val visibleLastIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        val wasNearBottom = previousLastMessageId == 0 || visibleLastIndex >= state.messages.lastIndex - 3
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
            !state.isAuthResolved -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                YummyLoadingIndicator()
            }

            !state.isAuthorized -> StateMessage(
                title = stringResource(Res.string.messages_auth_required),
                actionLabel = stringResource(DesignSystemRes.string.common_sign_in),
                onAction = { onEvent(ChatState.Event.LoginSelected) },
                modifier = Modifier.fillMaxSize(),
            )

            else -> ChatMobileAuthorizedBody(
                state = state,
                listState = listState,
                highlightedMessageId = highlightedMessageId,
                onScrollToMessage = { messageId ->
                    val index = state.messages.indexOfFirst { it.id == messageId }
                    if (index >= 0) {
                        val leadingItems = if (state.isLoadingOlder) 1 else 0
                        coroutineScope.launch { listState.animateScrollToItem(index + leadingItems) }
                        highlightedMessageId = messageId
                    }
                },
                onEvent = onEvent,
            )
        }
    }

    ChatMobileDialogsHost(state = state, onEvent = onEvent)
}
