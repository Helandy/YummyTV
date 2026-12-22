package su.afk.yummy.tv.feature.account.ui.desktop.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_error
import su.afk.yummy.tv.core.designsystem.desktop.account_guest
import su.afk.yummy.tv.core.designsystem.desktop.account_login
import su.afk.yummy.tv.core.designsystem.desktop.account_logout
import su.afk.yummy.tv.core.designsystem.desktop.account_password
import su.afk.yummy.tv.core.designsystem.desktop.account_sign_in
import su.afk.yummy.tv.core.designsystem.desktop.account_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_downloads
import su.afk.yummy.tv.core.designsystem.desktop.desktop_glossary_title
import su.afk.yummy.tv.core.designsystem.desktop.desktop_passkey_help
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_title
import su.afk.yummy.tv.core.designsystem.desktop.faq_title
import su.afk.yummy.tv.core.designsystem.desktop.site_pages_title
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.resources.*
import su.afk.yummy.tv.feature.account.resources.account_edit_profile
import su.afk.yummy.tv.feature.account.resources.account_forgot_password
import su.afk.yummy.tv.feature.account.resources.account_local_auth_login_on_tv
import su.afk.yummy.tv.feature.account.resources.account_mobile_register
import su.afk.yummy.tv.feature.account.resources.account_tab_notifications
import su.afk.yummy.tv.feature.account.resources.account_user_search
import su.afk.yummy.tv.feature.account.ui.desktop.view.AccountStatsCard
import su.afk.yummy.tv.feature.account.ui.desktop.view.AccountSwitcher
import su.afk.yummy.tv.feature.account.ui.desktop.view.CaptchaChallenge
import su.afk.yummy.tv.feature.account.ui.desktop.view.PairingCode
import su.afk.yummy.tv.core.designsystem.desktop.Res as DRes
import su.afk.yummy.tv.feature.account.resources.Res as AccountRes

