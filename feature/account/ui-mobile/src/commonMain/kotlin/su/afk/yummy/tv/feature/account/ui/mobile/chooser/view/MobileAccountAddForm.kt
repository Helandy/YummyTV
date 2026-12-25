package su.afk.yummy.tv.feature.account.ui.mobile.chooser.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.launchPasskeyLoginFlow
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.rememberPasskeyAuthenticator
import su.afk.yummy.tv.feature.account.ui.mobile.view.auth.AccountMobileLoginCard
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_captcha_required_toast
@Composable
internal fun MobileAccountAddForm(
    state: AccountState.State,
    effect: Flow<AccountState.Effect>,
    onEvent: (AccountState.Event) -> Unit,
) {
    val autofill = LocalAutofillManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val showToast = rememberPlatformShowToast()
    val authenticatePasskey = rememberPasskeyAuthenticator()
    val scope = rememberCoroutineScope()
    val captchaHint = stringResource(Res.string.account_captcha_required_toast)
    LaunchedEffect(effect) {
        effect.collect { effectItem ->
            when (effectItem) {
                AccountState.Effect.HideKeyboard -> {
                    keyboard?.hide()
                    focus.clearFocus()
                }

                AccountState.Effect.ShowCaptchaHint -> showToast(captchaHint)
                AccountState.Effect.DiscardAutofill -> autofill?.cancel()
                is AccountState.Effect.LaunchPasskeyLogin -> {
                    scope.launch {
                        launchPasskeyLoginFlow(
                            authenticate = authenticatePasskey,
                            challengeId = effectItem.challengeId,
                            requestJson = effectItem.requestJson,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }
    }
    AccountMobileLoginCard(state = state, onEvent = onEvent)
}
