package su.afk.yummy.tv.feature.account.ui.tv.view.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_reauthenticate_viewer
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AccountRemoveConfirmDialog
import su.afk.yummy.tv.feature.account.ui.tv.view.auth.LocalAuthPanel
import su.afk.yummy.tv.feature.account.ui.tv.view.auth.LoginPanel
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction
import su.afk.yummy.tv.feature.account.ui.tv.view.hub.AccountHubPanel

@Composable
internal fun BoxScope.AccountTvBodyContent(
    state: AccountState.State,
    notificationsState: NotificationsState.State,
    showLogin: Boolean,
    isLocalAuthShown: Boolean,
    isActiveDestination: Boolean,
    returnFocusToLocalAuth: Boolean,
    preferredFocusRequester: FocusRequester,
    onMarkLocalAuthShown: () -> Unit,
    onHandlesDirectionLeftChanged: (Boolean) -> Unit,
    onLoginEvent: (AccountState.Event) -> Unit,
    onRefreshPin: () -> Unit,
    onEvent: (AccountState.Event) -> Unit,
    onNotificationsEvent: (NotificationsState.Event) -> Unit,
) {
    when {
        // Пока не пришёл первый снапшот сессии, не мигаем панелью входа авторизованному пользователю.
        !state.isSessionResolved || state.isLogoutInProgress -> TvLoadingScreen()
        showLogin && isLocalAuthShown -> {
            SideEffect { onMarkLocalAuthShown() }
            LocalAuthPanel(
                state = state.localAuthServerState,
                onBack = { onEvent(AccountState.Event.StopLocalAuthServerSelected) },
                onRefreshPin = onRefreshPin,
                initialFocusRequester = preferredFocusRequester,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        showLogin -> LoginPanel(
            state = state,
            onEvent = onLoginEvent,
            initialFocusRequester = preferredFocusRequester,
            onHandlesDirectionLeftChanged = onHandlesDirectionLeftChanged,
            focusLocalAuthOnStart = returnFocusToLocalAuth,
            modifier = Modifier.align(Alignment.Center),
        )

        else -> AccountHubPanel(
            state = state,
            notificationsState = notificationsState,
            onEvent = onEvent,
            onNotificationsEvent = onNotificationsEvent,
            initialFocusRequester = preferredFocusRequester,
            isActiveDestination = isActiveDestination,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
internal fun BoxScope.AccountTvRejectedViewerBanner(
    rejectedAccountName: String,
    onRemoveRejectedAccount: (() -> Unit)?,
) {
    var confirmRemoveRejected by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.align(Alignment.TopCenter),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.account_reauthenticate_viewer, rejectedAccountName),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (onRemoveRejectedAccount != null) {
            AccountAction(
                label = stringResource(Res.string.account_remove_viewer),
                onClick = { confirmRemoveRejected = true },
            )
        }
    }
    if (confirmRemoveRejected && onRemoveRejectedAccount != null) {
        AccountRemoveConfirmDialog(
            nickname = rejectedAccountName,
            isTelevision = true,
            onConfirm = {
                confirmRemoveRejected = false
                onRemoveRejectedAccount()
            },
            onDismiss = { confirmRemoveRejected = false },
        )
    }
}
