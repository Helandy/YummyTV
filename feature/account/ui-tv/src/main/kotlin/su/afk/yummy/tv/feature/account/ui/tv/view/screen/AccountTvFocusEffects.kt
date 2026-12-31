package su.afk.yummy.tv.feature.account.ui.tv.view.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.notifications.NotificationsState

@Composable
internal fun AccountTvFocusEffects(
    addingAccount: Boolean,
    showLogin: Boolean,
    isLocalAuthShown: Boolean,
    returnFocusToLocalAuth: Boolean,
    isSessionResolved: Boolean,
    isLogoutInProgress: Boolean,
    isActiveDestination: Boolean,
    preferredFocusRequester: FocusRequester,
    onEvent: (AccountState.Event) -> Unit,
    onNotificationsEvent: (NotificationsState.Event) -> Unit,
) {
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current
    var wasShowingLogin by remember { mutableStateOf(showLogin) }

    // Экран снова активен (вернулись из подэкрана) — перечитываем уведомления по TTL.
    LaunchedEffect(isActiveDestination) {
        if (isActiveDestination && !addingAccount) {
            onEvent(AccountState.Event.ScreenShown)
            onNotificationsEvent(NotificationsState.Event.ScreenShown)
        }
    }

    DisposableEffect(preferredFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(preferredFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }

    // Вне TvMainScaffold никто не вызывает requestFocus на preferredFocusRequester — делаем сами.
    LaunchedEffect(addingAccount, isSessionResolved, isLogoutInProgress, isLocalAuthShown) {
        val sessionReady = isSessionResolved && !isLogoutInProgress
        val canFocusAddAccount = isLocalAuthShown || !returnFocusToLocalAuth
        if (addingAccount && sessionReady && canFocusAddAccount) {
            requestFocusUntilTimeout(preferredFocusRequester)
        }
    }

    // Встроенный вход завершился: панель входа ушла, отдаём фокус на активный таб профиля.
    LaunchedEffect(showLogin, isSessionResolved, isLogoutInProgress, isActiveDestination) {
        val loginJustClosed = wasShowingLogin && !showLogin && !addingAccount
        val canFocusProfile = isActiveDestination && isSessionResolved && !isLogoutInProgress
        if (loginJustClosed && canFocusProfile) {
            requestFocusUntilTimeout(preferredFocusRequester)
        }
        wasShowingLogin = showLogin
    }
}

internal fun Modifier.accountTvScreenKeyEvents(
    addingAccount: Boolean,
    isSignInBusy: Boolean,
    onGoBack: () -> Unit,
    onLeftToMainMenu: () -> Boolean,
): Modifier = onPreviewKeyEvent { event ->
    when {
        (addingAccount || isSignInBusy) && event.key == Key.Escape -> {
            if (event.type == KeyEventType.KeyDown) onGoBack()
            true
        }

        event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft -> onLeftToMainMenu()
        else -> false
    }
}.onKeyEvent { event ->
    event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft && onLeftToMainMenu()
}
