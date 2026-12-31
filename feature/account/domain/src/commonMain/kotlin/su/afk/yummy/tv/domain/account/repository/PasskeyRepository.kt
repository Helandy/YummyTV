package su.afk.yummy.tv.domain.account.repository

import su.afk.yummy.tv.domain.account.model.PasskeyCreationOptions
import su.afk.yummy.tv.domain.account.model.PasskeyLoginRequest
import su.afk.yummy.tv.domain.account.model.YaniAccount

interface PasskeyRepository {
    /** Запрашивает у сервера параметры создания нового passkey для текущего авторизованного аккаунта. */
    suspend fun getCreationOptions(): PasskeyCreationOptions

    /** Регистрирует созданный на устройстве passkey по JSON-ответу Credential Manager. */
    suspend fun registerPasskey(registrationResponseJson: String)

    /** Запрашивает у сервера одноразовый challenge для входа по passkey. */
    suspend fun getLoginRequest(): PasskeyLoginRequest

    /** Завершает вход по passkey по JSON-ответу Credential Manager и активирует сессию пользователя. */
    suspend fun loginWithPasskey(
        challengeId: Long,
        authenticationResponseJson: String,
    ): YaniAccount
}
