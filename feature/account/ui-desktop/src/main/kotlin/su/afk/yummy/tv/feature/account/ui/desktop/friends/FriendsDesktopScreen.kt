package su.afk.yummy.tv.feature.account.ui.desktop.friends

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.feature.account.friends.FriendsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_notification_type_message
import su.afk.yummy.tv.feature.account.resources.account_user_search
import su.afk.yummy.tv.feature.account.resources.friends_empty_description
import su.afk.yummy.tv.feature.account.resources.friends_empty_title
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_friends
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun FriendsDesktopScreen(
    state: FriendsState.State,
    effect: Flow<FriendsState.Effect>,
    onEvent: (FriendsState.Event) -> Unit,
) {
    val friends = state.friends.collectAsLazyPagingItems()
    BaseDesktopScreen(
        isLoading = friends.loadState.refresh is LoadState.Loading && friends.itemCount == 0,
        isEmpty = friends.loadState.refresh !is LoadState.Loading &&
            friends.itemCount == 0 &&
            friends.loadState.refresh !is LoadState.Error,
        error = if (friends.loadState.refresh is LoadState.Error &&
            friends.itemCount == 0
        ) {
            stringResource(DesktopRes.string.desktop_error)
        } else {
            null
        },
        onRetry = friends::retry,
        emptyContent = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(Res.string.friends_empty_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.friends_empty_description), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = {
                    onEvent(FriendsState.Event.UserSearchSelected)
                }) { Text(stringResource(Res.string.account_user_search)) }
            }
        },
        topBar = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        onEvent(FriendsState.Event.BackSelected)
                    }, modifier = Modifier.testTag("friendsBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(
                        stringResource(Res.string.user_profile_tab_friends),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                if (state.isOwnList) {
                    TextButton(onClick = {
                        onEvent(FriendsState.Event.MessagesSelected)
                    }, modifier = Modifier.testTag("friendsMessages")) {
                        Text(stringResource(Res.string.account_notification_type_message))
                    }
                }
                TextButton(onClick = {
                    onEvent(FriendsState.Event.UserSearchSelected)
                }, modifier = Modifier.testTag("friendsSearch")) {
                    Text(stringResource(Res.string.account_user_search))
                }
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(friends.itemCount) { index ->
                val friend = friends[index] ?: return@items
                Row(
                    Modifier.fillMaxWidth().clickable { onEvent(FriendsState.Event.FriendSelected(friend.id)) }
                        .testTag("friend_${friend.id}").padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    friend.avatarUrl?.let {
                        AsyncImage(model = it, contentDescription = null, modifier = Modifier.size(48.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(friend.nickname, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (friends.loadState.append is LoadState.Loading) {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                }
            }
            if (friends.loadState.append is LoadState.Error) {
                item {
                    TextButton(onClick = friends::retry, modifier = Modifier.testTag("retryFriendsPage")) {
                        Text(stringResource(DesktopRes.string.desktop_retry))
                    }
                }
            }
        }
    }
}
