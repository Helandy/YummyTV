package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import androidx.compose.runtime.Composable
import su.afk.yummy.tv.feature.account.account.model.PasskeyClientError
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.PasskeyCredentialOutcome

internal actual fun isPasskeySupportedOnDevice(): Boolean = false

@Composable
internal actual fun rememberPasskeyAuthenticator(): suspend (requestJson: String) -> PasskeyCredentialOutcome =
    { PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE) }

@Composable
internal actual fun rememberPasskeyCreator(): suspend (requestJson: String) -> PasskeyCredentialOutcome =
    { PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE) }
