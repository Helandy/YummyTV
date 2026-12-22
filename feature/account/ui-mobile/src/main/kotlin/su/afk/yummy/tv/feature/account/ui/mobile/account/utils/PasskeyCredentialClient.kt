package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialProviderConfigurationException
import androidx.credentials.exceptions.CreateCredentialUnsupportedException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.domerrors.InvalidStateError
import androidx.credentials.exceptions.domerrors.SecurityError
import androidx.credentials.exceptions.publickeycredential.CreatePublicKeyCredentialDomException
import androidx.credentials.exceptions.publickeycredential.GetPublicKeyCredentialDomException
import kotlinx.coroutines.CancellationException
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.model.PasskeyClientError
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.PasskeyCredentialOutcome

/** Passkey через Android Credential Manager и Google Play Services поддерживаются начиная с Android 9 (API 28). */
internal fun isPasskeySupportedOnDevice(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

/** Открывает системное окно выбора passkey и возвращает подписанный WebAuthn JSON ответа аутентификатора. */
internal suspend fun requestPasskeyAuthentication(
    context: Context,
    requestJson: String,
): PasskeyCredentialOutcome {
    if (!isPasskeySupportedOnDevice()) {
        return PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)
    }
    val activity = context.findActivity()
        ?: return PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)

    return try {
        val credentialManager = CredentialManager.create(activity)
        val request = GetCredentialRequest(
            credentialOptions = listOf(GetPublicKeyCredentialOption(requestJson = requestJson)),
        )
        val result = credentialManager.getCredential(context = activity, request = request)
        val json = (result.credential as? PublicKeyCredential)?.authenticationResponseJson
        if (!json.isNullOrBlank()) {
            PasskeyCredentialOutcome.Success(json)
        } else {
            PasskeyCredentialOutcome.Failed(PasskeyClientError.FAILED)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: GetCredentialCancellationException) {
        PasskeyCredentialOutcome.Cancelled
    } catch (_: NoCredentialException) {
        PasskeyCredentialOutcome.Failed(PasskeyClientError.NO_CREDENTIALS)
    } catch (e: GetPublicKeyCredentialDomException) {
        val error = when (e.domError) {
            is SecurityError -> PasskeyClientError.ORIGIN_NOT_VERIFIED
            else -> PasskeyClientError.FAILED
        }
        PasskeyCredentialOutcome.Failed(error)
    } catch (_: GetCredentialUnsupportedException) {
        PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)
    } catch (_: GetCredentialProviderConfigurationException) {
        PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)
    } catch (_: Throwable) {
        PasskeyCredentialOutcome.Failed(PasskeyClientError.FAILED)
    }
}

/** Открывает системное окно создания нового passkey и возвращает WebAuthn JSON аттестации. */
internal suspend fun requestPasskeyCreation(
    context: Context,
    requestJson: String,
): PasskeyCredentialOutcome {
    if (!isPasskeySupportedOnDevice()) {
        return PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)
    }
    val activity = context.findActivity()
        ?: return PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)

    return try {
        val credentialManager = CredentialManager.create(activity)
        val request = CreatePublicKeyCredentialRequest(requestJson = requestJson)
        val result = credentialManager.createCredential(context = activity, request = request)
        val json = (result as? CreatePublicKeyCredentialResponse)?.registrationResponseJson
        if (!json.isNullOrBlank()) {
            PasskeyCredentialOutcome.Success(json)
        } else {
            PasskeyCredentialOutcome.Failed(PasskeyClientError.FAILED)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: CreateCredentialCancellationException) {
        PasskeyCredentialOutcome.Cancelled
    } catch (e: CreatePublicKeyCredentialDomException) {
        val error = when (e.domError) {
            is InvalidStateError -> PasskeyClientError.ALREADY_REGISTERED
            is SecurityError -> PasskeyClientError.ORIGIN_NOT_VERIFIED
            else -> PasskeyClientError.FAILED
        }
        PasskeyCredentialOutcome.Failed(error)
    } catch (_: CreateCredentialUnsupportedException) {
        PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)
    } catch (_: CreateCredentialProviderConfigurationException) {
        PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)
    } catch (_: Throwable) {
        PasskeyCredentialOutcome.Failed(PasskeyClientError.FAILED)
    }
}

/** Единый обработчик эффекта входа по passkey для основного экрана аккаунта и шторки добавления зрителя. */
internal suspend fun launchPasskeyLoginFlow(
    context: Context,
    challengeId: Long,
    requestJson: String,
    onEvent: (AccountState.Event) -> Unit,
) {
    when (val outcome = requestPasskeyAuthentication(context, requestJson)) {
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
