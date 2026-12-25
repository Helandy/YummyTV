package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.PasskeyCredentialOutcome

internal expect fun isPasskeySupportedOnDevice(): Boolean

@Composable
internal expect fun rememberPasskeyAuthenticator(): suspend (requestJson: String) -> PasskeyCredentialOutcome

@Composable
internal expect fun rememberPasskeyCreator(): suspend (requestJson: String) -> PasskeyCredentialOutcome

/** Единый обработчик эффекта входа по passkey для основного экрана аккаунта и шторки добавления зрителя. */
internal suspend fun launchPasskeyLoginFlow(
    authenticate: suspend (String) -> PasskeyCredentialOutcome,
    challengeId: Long,
    requestJson: String,
    onEvent: (AccountState.Event) -> Unit,
) {
    when (val outcome = authenticate(requestJson)) {
        is PasskeyCredentialOutcome.Success -> onEvent(
            AccountState.Event.PasskeyCredentialReceived(
                challengeId = challengeId,
                authenticationResponseJson = outcome.responseJson,
            ),
        )

        PasskeyCredentialOutcome.Cancelled -> onEvent(AccountState.Event.PasskeyLoginCancelled)
        is PasskeyCredentialOutcome.Failed -> onEvent(AccountState.Event.PasskeyLoginClientFailed(outcome.error))
    }
}
