package su.afk.yummy.tv.feature.account.ui.mobile.usersearch

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.paging.safeItemKey
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.account.ui.mobile.usersearch.view.UserSearchCard
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_user_search
import su.afk.yummy.tv.feature.account.resources.user_search_empty
import su.afk.yummy.tv.feature.account.resources.user_search_error
import su.afk.yummy.tv.feature.account.resources.user_search_hint
import su.afk.yummy.tv.feature.account.resources.user_search_initial
import su.afk.yummy.tv.feature.account.usersearch.UserSearchState
import su.afk.yummy.tv.feature.account.ui.common.android.utils.isEmpty
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSearchMobileScreen(
    state: UserSearchState.State,
    effect: Flow<UserSearchState.Effect>,
    onEvent: (UserSearchState.Event) -> Unit,
) {
    val results = state.results.collectAsLazyPagingItems()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // Автофокус только при первом входе: при возврате из профиля клавиатура не открывается
    var autoFocusDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!autoFocusDone && state.query.isEmpty()) {
            focusRequester.requestFocus()
        }
        autoFocusDone = true
    }

    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.account_user_search),
                onBack = { onEvent(UserSearchState.Event.BackSelected) },
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .mobileContentMaxWidth()
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "search") {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.large,
                    value = state.query,
                    onValueChange = { onEvent(UserSearchState.Event.QueryChanged(it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    label = { Text(stringResource(Res.string.user_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.PersonSearch, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onEvent(UserSearchState.Event.SearchSubmitted)
                        },
                    ),
                )
            }

            when {
                !state.isSearchActive -> item(key = "initial") {
                    MobileMessage(
                        title = stringResource(Res.string.user_search_initial),
                        icon = Icons.Default.PersonSearch,
                        fillMaxSize = false,
                    )
                }

                results.loadState.refresh is LoadState.Loading -> item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        YummyLoadingIndicator()
                    }
                }

                results.loadState.refresh is LoadState.Error -> item(key = "error") {
                    MobileMessage(
                        title = stringResource(Res.string.user_search_error),
                        icon = Icons.Default.PersonSearch,
                        actionLabel = stringResource(CoreRes.string.common_retry),
                        onAction = { results.retry() },
                        fillMaxSize = false,
                    )
                }

                results.itemCount == 0 -> item(key = "empty") {
                    MobileMessage(
                        title = stringResource(Res.string.user_search_empty),
                        icon = Icons.Default.PersonSearch,
                        fillMaxSize = false,
                    )
                }

                else -> items(
                    count = results.itemCount,
                    key = results.safeItemKey("user") { lazyKey("user", it.id) },
                ) { index ->
                    results.getOrNull(index)?.let { item ->
                        UserSearchCard(
                            item = item,
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onEvent(UserSearchState.Event.UserSelected(item.nickname, item.id))
                            },
                        )
                    }
                }
            }

            if (results.loadState.append is LoadState.Loading) {
                item(key = "append_loading") {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        YummyLoadingIndicator()
                    }
                }
            }
            if (results.loadState.append is LoadState.Error) {
                item(key = "append_error") {
                    MobileMessage(
                        title = stringResource(Res.string.user_search_error),
                        icon = Icons.Default.PersonSearch,
                        actionLabel = stringResource(CoreRes.string.common_retry),
                        onAction = { results.retry() },
                        fillMaxSize = false,
                    )
                }
            }
        }
    }
}
