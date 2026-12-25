package su.afk.yummy.tv.feature.account.ui.mobile.account.model

import su.afk.yummy.tv.feature.account.account.model.PasskeyClientError

/** Результат обращения к системному Android Credential Manager при создании или проверке passkey. */
internal sealed interface PasskeyCredentialOutcome {
    data class Success(val responseJson: String) : PasskeyCredentialOutcome
    data object Cancelled : PasskeyCredentialOutcome
    data class Failed(val error: PasskeyClientError) : PasskeyCredentialOutcome
}
