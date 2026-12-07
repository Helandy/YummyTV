package su.afk.yummy.tv.data.account.repository

import io.ktor.client.plugins.ClientRequestException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.isFresh
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.dto.auth.YaniRegistrationBodyDto
import su.afk.yummy.tv.data.account.mapper.toEditableProfile
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.network.YaniAccountException
import su.afk.yummy.tv.data.account.network.YaniCaptchaRequiredException
import su.afk.yummy.tv.data.account.repository.delegate.AccountProfileCacheDelegate
import su.afk.yummy.tv.data.account.repository.delegate.AccountSessionsDelegate
import su.afk.yummy.tv.domain.account.model.AccountCaptchaRequiredException
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.model.AccountUnlinkRejectedException
import su.afk.yummy.tv.domain.account.model.EditableProfile
import su.afk.yummy.tv.domain.account.model.LinkedAccountProvider
import su.afk.yummy.tv.domain.account.model.LoginException
import su.afk.yummy.tv.domain.account.model.RegistrationException
import su.afk.yummy.tv.domain.account.model.UserRegistration
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.data.account.storage.mapper.toAccount as toStoredAccount

class YaniAccountRepository(
    private val api: YaniAccountApi,
    private val settingsStore: YaniAccountSettingsStore,
    private val yaniAuthPreferences: YaniAuthPreferences,
    private val accountStorage: AccountStorage,
    documentCache: DocumentCacheStorage,
    animeStorage: AnimeStorage,
    private val analyticsTracker: AnalyticsTracker,
    private val authTokenBackup: AuthTokenBackup,
    pendingMutationFlusher: PendingMutationFlusher,
) : AccountRepository {

    private val profileCache = AccountProfileCacheDelegate(
        api = api,
        settingsStore = settingsStore,
        accountStorage = accountStorage,
        analyticsTracker = analyticsTracker,
    )

    private val sessionsDelegate = AccountSessionsDelegate(
        api = api,
        settingsStore = settingsStore,
        yaniAuthPreferences = yaniAuthPreferences,
        accountStorage = accountStorage,
        documentCache = documentCache,
        animeStorage = animeStorage,
        authTokenBackup = authTokenBackup,
        pendingMutationFlusher = pendingMutationFlusher,
        profileCache = profileCache,
    )

    override suspend fun login(
        login: String,
        password: String,
        captchaResponse: String?,
    ): YaniAccount = withContext(Dispatchers.IO) {
        val token = try {
            api.login(login, password, captchaResponse)
        } catch (_: YaniCaptchaRequiredException) {
            throw AccountCaptchaRequiredException()
        } catch (e: YaniAccountException) {
            throw LoginException(e.message ?: "Could not sign in")
        }
        signInWithTokenInternal(token)
    }

    override suspend fun signInWithToken(token: String): YaniAccount = withContext(Dispatchers.IO) {
        signInWithTokenInternal(token)
    }

    /** Проверяет новый токен до смены выбранного пользователя. */
    private suspend fun signInWithTokenInternal(token: String): YaniAccount {
        require(token.isNotBlank())
        val profile = api.getProfile(token)
        require(profile.id > 0)
        return AccountSessionLock.mutex.withLock { sessionsDelegate.saveSignIn(profile, token) }
    }

    override suspend fun getSavedAccounts(): List<YaniAccount> =
        sessionsDelegate.getSavedAccounts()

    override suspend fun selectSavedAccount(userId: Int) =
        sessionsDelegate.selectSavedAccount(userId)

    override suspend fun isSavedAccountRejected(userId: Int): Boolean =
        sessionsDelegate.isSavedAccountRejected(userId)

    override suspend fun register(registration: UserRegistration) = withContext(Dispatchers.IO) {
        try {
            api.register(
                YaniRegistrationBodyDto(
                    email = registration.email,
                    password = registration.password,
                    username = registration.username,
                    captchaResponse = registration.captchaResponse,
                    hash = registration.hash,
                    shiki = registration.shikimori,
                    vk = registration.vk,
                ),
            )
        } catch (_: YaniCaptchaRequiredException) {
            throw AccountCaptchaRequiredException()
        } catch (e: YaniAccountException) {
            throw RegistrationException(e.message ?: "Could not register user")
        }
    }

    override suspend fun verifyRegistration(hash: String): YaniAccount =
        withContext(Dispatchers.IO) {
            signInWithTokenInternal(api.verifyRegistration(hash))
        }

    override suspend fun refreshToken(): YaniAccount? = withContext(Dispatchers.IO) {
        AccountSessionLock.mutex.withLock {
            val current = getSession()
            val token = runSuspendCatching { api.refreshToken() }.getOrNull().orEmpty()
            if (token.isBlank()) return@withLock profileCache.getCachedProfileOrNull()
            runSuspendCatching {
                val profile = api.getProfile(token)
                require(profile.id > 0 && (current.userId <= 0 || current.userId == profile.id))
                sessionsDelegate.saveSignIn(profile, token)
            }.getOrElse { profileCache.getCachedProfileOrNull() }
        }
    }

    /**
     * Токен из бэкапа проходит тот же атомарный вход, что и обычный: [signInWithTokenInternal]
     * сначала валидирует его профилем. Запись удаляется, только если сервер токен отверг, —
     * сетевые сбои оставляют её до следующего запуска.
     */
    override suspend fun restoreSessionFromBackup(): YaniAccount? = withContext(Dispatchers.IO) {
        val saved = yaniAuthPreferences.readSavedSessions()
        if (saved != null) {
            AccountSessionLock.mutex.withLock {
                yaniAuthPreferences.readSavedSessions()?.let { sessionsDelegate.reconcileSettings(it) }
            }
            return@withContext null
        }
        if (getSession().isAuthorized) return@withContext null
        val token = authTokenBackup.restore() ?: return@withContext null
        try {
            signInWithTokenInternal(token).also {
                analyticsTracker.track(SESSION_RESTORED_EVENT)
            }
        } catch (error: ClientRequestException) {
            if (error.response.status.value in AccountSessionsDelegate.REJECTED_TOKEN_STATUSES) {
                authTokenBackup.clear()
            }
            null
        } catch (error: Throwable) {
            currentCoroutineContext().ensureActive()
            analyticsTracker.log(TAG, error) { "Session restore from backup failed" }
            null
        }
    }

    override fun observeSession() = sessionsDelegate.observeSession()

    override suspend fun getSession(): AccountSession = sessionsDelegate.getSession()

    override suspend fun getProfile(): YaniAccount = withContext(Dispatchers.IO) {
        val userId = settingsStore.yaniUserId.first()
        val stored = profileCache.getStoredProfile(userId)
        if (stored?.isFresh(ACCOUNT_SHORT_TTL_MS) == true) {
            return@withContext stored.toStoredAccount()
        }

        runSuspendCatching {
            profileCache.saveProfile(api.getProfile())
        }.getOrElse { error ->
            stored?.toStoredAccount()
                ?: throw error
        }
    }

    override suspend fun refreshProfile(): EditableProfile = withContext(Dispatchers.IO) {
        AccountSessionLock.mutex.withLock {
            val profileDto = api.getProfile()
            val savedProfile = profileCache.saveProfile(profileDto)
            settingsStore.setYaniAccount(savedProfile.id, savedProfile.nickname, savedProfile.avatarUrl)
            if (savedProfile.id > 0) accountStorage.deleteUserProfileSummary(savedProfile.id)
            profileDto.toEditableProfile()
        }
    }

    override suspend fun unlinkAccount(provider: LinkedAccountProvider): EditableProfile =
        withContext(Dispatchers.IO) {
            if (!api.unlinkAccount(provider)) throw AccountUnlinkRejectedException()
            val profileDto = api.getProfile()
            profileCache.saveProfile(profileDto)
            profileDto.toEditableProfile()
        }

    override suspend fun updateOnlineStatus(deviceHash: String) = withContext(Dispatchers.IO) {
        api.updateOnline(deviceHash)
    }

    override suspend fun removeSavedAccount(userId: Int) =
        sessionsDelegate.removeSavedAccount(userId)

    override suspend fun logout() =
        sessionsDelegate.logout()

    private companion object {
        const val SESSION_RESTORED_EVENT = "account_session_restored_from_backup"
        const val TAG = "YaniAccountRepository"
    }
}
