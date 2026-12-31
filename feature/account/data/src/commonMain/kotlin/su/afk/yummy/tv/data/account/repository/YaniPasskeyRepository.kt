package su.afk.yummy.tv.data.account.repository

import io.ktor.http.Url
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.data.account.dto.passkey.PasskeyAttestationKeyData
import su.afk.yummy.tv.data.account.mapper.toPasskeyCreationOptions
import su.afk.yummy.tv.data.account.mapper.toPasskeyLoginRequest
import su.afk.yummy.tv.data.account.mapper.toYaniCreatePasskeyBodyDto
import su.afk.yummy.tv.data.account.mapper.toYaniPasskeyAuthBodyDto
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.network.YaniAccountException
import su.afk.yummy.tv.data.account.network.YaniCaptchaRequiredException
import su.afk.yummy.tv.domain.account.model.AccountCaptchaRequiredException
import su.afk.yummy.tv.domain.account.model.LoginException
import su.afk.yummy.tv.domain.account.model.PasskeyCreationOptions
import su.afk.yummy.tv.domain.account.model.PasskeyLoginRequest
import su.afk.yummy.tv.domain.account.model.PasskeyRegistrationException
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

internal class YaniPasskeyRepository(
    private val api: YaniAccountApi,
    private val accountRepository: AccountRepository,
    private val extractKey: (String) -> PasskeyAttestationKeyData,
) : PasskeyRepository {

    @kotlin.concurrent.Volatile
    private var lastKnownRpId: String = Url(YANI_BASE_URL).host

    override suspend fun getCreationOptions(): PasskeyCreationOptions = withContext(Dispatchers.IO) {
        try {
            val dto = api.getPasskeyCreationParams()
            if (dto.rp.id.isNotBlank()) {
                lastKnownRpId = dto.rp.id
            }
            dto.toPasskeyCreationOptions()
        } catch (e: YaniAccountException) {
            throw PasskeyRegistrationException(e.message ?: "Could not prepare passkey", e)
        } catch (e: IllegalArgumentException) {
            throw PasskeyRegistrationException(e.message ?: "Invalid passkey options from server", e)
        }
    }

    override suspend fun registerPasskey(registrationResponseJson: String) = withContext(Dispatchers.IO) {
        val body = try {
            registrationResponseJson.toYaniCreatePasskeyBodyDto(extractKey)
        } catch (e: SerializationException) {
            throw PasskeyRegistrationException(e.message ?: "Invalid passkey registration payload", e)
        } catch (e: IllegalArgumentException) {
            throw PasskeyRegistrationException(e.message ?: "Incomplete passkey registration payload", e)
        }
        try {
            api.registerPasskey(body)
        } catch (e: YaniAccountException) {
            throw PasskeyRegistrationException(e.message ?: "Could not save passkey", e)
        }
    }

    override suspend fun getLoginRequest(): PasskeyLoginRequest = withContext(Dispatchers.IO) {
        try {
            api.getPasskeyChallenge().toPasskeyLoginRequest(fallbackRpId = lastKnownRpId)
        } catch (e: YaniAccountException) {
            throw LoginException(e.message ?: "Could not start passkey sign-in", e)
        } catch (e: IllegalArgumentException) {
            throw LoginException(e.message ?: "Invalid passkey challenge from server", e)
        }
    }

    override suspend fun loginWithPasskey(
        challengeId: Long,
        authenticationResponseJson: String,
    ): YaniAccount = withContext(Dispatchers.IO) {
        val body = try {
            authenticationResponseJson.toYaniPasskeyAuthBodyDto(challengeId)
        } catch (e: SerializationException) {
            throw LoginException(e.message ?: "Invalid passkey authentication payload", e)
        } catch (e: IllegalArgumentException) {
            throw LoginException(e.message ?: "Incomplete passkey authentication payload", e)
        }
        val token = try {
            api.loginWithPasskey(body)
        } catch (_: YaniCaptchaRequiredException) {
            throw AccountCaptchaRequiredException()
        } catch (e: YaniAccountException) {
            throw LoginException(e.message ?: "Could not sign in with passkey", e)
        }
        accountRepository.signInWithToken(token)
    }
}
