package su.afk.yummy.tv.feature.account.ui.mobile.view.auth

import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_sign_in

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.AppBrandIcon
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.accountErrorMessage
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.isPasskeySupportedOnDevice
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileSurfacePanel
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_forgot_password
import su.afk.yummy.tv.feature.account.resources.account_login_placeholder
import su.afk.yummy.tv.feature.account.resources.account_mobile_or_divider
import su.afk.yummy.tv.feature.account.resources.account_mobile_password_hide
import su.afk.yummy.tv.feature.account.resources.account_mobile_password_show
import su.afk.yummy.tv.feature.account.resources.account_mobile_register
import su.afk.yummy.tv.feature.account.resources.account_mobile_register_hint
import su.afk.yummy.tv.feature.account.resources.account_mobile_sign_in_passkey
import su.afk.yummy.tv.feature.account.resources.account_mobile_title
import su.afk.yummy.tv.feature.account.resources.account_password_placeholder

@Composable
internal fun AccountMobileLoginCard(
    state: AccountState.State,
    onEvent: (AccountState.Event) -> Unit,
    modifier: Modifier = Modifier,
    isPasskeySupported: Boolean = isPasskeySupportedOnDevice(),
) {
    AccountMobileSurfacePanel(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppBrandIcon(modifier = Modifier.size(76.dp))
                    Text(
                        text = stringResource(Res.string.account_mobile_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    val errorMessage = state.errorMessage ?: state.error.accountErrorMessage()
                    errorMessage?.let { AccountMobileInfoText(it, isError = true) }
                }
            }
            OutlinedTextField(
                value = state.login,
                onValueChange = { onEvent(AccountState.Event.LoginChanged(it)) },
                placeholder = { Text(stringResource(Res.string.account_login_placeholder)) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentType = ContentType.Username + ContentType.EmailAddress },
            )
            var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
            val isAuthBusy = state.isLoading || state.isPasskeyLoading
            val canSubmit = !state.isCaptchaRequired && !isAuthBusy
            OutlinedTextField(
                value = state.password,
                onValueChange = { onEvent(AccountState.Event.PasswordChanged(it)) },
                placeholder = { Text(stringResource(Res.string.account_password_placeholder)) },
                singleLine = true,
                visualTransformation = if (isPasswordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { isPasswordVisible = !isPasswordVisible },
                        modifier = Modifier.testTag("account_mobile_password_toggle"),
                    ) {
                        Icon(
                            imageVector = if (isPasswordVisible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = stringResource(
                                if (isPasswordVisible) {
                                    Res.string.account_mobile_password_hide
                                } else {
                                    Res.string.account_mobile_password_show
                                },
                            ),
                        )
                    }
                },
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                // Done на клавиатуре отправляет форму, как кнопка «Войти»; при капче её нет.
                keyboardActions = KeyboardActions(
                    onDone = { if (canSubmit) onEvent(AccountState.Event.LoginSelected) },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentType = ContentType.Password },
            )
            if (!state.isCaptchaRequired) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onEvent(AccountState.Event.PasswordResetSelected) },
                        enabled = !isAuthBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("account_mobile_forgot_password"),
                    ) {
                        Text(stringResource(Res.string.account_forgot_password))
                    }
                    Button(
                        onClick = { onEvent(AccountState.Event.LoginSelected) },
                        enabled = !isAuthBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("account_mobile_sign_in"),
                    ) {
                        if (state.isLoading) {
                            YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(CoreRes.string.common_sign_in))
                        }
                    }
                }
                if (state.showPasskeyAuth && isPasskeySupported) {
                    OutlinedButton(
                        onClick = { onEvent(AccountState.Event.PasskeyLoginSelected) },
                        enabled = !isAuthBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_mobile_login_passkey"),
                    ) {
                        if (state.isPasskeyLoading) {
                            YummyLoadingIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.account_mobile_sign_in_passkey))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = stringResource(Res.string.account_mobile_or_divider),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }
                FilledTonalButton(
                    onClick = { onEvent(AccountState.Event.RegistrationSelected) },
                    enabled = !isAuthBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_mobile_register"),
                ) {
                    Text(stringResource(Res.string.account_mobile_register))
                }
            }
            Text(
                text = stringResource(Res.string.account_mobile_register_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.isCaptchaRequired) {
                key(state.captchaChallengeId) {
                    AccountMobileHCaptcha(
                        siteKey = state.captchaSiteKey,
                        onSolved = { onEvent(AccountState.Event.CaptchaSolved(it)) },
                        onExpired = { onEvent(AccountState.Event.CaptchaExpired) },
                        onFailed = { onEvent(AccountState.Event.CaptchaFailed()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountMobileInfoText(
    text: String,
    isError: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
