package su.afk.yummy.tv.feature.account.ui.desktop.registration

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.feature.account.registration.RegistrationState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_error_registration_failed
import su.afk.yummy.tv.feature.account.resources.account_mobile_register
import su.afk.yummy.tv.feature.account.resources.account_password_placeholder
import su.afk.yummy.tv.feature.account.resources.account_registration_site_fallback_hint
import su.afk.yummy.tv.feature.account.resources.account_registration_success_hint
import su.afk.yummy.tv.feature.account.resources.account_registration_terms_link_text
import su.afk.yummy.tv.feature.account.resources.account_registration_terms_notice
import su.afk.yummy.tv.feature.account.resources.account_registration_title
import su.afk.yummy.tv.feature.account.resources.account_username_placeholder
import su.afk.yummy.tv.feature.account.resources.password_reset_email
import su.afk.yummy.tv.feature.account.ui.desktop.view.CaptchaChallenge
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun RegistrationDesktopScreen(
    state: RegistrationState.State,
    effect: Flow<RegistrationState.Effect>,
    onEvent: (RegistrationState.Event) -> Unit,
) {
    val focus = LocalFocusManager.current
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                RegistrationState.Effect.HideKeyboard, RegistrationState.Effect.ShowCaptchaHint -> focus.clearFocus()
                RegistrationState.Effect.DiscardAutofill -> Unit // No Android Autofill session on Desktop.
            }
        }
    }
    BaseDesktopScreen(
        topBar = {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TextButton(onClick = {
                    onEvent(RegistrationState.Event.BackSelected)
                }, modifier = Modifier.testTag("registrationBack")) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Text(
                    stringResource(Res.string.account_registration_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.isSuccess) {
                Text(
                    stringResource(Res.string.account_registration_success_hint),
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(onClick = {
                    onEvent(RegistrationState.Event.BackSelected)
                }, modifier = Modifier.testTag("registrationBackToLogin")) {
                    Text(stringResource(DesktopRes.string.account_sign_in))
                }
            } else {
                OutlinedTextField(
                    value = state.email,
                    onValueChange = { onEvent(RegistrationState.Event.EmailChanged(it)) },
                    modifier = Modifier.fillMaxWidth().testTag("registrationEmail"),
                    label = { Text(stringResource(Res.string.password_reset_email)) },
                    singleLine = true,
                    enabled = !state.isLoading,
                )
                OutlinedTextField(
                    value = state.username,
                    onValueChange = { onEvent(RegistrationState.Event.UsernameChanged(it)) },
                    modifier = Modifier.fillMaxWidth().testTag("registrationUsername"),
                    label = { Text(stringResource(Res.string.account_username_placeholder)) },
                    singleLine = true,
                    enabled = !state.isLoading,
                )
                OutlinedTextField(
                    value = state.password,
                    onValueChange = { onEvent(RegistrationState.Event.PasswordChanged(it)) },
                    modifier = Modifier.fillMaxWidth().testTag("registrationPassword"),
                    label = { Text(stringResource(Res.string.account_password_placeholder)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !state.isLoading,
                )
                val registrationErrorMessage = state.errorMessage
                if (registrationErrorMessage != null) {
                    Text(registrationErrorMessage, color = MaterialTheme.colorScheme.error)
                } else if (state.error != null) {
                    Text(
                        stringResource(Res.string.account_error_registration_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.isCaptchaRequired) {
                    CaptchaChallenge(state.captchaChallengeId, state.isLoading) {
                        onEvent(RegistrationState.Event.CaptchaSolved(it))
                    }
                }
                val termsLink = stringResource(Res.string.account_registration_terms_link_text)
                val termsNotice = stringResource(Res.string.account_registration_terms_notice, termsLink)
                val termsLinkStart = termsNotice.indexOf(termsLink)
                val termsText = buildAnnotatedString {
                    if (termsLinkStart < 0) {
                        append(termsNotice)
                    } else {
                        append(termsNotice.substring(0, termsLinkStart))
                        withLink(
                            LinkAnnotation.Url(
                                url = "https://ru.yummyani.me",
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = MaterialTheme.colorScheme.primary,
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                ),
                            ),
                        ) {
                            append(termsLink)
                        }
                        append(termsNotice.substring(termsLinkStart + termsLink.length))
                    }
                }
                Text(termsText, style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(Res.string.account_registration_site_fallback_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (state.isLoading) CircularProgressIndicator()
                Button(
                    onClick = { onEvent(RegistrationState.Event.RegisterSelected) },
                    enabled = !state.isLoading && !state.isCaptchaRequired,
                    modifier = Modifier.testTag("submitRegistration"),
                ) { Text(stringResource(Res.string.account_mobile_register)) }
            }
        }
    }
}
