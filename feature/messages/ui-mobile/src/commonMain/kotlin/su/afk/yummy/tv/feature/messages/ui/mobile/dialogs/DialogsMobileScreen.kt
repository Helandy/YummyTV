package su.afk.yummy.tv.feature.messages.ui.mobile.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.StateMessage
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.MobileCompactListPane
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.paging.getOrNull
import su.afk.yummy.tv.core.designsystem.paging.safeItemKey
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.core.designsystem.ui.resources.common_sign_in
import su.afk.yummy.tv.core.utils.lazylist.lazyKey
import su.afk.yummy.tv.feature.messages.dialogs.DialogsState
import su.afk.yummy.tv.feature.messages.resources.Res
import su.afk.yummy.tv.feature.messages.resources.messages_auth_required
import su.afk.yummy.tv.feature.messages.resources.messages_empty
import su.afk.yummy.tv.feature.messages.resources.messages_error
import su.afk.yummy.tv.feature.messages.resources.messages_title
import su.afk.yummy.tv.feature.messages.ui.mobile.view.DialogMobileAvatarItem
import su.afk.yummy.tv.feature.messages.ui.mobile.view.DialogMobileRow
import su.afk.yummy.tv.feature.messages.ui.mobile.view.MessagesScreenLifecycleEffect
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as DesignSystemRes
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogsMobileScreen(
    state: DialogsState.State,
    effect: Flow<DialogsState.Effect>,
    onEvent: (DialogsState.Event) -> Unit,
) {
    val dialogs = state.dialogs.collectAsLazyPagingItems()
    MessagesScreenLifecycleEffect(
        onStarted = { onEvent(DialogsState.Event.ScreenStarted) },
        onStopped = { onEvent(DialogsState.Event.ScreenStopped) },
    )
    // Рядом с открытым чатом граф сужает панель списка: тогда вместо строк — колонка аватарок.
    BoxWithConstraints {
        val isCompact = MobileCompactListPane.isCompact(maxWidth)
        BaseScreen(
            isScroll = false,
            customTopBar = {
                MobileTopBar(
                    title = if (isCompact) "" else stringResource(Res.string.messages_title),
                    onBack = { onEvent(DialogsState.Event.BackSelected) },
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
                    onAction = { onEvent(DialogsState.Event.LoginSelected) },
                    modifier = Modifier.fillMaxSize(),
                )

                else -> PullToRefreshBox(
                    isRefreshing = dialogs.loadState.refresh is LoadState.Loading && dialogs.itemCount > 0,
                    onRefresh = dialogs::refresh,
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .mobileContentMaxWidth()
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (isCompact) 0.dp else 16.dp,
                            top = 12.dp,
                            end = if (isCompact) 0.dp else 16.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when {
                            dialogs.loadState.refresh is LoadState.Loading -> item {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(.7f),
                                    contentAlignment = Alignment.Center,
                                ) { YummyLoadingIndicator() }
                            }

                            dialogs.loadState.refresh is LoadState.Error -> item {
                                StateMessage(
                                    title = stringResource(Res.string.messages_error),
                                    actionLabel = stringResource(DesignSystemRes.string.common_retry),
                                    onAction = dialogs::retry,
                                    fillMaxSize = false,
                                )
                            }

                            dialogs.itemCount == 0 -> item {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(.7f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    StateMessage(
                                        title = stringResource(Res.string.messages_empty),
                                        fillMaxSize = false,
                                    )
                                }
                            }

                            else -> items(
                                count = dialogs.itemCount,
                                key = dialogs.safeItemKey("dialog") { lazyKey("dialog", it.userId) },
                            ) { index ->
                                dialogs.getOrNull(index)?.let { dialog ->
                                    val onClick = {
                                        onEvent(DialogsState.Event.DialogSelected(dialog.userId))
                                    }
                                    if (isCompact) {
                                        DialogMobileAvatarItem(dialog, onClick)
                                    } else {
                                        DialogMobileRow(dialog, onClick)
                                    }
                                }
                            }
                        }
                        if (dialogs.loadState.append is LoadState.Loading) {
                            item {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
}
