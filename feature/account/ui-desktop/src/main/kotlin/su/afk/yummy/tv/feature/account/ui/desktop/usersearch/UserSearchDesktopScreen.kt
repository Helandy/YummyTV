package su.afk.yummy.tv.feature.account.ui.desktop.usersearch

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_user_search
import su.afk.yummy.tv.feature.account.resources.user_search_empty
import su.afk.yummy.tv.feature.account.resources.user_search_error
import su.afk.yummy.tv.feature.account.resources.user_search_hint
import su.afk.yummy.tv.feature.account.resources.user_search_initial
import su.afk.yummy.tv.feature.account.resources.user_search_submit
import su.afk.yummy.tv.feature.account.usersearch.UserSearchState
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun UserSearchDesktopScreen(
    state: UserSearchState.State,
    effect: Flow<UserSearchState.Effect>,
    onEvent: (UserSearchState.Event) -> Unit,
) {
    val results = state.results.collectAsLazyPagingItems()
    BaseDesktopScreen(
        isLoading = state.isSearchActive && results.loadState.refresh is LoadState.Loading && results.itemCount == 0,
        isEmpty =
        state.isSearchActive && results.loadState.refresh !is LoadState.Loading && results.itemCount == 0 &&
            results.loadState.refresh !is LoadState.Error,
        error = if (state.isSearchActive && results.loadState.refresh is LoadState.Error &&
            results.itemCount == 0
        ) {
            stringResource(Res.string.user_search_error)
        } else {
            null
        },
        onRetry = results::retry,
        emptyContent = {
            Text(
                stringResource(
                    if (state.isSearchActive) Res.string.user_search_empty else Res.string.user_search_initial,
                ),
            )
        },
        topBar = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = {
                    onEvent(UserSearchState.Event.BackSelected)
                }, modifier = Modifier.testTag("userSearchBack")) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Text(stringResource(Res.string.account_user_search), style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { onEvent(UserSearchState.Event.QueryChanged(it)) },
                    modifier = Modifier.weight(1f).testTag("userSearchQuery"),
                    label = { Text(stringResource(Res.string.user_search_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onEvent(UserSearchState.Event.SearchSubmitted) }),
                )
                OutlinedButton(onClick = {
                    onEvent(UserSearchState.Event.SearchSubmitted)
                }, modifier = Modifier.testTag("submitUserSearch")) {
                    Text(stringResource(Res.string.user_search_submit))
                }
            }
        },
    ) {
        if (!state.isSearchActive) {
            Text(stringResource(Res.string.user_search_initial), modifier = Modifier.padding(18.dp))
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results.itemCount) { index ->
                    val user = results[index] ?: return@items
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            onEvent(UserSearchState.Event.UserSelected(user.nickname, user.id))
                        }
                            .testTag("userSearchResult_${user.id}").padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        user.avatarUrl?.let {
                            AsyncImage(model = it, contentDescription = null, modifier = Modifier.size(48.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(user.nickname, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "id${user.id}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (results.loadState.append is LoadState.Loading) {
                    item {
                        CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                    }
                }
                if (results.loadState.append is LoadState.Error) {
                    item {
                        TextButton(onClick = results::retry, modifier = Modifier.testTag("retryUserSearchPage")) {
                            Text(stringResource(Res.string.user_search_error))
                        }
                    }
                }
            }
        }
    }
}
