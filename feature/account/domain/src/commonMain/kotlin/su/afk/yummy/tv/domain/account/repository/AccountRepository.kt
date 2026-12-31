package su.afk.yummy.tv.domain.account.repository

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.model.EditableProfile
import su.afk.yummy.tv.domain.account.model.LinkedAccountProvider
import su.afk.yummy.tv.domain.account.model.UserRegistration
import su.afk.yummy.tv.domain.account.model.YaniAccount

interface AccountRepository {
    suspend fun login(
        login: String,
        password: String,
        captchaResponse: String? = null,
    ): YaniAccount
    suspend fun register(registration: UserRegistration)

    /** Завершает вход по уже полученному токену: профиль, настройки аккаунта, очистка чужого кэша. */
    suspend fun signInWithToken(token: String): YaniAccount
    suspend fun verifyRegistration(hash: String): YaniAccount
    suspend fun refreshToken(): YaniAccount?

    suspend fun restoreSessionFromBackup(): YaniAccount?
    fun observeSession(): Flow<AccountSession>
    suspend fun getSession(): AccountSession
    suspend fun getProfile(): YaniAccount
    suspend fun refreshProfile(): EditableProfile
    suspend fun unlinkAccount(provider: LinkedAccountProvider): EditableProfile
    suspend fun updateOnlineStatus(deviceHash: String)
    suspend fun getSavedAccounts(): List<YaniAccount>
    suspend fun selectSavedAccount(userId: Int)

    /** Проверяет явный отказ сервера; отсутствие сети оставляет сессию доступной. */
    suspend fun isSavedAccountRejected(userId: Int): Boolean

    /** Удаляет сохранённый аккаунт с устройства и очищает его локальные данные. */
    suspend fun removeSavedAccount(userId: Int)

    suspend fun logout()
}
