package su.afk.yummy.tv.feature.messages.ui.desktop.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.feature.messages.chat.ChatState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_auth_required
import su.afk.yummy.tv.feature.messages.resources.messages_ban
import su.afk.yummy.tv.feature.messages.resources.messages_banned_notice
import su.afk.yummy.tv.feature.messages.resources.messages_chat_error
import su.afk.yummy.tv.feature.messages.resources.messages_global_chat
import su.afk.yummy.tv.feature.messages.resources.messages_unban
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user
import su.afk.yummy.tv.feature.messages.ui.desktop.view.chat.ChatDesktopDialogs
import su.afk.yummy.tv.feature.messages.ui.desktop.view.chat.ChatDesktopMessagesBody
import su.afk.yummy.tv.feature.messages.ui.desktop.view.messageNotice
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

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

    ChatDesktopDialogs(state = state, onEvent = onEvent)

    val showInitialError = state.isAuthResolved && state.isAuthorized && state.hasLoadError
    BaseDesktopScreen(
        isLoading = !state.isAuthResolved || (state.isAuthorized && state.isLoading && state.messages.isEmpty()),
        error = if (showInitialError && state.messages.isEmpty()) {
            stringResource(Res.string.messages_chat_error)
        } else {
            null
        },
        onRetry = { onEvent(ChatState.Event.RefreshSelected) },
        topBar = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { onEvent(ChatState.Event.BackSelected) },
                        modifier = Modifier.testTag("chatBack"),
                    ) { Text(stringResource(DesktopRes.string.desktop_back)) }
                    Column {
                        Text(peerName, style = MaterialTheme.typography.headlineSmall)
                        notice?.let {
                            Text(
                                stringResource(messageNotice(it)),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                if (state.userId != GLOBAL_CHAT_USER_ID && state.isAuthorized) {
                    TextButton(
                        onClick = { onEvent(ChatState.Event.BanToggleSelected) },
                        modifier = Modifier.testTag("toggleDialogBan"),
                    ) {
                        Text(
                            stringResource(
                                if (state.peer?.isBanned == true) {
                                    Res.string.messages_unban
                                } else {
                                    Res.string.messages_ban
                                },
                            ),
                        )
                    }
                }
            }
        },
    ) {
        when {
            !state.isAuthResolved -> CircularProgressIndicator()
            !state.isAuthorized -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(Res.string.messages_auth_required))
                Button(
                    onClick = { onEvent(ChatState.Event.LoginSelected) },
                    modifier = Modifier.testTag("chatLogin"),
                ) { Text(stringResource(DesktopRes.string.account_sign_in)) }
            }

            state.peer?.isBanned == true && state.currentUserId == state.userId -> Text(
                stringResource(Res.string.messages_banned_notice),
                modifier = Modifier.padding(16.dp),
            )

            else -> ChatDesktopMessagesBody(state = state, onEvent = onEvent)
        }
    }
}
