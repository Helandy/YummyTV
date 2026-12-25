@file:OptIn(ExperimentalLayoutApi::class)

package su.afk.yummy.tv.feature.account.ui.tv.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.locals.LocalMainMenuFocusRequester
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester
import su.afk.yummy.tv.core.designsystem.permissions.rememberLocalNetworkPermissionGate
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AccountRemoveConfirmDialog
import su.afk.yummy.tv.feature.account.notifications.NotificationsState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_reauthenticate_viewer
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer
import su.afk.yummy.tv.feature.account.ui.tv.utils.LocalAccountTvActiveDestination
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountBusyOverlay
import su.afk.yummy.tv.feature.account.ui.tv.view.hub.AccountHubPanel
import su.afk.yummy.tv.feature.account.ui.tv.view.auth.LocalAuthPanel
import su.afk.yummy.tv.feature.account.ui.tv.view.auth.LocalNetworkPermissionTvDialog
import su.afk.yummy.tv.feature.account.ui.tv.view.auth.LoginPanel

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
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current
    val mainMenuFocusRequester = LocalMainMenuFocusRequester.current
    val isActiveDestination = LocalAccountTvActiveDestination.current

    // Экран снова активен (вернулись из подэкрана) — перечитываем уведомления по TTL.
    LaunchedEffect(isActiveDestination) {
        if (isActiveDestination && !addingAccount) {
            onEvent(AccountState.Event.ScreenShown)
            onNotificationsEvent(NotificationsState.Event.ScreenShown)
        }
    }
    val scope = rememberCoroutineScope()
    // Панель входа сама разруливает DPAD-влево между своими кнопками.
    var isLoginPanelHandlingLeft by remember { mutableStateOf(false) }
    // Панель QR уже показывали — при возврате к входу фокус на кнопку «Войти с телефона».
    var returnFocusToLocalAuth by remember { mutableStateOf(false) }
    var wasShowingLogin by remember { mutableStateOf(showLogin) }

    fun shouldOpenMainMenuFromLeft(): Boolean =
        showLogin && !isSignInBusy && !isLoginPanelHandlingLeft

    fun requestMainMenuFocus(): Boolean {
        val requester = mainMenuFocusRequester ?: return false
        scope.launch { requestFocusUntilTimeout(requester) }
        return true
    }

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

    /** Старт и перевыпуск PIN одинаково упираются в разрешение — пускаем их через гейт. */
    fun requestLocalAuth(event: AccountState.Event) {
        awaitingPermissionEvent = event
        permissionGate.start()
    }

    fun onLoginEvent(event: AccountState.Event) {
        when (event) {
            AccountState.Event.StartLocalAuthServerSelected -> requestLocalAuth(event)
            else -> onEvent(event)
        }
    }

    DisposableEffect(preferredFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(preferredFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }

    // Вне TvMainScaffold никто не вызывает requestFocus на preferredFocusRequester — делаем сами.
    LaunchedEffect(addingAccount, state.isSessionResolved, state.isLogoutInProgress, isLocalAuthShown) {
        if (addingAccount &&
            state.isSessionResolved &&
            !state.isLogoutInProgress &&
            (isLocalAuthShown || !returnFocusToLocalAuth)
        ) {
            requestFocusUntilTimeout(preferredFocusRequester)
        }
    }

    // Встроенный вход завершился: панель входа ушла, отдаём фокус на активный таб профиля.
    LaunchedEffect(showLogin, state.isSessionResolved, state.isLogoutInProgress, isActiveDestination) {
        if (wasShowingLogin &&
            !showLogin &&
            !addingAccount &&
            isActiveDestination &&
            state.isSessionResolved &&
            !state.isLogoutInProgress
        ) {
            requestFocusUntilTimeout(preferredFocusRequester)
        }
        wasShowingLogin = showLogin
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (addingAccount) Modifier.tvBackKeyForwarding() else Modifier)
            .onPreviewKeyEvent { event ->
                if ((addingAccount || isSignInBusy) && event.key == Key.Escape) {
                    if (event.type == KeyEventType.KeyDown) goBack()
                    return@onPreviewKeyEvent true
                }
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (event.key != Key.DirectionLeft) return@onPreviewKeyEvent false
                if (!shouldOpenMainMenuFromLeft()) return@onPreviewKeyEvent false
                requestMainMenuFocus()
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (event.key != Key.DirectionLeft) return@onKeyEvent false
                if (!shouldOpenMainMenuFromLeft()) return@onKeyEvent false
                requestMainMenuFocus()
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = TvScreenPadding.Vertical),
        ) {
            if (!state.isSessionResolved || state.isLogoutInProgress) {
                // Пока не пришёл первый снапшот сессии, не мигаем панелью входа авторизованному пользователю.
                TvLoadingScreen()
            } else if (showLogin) {
                if (isLocalAuthShown) {
                    SideEffect { returnFocusToLocalAuth = true }
                    LocalAuthPanel(
                        state = state.localAuthServerState,
                        onBack = { onEvent(AccountState.Event.StopLocalAuthServerSelected) },
                        onRefreshPin = {
                            requestLocalAuth(AccountState.Event.RefreshLocalAuthPinSelected)
                        },
                        initialFocusRequester = preferredFocusRequester,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    LoginPanel(
                        state = state,
                        onEvent = ::onLoginEvent,
                        initialFocusRequester = preferredFocusRequester,
                        onHandlesDirectionLeftChanged = { isLoginPanelHandlingLeft = it },
                        focusLocalAuthOnStart = returnFocusToLocalAuth,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            } else {
                AccountHubPanel(
                    state = state,
                    notificationsState = notificationsState,
                    onEvent = onEvent,
                    onNotificationsEvent = onNotificationsEvent,
                    initialFocusRequester = preferredFocusRequester,
                    isActiveDestination = isActiveDestination,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            var confirmRemoveRejected by remember { mutableStateOf(false) }
            if (addingAccount && rejectedAccountName != null) {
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