@Composable
fun AccountDesktopScreen(
    state: AccountState.State,
    effect: Flow<AccountState.Effect>,
    onEvent: (AccountState.Event) -> Unit,
    chooser: AccountChooserState.State,
    onChooser: (AccountChooserState.Event) -> Unit,
) {
    val scrollState = rememberScrollState()
    val busy = state.isLoading || state.isLogoutInProgress

    val focus = LocalFocusManager.current
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                AccountState.Effect.HideKeyboard, AccountState.Effect.ShowCaptchaHint -> focus.clearFocus()
                AccountState.Effect.DiscardAutofill -> Unit // No Android Autofill session on Desktop.
                is AccountState.Effect.LaunchPasskeyLogin -> onEvent(AccountState.Event.PasskeyLoginCancelled)
            }
        }
    }

    BaseDesktopScreen(
        topBar = {
            Text(
                text = stringResource(Res.string.account_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .verticalScroll(scrollState)
                    .padding(end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AccountSwitcher(chooser, onChooser)
                if (!state.isSignedIn) {
                    val pairing = state.localAuthServerState
                    Text(stringResource(Res.string.desktop_passkey_help), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { onEvent(AccountState.Event.StartLocalAuthServerSelected) }, modifier = Modifier.testTag("pairFromPhone")) {
                        Text(stringResource(AccountRes.string.account_local_auth_login_from_mobile))
                    }
                    if (pairing is LocalAuthServerState.Pairing) {
                        PairingCode(pairing.serviceName, pairing.pin)
                        TextButton(onClick = { onEvent(AccountState.Event.RefreshLocalAuthPinSelected) }, modifier = Modifier.testTag("refreshPin")) {
                            Text(stringResource(DRes.string.fresh_pin))
                        }
                    }
                    if (pairing != LocalAuthServerState.Idle) {
                        Text(when (pairing) {
                            is LocalAuthServerState.Pairing -> pairing.pin.chunked(4).joinToString(" ")
                            LocalAuthServerState.Success -> stringResource(AccountRes.string.account_local_auth_success)
                            is LocalAuthServerState.Error -> stringResource(Res.string.account_error)
                            else -> stringResource(AccountRes.string.account_local_auth_transferring)
                        })
                        TextButton(onClick = { onEvent(AccountState.Event.StopLocalAuthServerSelected) }, modifier = Modifier.testTag("stopPairing")) {
                            Text(stringResource(AccountRes.string.account_remove_viewer_cancel))
                        }
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (state.isSignedIn) {
                                    val nick = state.nickname.ifBlank { "id${state.userId}" }
                                    "$nick · id${state.userId}"
                                } else {
                                    stringResource(Res.string.account_guest)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            if (state.isSignedIn) {
                                OutlinedButton(
                                    onClick = { onEvent(AccountState.Event.LogoutSelected) },
                                    modifier = Modifier.testTag("profileLogout"),
                                    enabled = !busy,
                                ) { Text(stringResource(Res.string.account_logout)) }
                            }
                        }
                        state.profileSummary?.about?.takeIf { it.isNotBlank() }?.let { about ->
                            Text(
                                text = about,
                                maxLines = 5,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (busy || state.isStatsLoading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                if (state.isCaptchaRequired) {
                    CaptchaChallenge(state.captchaChallengeId, state.isLoading) { onEvent(AccountState.Event.CaptchaSolved(it)) }
                }
                state.errorMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error)
                } ?: state.error?.let {
                    Text(stringResource(Res.string.account_error), color = MaterialTheme.colorScheme.error)
                }

                if (state.isSignedIn) {
                    state.stats?.let { stats ->
                        AccountStatsCard(stats = stats)
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = state.login,
                                onValueChange = { onEvent(AccountState.Event.LoginChanged(it)) },
                                modifier = Modifier.fillMaxWidth().testTag("profileLogin"),
                                enabled = !busy,
                                singleLine = true,
                                label = { Text(stringResource(Res.string.account_login)) },
                            )
                            OutlinedTextField(
                                value = state.password,
                                onValueChange = { onEvent(AccountState.Event.PasswordChanged(it)) },
                                modifier = Modifier.fillMaxWidth().testTag("profileSecret"),
                                enabled = !busy,
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                label = { Text(stringResource(Res.string.account_password)) },
                            )
                            Button(
                                onClick = { onEvent(AccountState.Event.LoginSelected) },
                                modifier = Modifier.testTag("profileSignIn"),
                                enabled = !busy && state.login.isNotBlank() && state.password.isNotBlank(),
                            ) {
                                Text(stringResource(Res.string.account_sign_in))
                            }
                        }
                    }
                }
                if (!state.isSignedIn) {
                    TextButton(onClick = { onEvent(AccountState.Event.PasswordResetSelected) }, modifier = Modifier.testTag("accountPasswordReset")) {
                        Text(stringResource(AccountRes.string.account_forgot_password))
                    }
                }
                if (!state.isSignedIn) {
                    TextButton(onClick = { onEvent(AccountState.Event.RegistrationSelected) }, modifier = Modifier.testTag("accountRegistration")) {
                        Text(stringResource(AccountRes.string.account_mobile_register))
                    }
                }
                if (state.isSignedIn) {
                    TextButton(onClick = { onEvent(AccountState.Event.RefreshHubSelected) }, modifier = Modifier.testTag("refreshHub")) {
                        Text(stringResource(DRes.string.refresh_hub))
                    }
                    TextButton(onClick = { onEvent(AccountState.Event.NotificationsSelected) }, modifier = Modifier.testTag("accountNotifications")) {
                        Text(stringResource(AccountRes.string.account_tab_notifications))
                    }
                    OutlinedButton(onClick = { onEvent(AccountState.Event.ProfileEditSelected) }, modifier = Modifier.testTag("accountProfileEdit")) {
                        Text(stringResource(AccountRes.string.account_edit_profile))
                    }
                    OutlinedButton(onClick = { onEvent(AccountState.Event.MySubscriptionsSelected) }, modifier = Modifier.testTag("accountSubscriptions")) {
                        Text(stringResource(Res.string.desktop_subscriptions_title))
                    }
                    OutlinedButton(onClick = { onEvent(AccountState.Event.LocalAuthSelected) }, modifier = Modifier.testTag("accountLocalAuth")) {
                        Text(stringResource(AccountRes.string.account_local_auth_login_on_tv))
                    }
                }
                OutlinedButton(
                    onClick = { onEvent(AccountState.Event.DownloadedEpisodesSelected) },
                    modifier = Modifier.testTag("accountDownloads"),
                ) { Text(stringResource(Res.string.desktop_downloads)) }
                OutlinedButton(onClick = { onEvent(AccountState.Event.UserSearchSelected) }, modifier = Modifier.testTag("accountUserSearch")) {
                    Text(stringResource(AccountRes.string.account_user_search))
                }
                OutlinedButton(onClick = { onEvent(AccountState.Event.GlossarySelected) }, modifier = Modifier.testTag("accountGlossary")) {
                    Text(stringResource(Res.string.desktop_glossary_title))
                }
                OutlinedButton(
                    onClick = { onEvent(AccountState.Event.FaqSelected) },
                    modifier = Modifier.testTag("accountFaq"),
                ) { Text(stringResource(Res.string.faq_title)) }
                OutlinedButton(
                    onClick = { onEvent(AccountState.Event.SitePagesSelected) },
                    modifier = Modifier.testTag("accountSitePages"),
                ) { Text(stringResource(Res.string.site_pages_title)) }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
