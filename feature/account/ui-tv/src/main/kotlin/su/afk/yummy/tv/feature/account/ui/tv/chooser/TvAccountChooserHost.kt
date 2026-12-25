package su.afk.yummy.tv.feature.account.ui.tv.chooser

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvFocusRestorer
import su.afk.yummy.tv.core.designsystem.theme.YummyTvTheme
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.feature.account.ui.tv.account.AccountTvScreen
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AccountSessionHost
import su.afk.yummy.tv.feature.account.ui.common.android.chooser.AddAccountSignInScope
import su.afk.yummy.tv.feature.account.notifications.NotificationsState

/** ТВ-хост выбора зрителя: откладывает старт графа при выборе на запуске и сохраняет стек при отмене. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvAccountChooserHost(
    onPrepareGraph: (Boolean) -> Unit,
    onGraphReady: (Int) -> Unit,
    content: @Composable () -> Unit,
) {
    AccountSessionHost(
        isTelevision = true,
        deferGraphUntilOpen = true,
        onPrepareGraph = onPrepareGraph,
        onGraphReady = onGraphReady,
        loadingContent = {
            YummyTvTheme(isTelevision = true) { TvLoadingScreen() }
        },
        chooserOverlay = { state, effect, onEvent, parent ->
            YummyTvTheme(isTelevision = true) {
                when (state.phase) {
                    Phase.CHOOSE -> AccountChooserTvScreen(state, effect, onEvent)
                    Phase.SIGN_IN -> AddAccountSignInScope(
                        chooserState = state,
                        parentOwner = parent,
                        onSignInCompleted = { onEvent(Event.SignInCompleted) },
                    ) { loginState, loginEffect, onLoginEvent, rejected ->
                        AccountTvScreen(
                            state = loginState,
                            notificationsState = NotificationsState.State(),
                            effect = loginEffect,
                            onEvent = onLoginEvent,
                            onNotificationsEvent = {},
                            addingAccount = true,
                            rejectedAccountName = rejected?.nickname,
                            onRemoveRejectedAccount = rejected?.let { accountToRemove ->
                                { onEvent(Event.RemoveAccount(accountToRemove.id)) }
                            },
                            onCancelAddAccount = { onEvent(Event.Back) },
                        )
                    }

                    else -> Unit
                }
            }
        },
    ) { overlay, isOverlayVisible ->
        val contentFocusRequester = remember { FocusRequester() }
        var wasOverlayVisible by remember { mutableStateOf(isOverlayVisible) }
        // Оверлей забирает фокус программно (requestFocus), минуя onExit у focusRestorer —
        // сохраняем сфокусированный элемент контента синхронно до LaunchedEffect оверлея.
        SideEffect {
            if (!wasOverlayVisible && isOverlayVisible) {
                runCatching { contentFocusRequester.saveFocusedChild() }
            }
        }
        LaunchedEffect(isOverlayVisible) {
            if (wasOverlayVisible && !isOverlayVisible) {
                withFrameNanos { }
                val restored = runCatching { contentFocusRequester.restoreFocusedChild() }.getOrDefault(false)
                if (!restored) {
                    requestFocusUntilTimeout(contentFocusRequester)
                }
            }
            wasOverlayVisible = isOverlayVisible
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        canFocus = false
                        onEnter = { if (isOverlayVisible) cancelFocusChange() }
                    }
                    .focusGroup(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(contentFocusRequester)
                        .tvFocusRestorer(),
                ) {
                    content()
                }
            }
            if (isOverlayVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusProperties {
                            onExit = { cancelFocusChange() }
                        }
                        .focusGroup(),
                ) {
                    overlay()
                }
            }
        }
    }
}
