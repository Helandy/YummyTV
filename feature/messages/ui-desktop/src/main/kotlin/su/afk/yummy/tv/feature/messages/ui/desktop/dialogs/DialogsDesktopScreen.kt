package su.afk.yummy.tv.feature.messages.ui.desktop.dialogs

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.feature.messages.dialogs.DialogsState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_auth_required
import su.afk.yummy.tv.feature.messages.resources.messages_empty
import su.afk.yummy.tv.feature.messages.resources.messages_error
import su.afk.yummy.tv.feature.messages.resources.messages_global_chat
import su.afk.yummy.tv.feature.messages.resources.messages_title
import su.afk.yummy.tv.feature.messages.resources.messages_unknown_user
import su.afk.yummy.tv.feature.messages.resources.messages_unread_count

@Composable
fun DialogsDesktopScreen(
    state: DialogsState.State,
    effect: Flow<DialogsState.Effect>,
    onEvent: (DialogsState.Event) -> Unit,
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
                            Modifier.fillMaxWidth().clickable { onEvent(DialogsState.Event.DialogSelected(dialog.userId, dialog.nickname, dialog.avatarUrl)) }.testTag("dialog_${dialog.userId}").padding(10.dp),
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
