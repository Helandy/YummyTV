package su.afk.yummy.tv.feature.account.ui.desktop.passwordreset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.captcha_phone
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_captcha_hint_tv
import su.afk.yummy.tv.feature.account.resources.password_reset_captcha_error
import su.afk.yummy.tv.feature.account.resources.password_reset_description
import su.afk.yummy.tv.feature.account.resources.password_reset_email
import su.afk.yummy.tv.feature.account.resources.password_reset_error
import su.afk.yummy.tv.feature.account.resources.password_reset_invalid_email
import su.afk.yummy.tv.feature.account.resources.password_reset_send
import su.afk.yummy.tv.feature.account.resources.password_reset_success
import su.afk.yummy.tv.feature.account.resources.password_reset_success_description
import su.afk.yummy.tv.feature.account.resources.password_reset_title
import su.afk.yummy.tv.feature.account.ui.desktop.view.CaptchaChallenge
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun PasswordResetDesktopScreen(
    state: PasswordResetState.State,
    effect: Flow<PasswordResetState.Effect>,
    onEvent: (PasswordResetState.Event) -> Unit,
) {
    BaseDesktopScreen(
        topBar = {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TextButton(onClick = {
                    onEvent(PasswordResetState.Event.BackSelected)
                }, modifier = Modifier.testTag("passwordResetBack")) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Text(stringResource(Res.string.password_reset_title), style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.isSuccess) {
                Text(stringResource(Res.string.password_reset_success), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.password_reset_success_description))
            } else {
                Text(stringResource(Res.string.password_reset_description))
                OutlinedTextField(
                    value = state.email,
                    onValueChange = { onEvent(PasswordResetState.Event.EmailChanged(it)) },
                    modifier = Modifier.fillMaxWidth().testTag("passwordResetEmail"),
                    label = { Text(stringResource(Res.string.password_reset_email)) },
                    singleLine = true,
                    enabled = !state.isLoading,
                )
                if (state.validationError) {
                    Text(
                        stringResource(Res.string.password_reset_invalid_email),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.requestError) {
                    Text(
                        stringResource(Res.string.password_reset_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.captchaError) {
                    Text(
                        stringResource(Res.string.password_reset_captcha_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.isCaptchaRequired) {
                    CaptchaChallenge(state.captchaChallengeId, state.isLoading) {
                        onEvent(PasswordResetState.Event.CaptchaSolved(it))
                    }
                }
                if (state.isLoading) CircularProgressIndicator()
                Button(
                    onClick = { onEvent(PasswordResetState.Event.SubmitSelected) },
                    enabled = !state.isLoading && !state.isCaptchaRequired,
                    modifier = Modifier.testTag("passwordResetSubmit"),
                ) { Text(stringResource(Res.string.password_reset_send)) }
            }
        }
    }
}
