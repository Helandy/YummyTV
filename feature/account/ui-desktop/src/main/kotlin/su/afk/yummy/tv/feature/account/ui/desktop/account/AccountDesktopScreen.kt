package su.afk.yummy.tv.feature.account.ui.desktop.account

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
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
import su.afk.yummy.tv.core.designsystem.desktop.fresh_pin
import su.afk.yummy.tv.core.designsystem.desktop.refresh_hub
import su.afk.yummy.tv.core.designsystem.desktop.site_pages_title
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState
import su.afk.yummy.tv.feature.account.resources.account_edit_profile
import su.afk.yummy.tv.feature.account.resources.account_forgot_password
import su.afk.yummy.tv.feature.account.resources.account_local_auth_login_from_mobile
import su.afk.yummy.tv.feature.account.resources.account_local_auth_login_on_tv
import su.afk.yummy.tv.feature.account.resources.account_local_auth_success
import su.afk.yummy.tv.feature.account.resources.account_local_auth_transferring
import su.afk.yummy.tv.feature.account.resources.account_mobile_register
import su.afk.yummy.tv.feature.account.resources.account_remove_viewer_cancel
import su.afk.yummy.tv.feature.account.resources.account_tab_notifications
import su.afk.yummy.tv.feature.account.resources.account_user_search
import su.afk.yummy.tv.feature.account.ui.desktop.view.AccountStatsCard
import su.afk.yummy.tv.feature.account.ui.desktop.view.AccountSwitcher
import su.afk.yummy.tv.feature.account.ui.desktop.view.CaptchaChallenge
import su.afk.yummy.tv.feature.account.ui.desktop.view.PairingCode
import su.afk.yummy.tv.core.designsystem.desktop.Res as DRes
import su.afk.yummy.tv.feature.account.resources.Res as AccountRes

