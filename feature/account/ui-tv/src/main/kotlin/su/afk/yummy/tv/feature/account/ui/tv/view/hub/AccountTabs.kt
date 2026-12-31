package su.afk.yummy.tv.feature.account.ui.tv.view.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_tab_notifications
import su.afk.yummy.tv.feature.account.resources.account_tab_stats
@Composable
internal fun AccountTabs(
    selected: AccountState.AccountTab,
    onSelected: (AccountState.AccountTab) -> Unit,
    statsFocusRequester: FocusRequester,
    notificationsFocusRequester: FocusRequester,
    selectedTabAliasFocusRequester: FocusRequester? = null,
    unreadCount: Int = 0,
    upFocusRequester: FocusRequester? = null,
    onDirectionUp: (() -> Boolean)? = null,
    contentFocusRequester: FocusRequester? = null,
    onContentRequested: (() -> Boolean)? = null,
    modifier: Modifier = Modifier,
) {
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val scope = rememberCoroutineScope()

    fun requestMainMenuFocus(): Boolean {
        val requester = mainMenuFocusRequester ?: return false
        scope.launch { requestFocusUntilTimeout(requester) }
        return true
    }

    fun activateTab(tab: AccountState.AccountTab) {
        onSelected(tab)
        val handled = onContentRequested?.invoke() ?: false
        if (!handled) {
            contentFocusRequester?.let { runCatching { it.requestFocus() } }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AccountTabButton(
                label = stringResource(Res.string.account_tab_stats),
                icon = Icons.Filled.QueryStats,
                selected = selected == AccountState.AccountTab.STATS,
                onClick = { activateTab(AccountState.AccountTab.STATS) },
                modifier = Modifier
                    .focusRequester(statsFocusRequester)
                    .then(
                        if (selected == AccountState.AccountTab.STATS && selectedTabAliasFocusRequester != null) {
                            Modifier.focusRequester(selectedTabAliasFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .accountTabFocus(
                        upFocusRequester = upFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        leftFocusRequester = mainMenuFocusRequester,
                        rightFocusRequester = notificationsFocusRequester,
                        onDirectionUp = onDirectionUp,
                        onDirectionLeft = ::requestMainMenuFocus,
                        onFocusSelected = { onSelected(AccountState.AccountTab.STATS) },
                        onActivated = { activateTab(AccountState.AccountTab.STATS) },
                    ),
            )
            AccountTabButton(
                label = stringResource(Res.string.account_tab_notifications),
                icon = Icons.Filled.Notifications,
                badgeCount = unreadCount,
                selected = selected == AccountState.AccountTab.NOTIFICATIONS,
                onClick = { activateTab(AccountState.AccountTab.NOTIFICATIONS) },
                modifier = Modifier
                    .focusRequester(notificationsFocusRequester)
                    .then(
                        if (selected == AccountState.AccountTab.NOTIFICATIONS &&
                            selectedTabAliasFocusRequester != null
                        ) {
                            Modifier.focusRequester(selectedTabAliasFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .accountTabFocus(
                        upFocusRequester = upFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        leftFocusRequester = statsFocusRequester,
                        rightFocusRequester = null,
                        onDirectionUp = onDirectionUp,
                        onDirectionLeft = null,
                        onFocusSelected = { onSelected(AccountState.AccountTab.NOTIFICATIONS) },
                        onActivated = { activateTab(AccountState.AccountTab.NOTIFICATIONS) },
                    ),
            )
        }
    }
}

private fun Modifier.accountTabFocus(
    upFocusRequester: FocusRequester?,
    contentFocusRequester: FocusRequester?,
    leftFocusRequester: FocusRequester?,
    rightFocusRequester: FocusRequester?,
    onDirectionUp: (() -> Boolean)?,
    onDirectionLeft: (() -> Boolean)?,
    onFocusSelected: () -> Unit,
    onActivated: () -> Unit,
): Modifier = this
    .focusProperties {
        upFocusRequester?.let { up = it }
        contentFocusRequester?.let { down = it }
        leftFocusRequester?.let { left = it }
        rightFocusRequester?.let { right = it }
    }
    .onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionUp -> {
                onDirectionUp?.invoke()
                    ?: upFocusRequester?.let { runCatching { it.requestFocus() }.isSuccess }
                    ?: false
            }

            Key.DirectionLeft -> {
                onDirectionLeft?.invoke() ?: leftFocusRequester?.let {
                    runCatching { it.requestFocus() }.isSuccess
                } ?: false
            }

            Key.DirectionRight -> {
                rightFocusRequester?.let { runCatching { it.requestFocus() } }
                true
            }

            Key.DirectionDown, Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                onActivated()
                true
            }

            else -> false
        }
    }
    .onFocusChanged {
        if (it.isFocused) onFocusSelected()
    }
