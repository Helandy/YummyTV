package su.afk.yummy.tv.feature.account.ui.tv.view.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.components.InlineError
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.domain.account.model.LocalAuthError
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_local_auth_attempts_left
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_invalid_pin
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_permission_denied
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_pin_expired
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_service_unavailable
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_sign_in_failed
import su.afk.yummy.tv.feature.account.resources.account_local_auth_error_too_many_attempts
import su.afk.yummy.tv.feature.account.resources.account_local_auth_pairing_subtitle
import su.afk.yummy.tv.feature.account.resources.account_local_auth_pairing_title
import su.afk.yummy.tv.feature.account.resources.account_local_auth_refresh_pin
import su.afk.yummy.tv.feature.account.resources.account_local_auth_refresh_pin_hint
import su.afk.yummy.tv.feature.account.resources.account_local_auth_success
import su.afk.yummy.tv.feature.account.resources.account_local_auth_transferring
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.ui.tv.view.common.AccountAction

@Composable
internal fun LocalAuthPanel(
    state: LocalAuthServerState,
    onBack: () -> Unit,
    onRefreshPin: () -> Unit,
    initialFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    // Без явного запроса фокус уходит из панели и открывается боковое меню.
    val backFocusRequester = initialFocusRequester ?: remember { FocusRequester() }
    val refreshFocusRequester = remember { FocusRequester() }
    val isTerminalError = state is LocalAuthServerState.Error

    LaunchedEffect(backFocusRequester, isTerminalError) {
        // На терминальной ошибке ведущее действие — выпустить новый код.
        requestFocusUntilTimeout(if (isTerminalError) refreshFocusRequester else backFocusRequester)
    }

    Column(
        modifier = modifier
            .fillMaxWidth(0.8f)
            // По вертикали отступ уже даёт экран: второй съедал высоту у QR с кодом.
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            text = stringResource(Res.string.account_local_auth_pairing_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        when (state) {
            is LocalAuthServerState.Pairing -> {
                Text(
                    text = stringResource(Res.string.account_local_auth_pairing_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                LocalAuthPairingCode(
                    serviceName = state.serviceName,
                    pin = state.pin,
                    // Остаток высоты после текста и кнопки: блок ужмётся, а не кнопка.
                    modifier = Modifier.weight(1f, fill = false),
                )
                val lastError = state.lastError
                if (lastError != null) {
                    InlineError(
                        message = lastError.message(),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = pluralStringResource(
                            Res.plurals.account_local_auth_attempts_left,
                            state.attemptsLeft,
                            state.attemptsLeft,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LocalAuthServerState.Transferring -> {
                Text(
                    text = stringResource(Res.string.account_local_auth_transferring),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            LocalAuthServerState.Success -> {
                Text(
                    text = stringResource(Res.string.account_local_auth_success),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            is LocalAuthServerState.Error -> {
                InlineError(
                    message = state.reason.message(),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.account_local_auth_refresh_pin_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            LocalAuthServerState.Idle -> {
                // Should not happen when panel is shown
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isTerminalError) {
                AccountAction(
                    label = stringResource(Res.string.account_local_auth_refresh_pin),
                    onClick = onRefreshPin,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(refreshFocusRequester),
                )
            }
            AccountAction(
                label = androidStringResource(CoreR.string.common_back),
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(backFocusRequester),
            )
        }
    }
}

@Composable
private fun LocalAuthError.message(): String = stringResource(
    when (this) {
        LocalAuthError.INVALID_PIN -> Res.string.account_local_auth_error_invalid_pin
        LocalAuthError.PIN_EXPIRED -> Res.string.account_local_auth_error_pin_expired
        LocalAuthError.TOO_MANY_ATTEMPTS -> Res.string.account_local_auth_error_too_many_attempts
        LocalAuthError.SERVICE_UNAVAILABLE -> Res.string.account_local_auth_error_service_unavailable
        LocalAuthError.PERMISSION_DENIED -> Res.string.account_local_auth_error_permission_denied
        LocalAuthError.SIGN_IN_FAILED -> Res.string.account_local_auth_error_sign_in_failed
    },
)