@OptIn(ExperimentalLayoutApi::class)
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
                AccountState.Effect.DiscardAutofill -> Unit
                is AccountState.Effect.LaunchPasskeyLogin -> onEvent(AccountState.Event.PasskeyLoginCancelled)
            }
        }
    }

    BaseDesktopScreen(
        topBar = {
            Text(
                text = stringResource(Res.string.account_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .verticalScroll(scrollState)
                    .padding(end = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                AccountSwitcher(chooser, onChooser)

                // Карточка профиля
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = DesktopIcons.Account,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (state.isSignedIn) {
                                        state.nickname.ifBlank { "id${state.userId}" }
                                    } else {
                                        stringResource(Res.string.account_guest)
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (state.isSignedIn) {
                                    Text(
                                        text = "id${state.userId}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (state.isSignedIn) {
                                DesktopTonalPill(
                                    text = stringResource(DRes.string.refresh_hub),
                                    icon = DesktopIcons.Refresh,
                                    onClick = { onEvent(AccountState.Event.RefreshHubSelected) },
                                    height = 38.dp,
                                    modifier = Modifier.testTag("refreshHub"),
                                )
                                DesktopTonalPill(
                                    text = stringResource(Res.string.account_logout),
                                    enabled = !busy,
                                    onClick = { onEvent(AccountState.Event.LogoutSelected) },
                                    height = 38.dp,
                                    modifier = Modifier.testTag("profileLogout"),
                                )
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
                    CaptchaChallenge(state.captchaChallengeId, state.isLoading) {
                        onEvent(AccountState.Event.CaptchaSolved(it))
                    }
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DesktopTonalPill(
                            text = stringResource(AccountRes.string.account_tab_notifications),
                            icon = DesktopIcons.Bell,
                            onClick = { onEvent(AccountState.Event.NotificationsSelected) },
                            modifier = Modifier.testTag("accountNotifications"),
                        )
                        DesktopTonalPill(
                            text = stringResource(AccountRes.string.account_edit_profile),
                            icon = DesktopIcons.Account,
                            onClick = { onEvent(AccountState.Event.ProfileEditSelected) },
                            modifier = Modifier.testTag("accountProfileEdit"),
                        )
                        DesktopTonalPill(
                            text = stringResource(Res.string.desktop_subscriptions_title),
                            icon = DesktopIcons.Bell,
                            onClick = { onEvent(AccountState.Event.MySubscriptionsSelected) },
                            modifier = Modifier.testTag("accountSubscriptions"),
                        )
                        DesktopTonalPill(
                            text = stringResource(AccountRes.string.account_local_auth_login_on_tv),
                            icon = DesktopIcons.OpenExternal,
                            onClick = { onEvent(AccountState.Event.LocalAuthSelected) },
                            modifier = Modifier.testTag("accountLocalAuth"),
                        )
                    }
                } else {
                    // Вход в аккаунт
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            OutlinedTextField(
                                value = state.login,
                                onValueChange = { onEvent(AccountState.Event.LoginChanged(it)) },
                                modifier = Modifier.fillMaxWidth().testTag("profileLogin"),
                                enabled = !busy,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                label = { Text(stringResource(Res.string.account_login)) },
                            )
                            OutlinedTextField(
                                value = state.password,
                                onValueChange = { onEvent(AccountState.Event.PasswordChanged(it)) },
                                modifier = Modifier.fillMaxWidth().testTag("profileSecret"),
                                enabled = !busy,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                visualTransformation = PasswordVisualTransformation(),
                                label = { Text(stringResource(Res.string.account_password)) },
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DesktopPrimaryPill(
                                    text = stringResource(Res.string.account_sign_in),
                                    enabled = !busy && state.login.isNotBlank() && state.password.isNotBlank(),
                                    onClick = { onEvent(AccountState.Event.LoginSelected) },
                                    height = 42.dp,
                                    modifier = Modifier.testTag("profileSignIn"),
                                )
                                DesktopTonalPill(
                                    text = stringResource(AccountRes.string.account_local_auth_login_from_mobile),
                                    onClick = { onEvent(AccountState.Event.StartLocalAuthServerSelected) },
                                    height = 42.dp,
                                    modifier = Modifier.testTag("pairFromPhone"),
                                )
                                DesktopTonalPill(
                                    text = stringResource(AccountRes.string.account_mobile_register),
                                    onClick = { onEvent(AccountState.Event.RegistrationSelected) },
                                    height = 42.dp,
                                    modifier = Modifier.testTag("accountRegistration"),
                                )
                                TextButton(
                                    onClick = { onEvent(AccountState.Event.PasswordResetSelected) },
                                    modifier = Modifier.testTag("accountPasswordReset"),
                                ) {
                                    Text(stringResource(AccountRes.string.account_forgot_password))
                                }
                            }
                            Text(
                                text = stringResource(Res.string.desktop_passkey_help),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            val pairing = state.localAuthServerState
                            if (pairing is LocalAuthServerState.Pairing) {
                                PairingCode(pairing.serviceName, pairing.pin)
                                DesktopTonalPill(
                                    text = stringResource(DRes.string.fresh_pin),
                                    icon = DesktopIcons.Refresh,
                                    onClick = { onEvent(AccountState.Event.RefreshLocalAuthPinSelected) },
                                    height = 36.dp,
                                    modifier = Modifier.testTag("refreshPin"),
                                )
                            }
                            if (pairing != LocalAuthServerState.Idle) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = when (pairing) {
                                            is LocalAuthServerState.Pairing -> pairing.pin.chunked(4).joinToString(" ")
                                            LocalAuthServerState.Success -> stringResource(
                                                AccountRes.string.account_local_auth_success,
                                            )
                                            is LocalAuthServerState.Error -> stringResource(Res.string.account_error)
                                            else -> stringResource(AccountRes.string.account_local_auth_transferring)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    TextButton(
                                        onClick = { onEvent(AccountState.Event.StopLocalAuthServerSelected) },
                                        modifier = Modifier.testTag("stopPairing"),
                                    ) {
                                        Text(stringResource(AccountRes.string.account_remove_viewer_cancel))
                                    }
                                }
                            }
                        }
                    }
                }

                // Инструменты и справка
                DesktopSectionHeader(title = stringResource(Res.string.site_pages_title))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DesktopTonalPill(
                        text = stringResource(Res.string.desktop_downloads),
                        icon = DesktopIcons.Downloads,
                        onClick = { onEvent(AccountState.Event.DownloadedEpisodesSelected) },
                        modifier = Modifier.testTag("accountDownloads"),
                    )
                    DesktopTonalPill(
                        text = stringResource(AccountRes.string.account_user_search),
                        icon = DesktopIcons.Users,
                        onClick = { onEvent(AccountState.Event.UserSearchSelected) },
                        modifier = Modifier.testTag("accountUserSearch"),
                    )
                    DesktopTonalPill(
                        text = stringResource(Res.string.desktop_glossary_title),
                        icon = DesktopIcons.Book,
                        onClick = { onEvent(AccountState.Event.GlossarySelected) },
                        modifier = Modifier.testTag("accountGlossary"),
                    )
                    DesktopTonalPill(
                        text = stringResource(Res.string.faq_title),
                        icon = DesktopIcons.Info,
                        onClick = { onEvent(AccountState.Event.FaqSelected) },
                        modifier = Modifier.testTag("accountFaq"),
                    )
                    DesktopTonalPill(
                        text = stringResource(Res.string.site_pages_title),
                        icon = DesktopIcons.Article,
                        onClick = { onEvent(AccountState.Event.SitePagesSelected) },
                        modifier = Modifier.testTag("accountSitePages"),
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
