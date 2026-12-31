@file:OptIn(ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.permissions.rememberLocalNetworkPermissionGate
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.ui.tv.utils.LocalAccountTvActiveDestination
import su.afk.yummy.tv.feature.account.ui.tv.view.auth.LocalNetworkPermissionTvDialog
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountBusyOverlay
import su.afk.yummy.tv.feature.account.ui.tv.view.screen.AccountTvBodyContent
import su.afk.yummy.tv.feature.account.ui.tv.view.screen.AccountTvFocusEffects
import su.afk.yummy.tv.feature.account.ui.tv.view.screen.AccountTvRejectedViewerBanner
import su.afk.yummy.tv.feature.account.ui.tv.view.screen.accountTvScreenKeyEvents

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun AccountTvScreenDefaultPreview() = ScreenPreviewTheme {
    AccountTvScreen(AccountState.State(isSessionResolved = true), NotificationsState.State(), emptyFlow(), {}, {})
}

@Composable
fun AccountTvScreen(
    state: AccountState.State,
    notificationsState: NotificationsState.State,
    effect: Flow<AccountState.Effect>,
    onEvent: (AccountState.Event) -> Unit,
    onNotificationsEvent: (NotificationsState.Event) -> Unit,
    addingAccount: Boolean = false,
    rejectedAccountName: String? = null,
    onRemoveRejectedAccount: (() -> Unit)? = null,
    onCancelAddAccount: () -> Unit = {},
) {
    val showLogin = addingAccount || !state.isSignedIn
    val isLocalAuthShown = showLogin && state.localAuthServerState != LocalAuthServerState.Idle
    val isSignInBusy = showLogin &&
        (state.isLoading || state.localAuthServerState == LocalAuthServerState.Transferring)

    // Пульт «Назад» на панели QR закрывает её, как и кнопка «Назад» на самой панели.
    // Во время входа/передачи сессии Back блокируется, чтобы пользователь не ушёл с экрана.
    fun goBack() {
        if (isSignInBusy) return
        if (addingAccount && !isLocalAuthShown) {
            onCancelAddAccount()
            return
        }
        onEvent(
            if (isLocalAuthShown) {
                AccountState.Event.StopLocalAuthServerSelected
            } else {
                AccountState.Event.BackSelected
            },
        )
    }
    BackHandler(onBack = ::goBack)

    val horizontalPadding = if (!showLogin) 32.dp else TvScreenPadding.Horizontal
    val preferredFocusRequester = remember { FocusRequester() }
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val isActiveDestination = LocalAccountTvActiveDestination.current
    val scope = rememberCoroutineScope()
    // Панель входа сама разруливает DPAD-влево между своими кнопками.
    var isLoginPanelHandlingLeft by remember { mutableStateOf(false) }
    // Панель QR уже показывали — при возврате к входу фокус на кнопку «Войти с телефона».
    var returnFocusToLocalAuth by remember { mutableStateOf(false) }

    // Без ACCESS_LOCAL_NETWORK (Android 16+) NSD молча не стартует, поэтому спрашиваем заранее
    // и сначала объясняем, зачем приложению локальная сеть.
    var awaitingPermissionEvent by remember { mutableStateOf<AccountState.Event?>(null) }
    val permissionGate = rememberLocalNetworkPermissionGate(
        onGranted = {
            awaitingPermissionEvent?.let(onEvent)
            awaitingPermissionEvent = null
        },
        onDenied = {
            awaitingPermissionEvent = null
            onEvent(AccountState.Event.LocalAuthPermissionDenied)
        },
    )

    fun requestLocalAuth(event: AccountState.Event) {
        awaitingPermissionEvent = event
        permissionGate.start()
    }

    AccountTvFocusEffects(
        addingAccount = addingAccount,
        showLogin = showLogin,
        isLocalAuthShown = isLocalAuthShown,
        returnFocusToLocalAuth = returnFocusToLocalAuth,
        isSessionResolved = state.isSessionResolved,
        isLogoutInProgress = state.isLogoutInProgress,
        isActiveDestination = isActiveDestination,
        preferredFocusRequester = preferredFocusRequester,
        onEvent = onEvent,
        onNotificationsEvent = onNotificationsEvent,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (addingAccount) Modifier.tvBackKeyForwarding() else Modifier)
            .accountTvScreenKeyEvents(
                addingAccount = addingAccount,
                isSignInBusy = isSignInBusy,
                onGoBack = ::goBack,
                onLeftToMainMenu = {
                    val requester = mainMenuFocusRequester
                    val canLeaveLogin = showLogin && !isSignInBusy && !isLoginPanelHandlingLeft
                    if (canLeaveLogin && requester != null) {
                        scope.launch { requestFocusUntilTimeout(requester) }
                        true
                    } else {
                        false
                    }
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = TvScreenPadding.Vertical),
        ) {
            AccountTvBodyContent(
                state = state,
                notificationsState = notificationsState,
                showLogin = showLogin,
                isLocalAuthShown = isLocalAuthShown,
                isActiveDestination = isActiveDestination,
                returnFocusToLocalAuth = returnFocusToLocalAuth,
                preferredFocusRequester = preferredFocusRequester,
                onMarkLocalAuthShown = { returnFocusToLocalAuth = true },
                onHandlesDirectionLeftChanged = { isLoginPanelHandlingLeft = it },
                onLoginEvent = { event ->
                    if (event == AccountState.Event.StartLocalAuthServerSelected) {
                        requestLocalAuth(event)
                    } else {
                        onEvent(event)
                    }
                },
                onRefreshPin = { requestLocalAuth(AccountState.Event.RefreshLocalAuthPinSelected) },
                onEvent = onEvent,
                onNotificationsEvent = onNotificationsEvent,
            )

            if (addingAccount && rejectedAccountName != null) {
                AccountTvRejectedViewerBanner(
                    rejectedAccountName = rejectedAccountName,
                    onRemoveRejectedAccount = onRemoveRejectedAccount,
                )
            }

            LocalNetworkPermissionTvDialog(
                step = permissionGate.step,
                onConfirm = permissionGate::confirm,
                onOpenSettings = permissionGate::openSettings,
                onDismiss = permissionGate::dismiss,
            )
        }

        if (isSignInBusy) {
            AccountBusyOverlay()
        }
    }
}
