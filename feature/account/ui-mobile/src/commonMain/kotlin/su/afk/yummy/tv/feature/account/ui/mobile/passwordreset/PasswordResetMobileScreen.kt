package su.afk.yummy.tv.feature.account.ui.mobile.passwordreset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.InlineError
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.feature.account.ui.mobile.view.auth.AccountMobileHCaptcha
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.password_reset_captcha_error
import su.afk.yummy.tv.feature.account.resources.password_reset_description
import su.afk.yummy.tv.feature.account.resources.password_reset_email
import su.afk.yummy.tv.feature.account.resources.password_reset_error
import su.afk.yummy.tv.feature.account.resources.password_reset_invalid_email
import su.afk.yummy.tv.feature.account.resources.password_reset_send
import su.afk.yummy.tv.feature.account.resources.password_reset_success
import su.afk.yummy.tv.feature.account.resources.password_reset_success_description
import su.afk.yummy.tv.feature.account.resources.password_reset_title
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordResetMobileScreen(
    state: PasswordResetState.State,
    effect: Flow<PasswordResetState.Effect>,
    onEvent: (PasswordResetState.Event) -> Unit,
) {
    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.password_reset_title),
                onBack = { onEvent(PasswordResetState.Event.BackSelected) },
            )
        },
    ) {
        if (state.isSuccess) {
            MobileMessage(
                title = stringResource(Res.string.password_reset_success),
                description = stringResource(Res.string.password_reset_success_description),
                icon = Icons.Default.MarkEmailRead,
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(Res.string.password_reset_description))
                OutlinedTextField(
                    shape = MaterialTheme.shapes.large,
                    value = state.email,
                    onValueChange = { onEvent(PasswordResetState.Event.EmailChanged(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.password_reset_email)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    enabled = !state.isLoading,
                    isError = state.validationError,
                    supportingText = if (state.validationError) {
                        { Text(stringResource(Res.string.password_reset_invalid_email)) }
                    } else {
                        null
                    },
                )
                Button(
                    onClick = { onEvent(PasswordResetState.Event.SubmitSelected) },
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isLoading) {
                        YummyLoadingIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(Res.string.password_reset_send))
                    }
                }
                if (state.isCaptchaRequired) {
                    key(state.captchaChallengeId) {
                        AccountMobileHCaptcha(
                            siteKey = state.captchaSiteKey,
                            onSolved = { onEvent(PasswordResetState.Event.CaptchaSolved(it)) },
                            onExpired = { onEvent(PasswordResetState.Event.CaptchaExpired) },
                            onFailed = { onEvent(PasswordResetState.Event.CaptchaFailed) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                        )
                    }
                }
                if (state.requestError) {
                    InlineError(
                        message = stringResource(Res.string.password_reset_error),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (state.captchaError) {
                    InlineError(
                        message = stringResource(Res.string.password_reset_captcha_error),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
