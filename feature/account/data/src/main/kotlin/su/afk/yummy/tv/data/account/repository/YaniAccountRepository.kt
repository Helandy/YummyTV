package su.afk.yummy.tv.data.account.repository

import io.ktor.client.plugins.ClientRequestException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.storage.account.ACCOUNT_PROFILE_KEY_CURRENT
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.accountProfileUserKey
import su.afk.yummy.tv.core.storage.account.isFresh
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.dto.auth.YaniRegistrationBodyDto
import su.afk.yummy.tv.data.account.dto.profile.YaniProfileDto
import su.afk.yummy.tv.data.account.mapper.toAccount
import su.afk.yummy.tv.data.account.mapper.toEditableProfile
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.network.YaniAccountException
import su.afk.yummy.tv.data.account.network.YaniCaptchaRequiredException
import su.afk.yummy.tv.data.account.storage.mapper.toMigratedProfileEntry
import su.afk.yummy.tv.data.account.storage.mapper.toProfileEntry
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
    private val documentCache: DocumentCacheStorage,
    private val animeStorage: AnimeStorage,
    private val analyticsTracker: AnalyticsTracker,
    private val authTokenBackup: AuthTokenBackup,
    private val pendingMutationFlusher: PendingMutationFlusher,
) : AccountRepository {

    override suspend fun login(
        login: String,
        password: String,
        captchaResponse: String?,
    ): YaniAccount = withContext(Dispatchers.IO) {
        val token = try {
            api.login(login, password, captchaResponse)
        } catch (e: YaniCaptchaRequiredException) {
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
        return AccountSessionLock.mutex.withLock { saveSignIn(profile, token) }
    }

    private suspend fun saveSignIn(profile: YaniProfileDto, token: String): YaniAccount {
        val previous = readOrMigrateSessions()
        val account = saveProfileAfterSignIn(profile)
        activate(previous, SavedYaniSessions(account.id, previous.tokensByUserId + (account.id to token)), account)
        runSuspendCatching { authTokenBackup.save(token) }
        return account
    }

    override suspend fun getSavedAccounts(): List<YaniAccount> = withContext(Dispatchers.IO) {
        val missingTokens = AccountSessionLock.mutex.withLock {
            val sessions = readOrMigrateSessions()
            reconcileSettings(sessions)
            val missing = sessions.tokensByUserId.entries.mapNotNull { (userId, token) ->
                if (token.isNotBlank() && accountStorage.getProfile(accountProfileUserKey(userId)) == null) {
                    userId to token
                } else {
                    null
                }
            }
            if (missing.isEmpty()) {
                return@withContext sessions.tokensByUserId.keys.map { accountFor(it) }
            }
            missing
        }

        val hydrated = hydrateMissingProfiles(missingTokens)

        AccountSessionLock.mutex.withLock {
            val sessions = readOrMigrateSessions()
            if (hydrated.isNotEmpty()) {
                val now = System.currentTimeMillis()
                hydrated.forEach { profile ->
                    if (profile.id in sessions.tokensByUserId) {
                        runSuspendCatching {
                            saveSavedAccountProfile(
                                profile = profile,
                                isActive = sessions.activeUserId == profile.id,
                                cachedAt = now,
                            )
                        }
                    }
                }
            }
            reconcileSettings(sessions)
            sessions.tokensByUserId.keys.map { accountFor(it) }
        }
    }

    private suspend fun hydrateMissingProfiles(missingTokens: List<Pair<Int, String>>): List<YaniProfileDto> =
        coroutineScope {
            missingTokens.map { (userId, token) ->
                async {
                    withTimeoutOrNull(PROFILE_HYDRATE_TIMEOUT_MS) {
                        runSuspendCatching { api.getProfile(token) }.getOrNull()
                    }?.takeIf { it.id == userId }
                }
            }.awaitAll().filterNotNull()
        }

    private suspend fun saveSavedAccountProfile(
        profile: YaniProfileDto,
        isActive: Boolean,
        cachedAt: Long,
    ) {
        val entry = profile.toProfileEntry(accountProfileUserKey(profile.id), cachedAt)
        accountStorage.saveProfile(entry)
        if (isActive) {
            accountStorage.saveProfile(profile.toProfileEntry(ACCOUNT_PROFILE_KEY_CURRENT, cachedAt))
            projectAccount(entry.toStoredAccount())
        }
    }

    override suspend fun selectSavedAccount(userId: Int) = withContext(Dispatchers.IO) {
        AccountSessionLock.mutex.withLock {
            val sessions = readOrMigrateSessions()
            require(userId in sessions.tokensByUserId)
            if (sessions.activeUserId != userId) {
                activate(sessions, SavedYaniSessions(userId, sessions.tokensByUserId), accountFor(userId))
                runSuspendCatching { authTokenBackup.save(sessions.tokensByUserId.getValue(userId)) }
            }
        }
    }

    override suspend fun isSavedAccountRejected(userId: Int): Boolean = withContext(Dispatchers.IO) {
        val token = yaniAuthPreferences.readSavedSessions()?.tokensByUserId?.get(userId)
            ?: return@withContext false
        withTimeoutOrNull(SESSION_CHECK_TIMEOUT_MS) {
            runSuspendCatching { api.getProfile(token) }
                .exceptionOrNull()
                ?.let { it is ClientRequestException && it.response.status.value in REJECTED_TOKEN_STATUSES }
                ?: false
        } ?: false
    }

    /** Первая запись реестра наследует только известного владельца текущего токена. */
    private suspend fun readOrMigrateSessions(): SavedYaniSessions {
        yaniAuthPreferences.readSavedSessions()?.let { return it }
        val id = settingsStore.yaniUserId.first()
        val token = yaniAuthPreferences.refreshToken.first()
        return if (id > 0 && token.isNotBlank()) {
            val key = accountProfileUserKey(id)
            if (accountStorage.getProfile(key) == null) {
                val legacyProfile = accountStorage.getProfile(ACCOUNT_PROFILE_KEY_CURRENT)
                    ?.takeIf { it.userId == id }
                    ?.copy(profileKey = key)
                    ?: accountFor(id).toMigratedProfileEntry(key)
                accountStorage.saveProfile(legacyProfile)
            }
            SavedYaniSessions(id, mapOf(id to token)).also { yaniAuthPreferences.writeSavedSessions(it) }
        } else {
            SavedYaniSessions(null, emptyMap())
        }
    }

    private suspend fun accountFor(userId: Int): YaniAccount =
        accountStorage.getProfile(accountProfileUserKey(userId))?.toStoredAccount()
            ?: YaniAccount(
                id = userId,
                nickname = if (settingsStore.yaniUserId.first() == userId) {
                    settingsStore.yaniNickname.first().ifBlank { userId.toString() }
                } else {
                    userId.toString()
                },
                avatarUrl = if (settingsStore.yaniUserId.first() == userId) {
                    settingsStore.yaniAvatarUrl.first().ifBlank { null }
                } else {
                    null
                },
            )

    /** При восстановлении после остановки процесса реестр определяет владельца настроек. */
    private suspend fun reconcileSettings(sessions: SavedYaniSessions) {
        val id = sessions.activeUserId
        if (settingsStore.projectedYaniUserId.first() == (id ?: 0)) return
        if (id == null && yaniAuthPreferences.readSavedSessions() == null) return
        projectAccount(id?.let { accountFor(it) })
    }

    private suspend fun projectAccount(account: YaniAccount?) {
        if (account == null) {
            settingsStore.clearYaniAccount()
        } else {
            settingsStore.setYaniAccount(account.id, account.nickname, account.avatarUrl)
        }
    }

    /** Выполняет короткую смену сессии даже если экран входа уже ушёл из композиции. */
    private suspend fun activate(previous: SavedYaniSessions, next: SavedYaniSessions, account: YaniAccount?) =
        withContext(NonCancellable) {
            val changed = previous.activeUserId != next.activeUserId
            if (changed) animeStorage.expireAllVideos()
            val oldAccount = previous.activeUserId?.let { accountFor(it) }
            try {
                if (changed) settingsStore.clearYaniAccount()
                projectAccount(account)
                yaniAuthPreferences.writeSavedSessions(next)
            } catch (error: Exception) {
                runSuspendCatching { projectAccount(oldAccount) }
                throw error
            }
        }

    /** Кэш профиля не критичен для входа — он всё равно перечитается через [getProfile]. */
    private suspend fun saveProfileAfterSignIn(profile: YaniProfileDto): YaniAccount =
        runSuspendCatching {
            saveProfile(profile)
        }.getOrElse { error ->
            analyticsTracker.reportError("Sign-in profile cache write failed", error, SIGN_IN_GROUP)
            profile.toAccount()
        }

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
            if (token.isBlank()) return@withLock getCachedProfileOrNull()
            runSuspendCatching {
                val profile = api.getProfile(token)
                require(profile.id > 0 && (current.userId <= 0 || current.userId == profile.id))
                saveSignIn(profile, token)
            }.getOrElse { getCachedProfileOrNull() }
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
                yaniAuthPreferences.readSavedSessions()?.let { reconcileSettings(it) }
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
            if (error.response.status.value in REJECTED_TOKEN_STATUSES) authTokenBackup.clear()
            null
        } catch (error: Throwable) {
            currentCoroutineContext().ensureActive()
            analyticsTracker.log(TAG, error) { "Session restore from backup failed" }
            null
        }
    }

    override fun observeSession() =
        combine(yaniAuthPreferences.activeSession, settingsStore.projectedYaniUserId) { session, legacyId ->
            AccountSession(
                isAuthorized = session.token.isNotBlank(),
                userId = if (session.token.isBlank()) 0 else session.userId ?: legacyId,
            )
        }.distinctUntilChanged().flowOn(Dispatchers.IO)

    override suspend fun getSession(): AccountSession = observeSession().first()

    override suspend fun getProfile(): YaniAccount =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.yaniUserId.first()
            val stored = getStoredProfile(userId)
            if (stored?.isFresh(ACCOUNT_SHORT_TTL_MS) == true) {
                return@withContext stored.toStoredAccount()
            }

            runSuspendCatching {
                saveProfile(api.getProfile())
            }.getOrElse { error ->
                stored?.toStoredAccount()
                    ?: throw error
            }
        }

    override suspend fun refreshProfile(): EditableProfile = withContext(Dispatchers.IO) {
        AccountSessionLock.mutex.withLock {
            val profileDto = api.getProfile()
            val savedProfile = saveProfile(profileDto)
            settingsStore.setYaniAccount(savedProfile.id, savedProfile.nickname, savedProfile.avatarUrl)
            if (savedProfile.id > 0) accountStorage.deleteUserProfileSummary(savedProfile.id)
            profileDto.toEditableProfile()
        }
    }

    override suspend fun unlinkAccount(provider: LinkedAccountProvider): EditableProfile =
        withContext(Dispatchers.IO) {
            if (!api.unlinkAccount(provider)) throw AccountUnlinkRejectedException()
            val profileDto = api.getProfile()
            saveProfile(profileDto)
            profileDto.toEditableProfile()
        }

    override suspend fun updateOnlineStatus(deviceHash: String) = withContext(Dispatchers.IO) {
        api.updateOnline(deviceHash)
    }

    override suspend fun removeSavedAccount(userId: Int) = withContext(Dispatchers.IO) {
        if (getSession().userId == userId) {
            logout()
            return@withContext
        }
        AccountSessionLock.mutex.withLock {
            val previous = readOrMigrateSessions()
            if (userId !in previous.tokensByUserId) return@withLock
            if (previous.activeUserId == userId) {
                // Аккаунт стал активным между проверками — выполняем полный выход.
                performLogoutLocked(previous, userId)
                return@withLock
            }
            withContext(NonCancellable) {
                val remaining = previous.tokensByUserId - userId
                yaniAuthPreferences.writeSavedSessions(SavedYaniSessions(previous.activeUserId, remaining))
                clearRemovedAccountData(userId)
            }
        }
    }

    override suspend fun logout() = withContext(Dispatchers.IO) {
        val requestedUser = getSession().userId
        runSuspendCatching { withTimeoutOrNull(LOGOUT_REQUEST_TIMEOUT_MS) { pendingMutationFlusher.flush() } }
        AccountSessionLock.mutex.withLock {
            val previous = readOrMigrateSessions()
            val userId = previous.activeUserId
            if ((userId ?: 0) != requestedUser) return@withLock
            performLogoutLocked(previous, userId)
        }
    }

    private suspend fun performLogoutLocked(previous: SavedYaniSessions, userId: Int?) {
        withContext(NonCancellable) {
            runSuspendCatching { withTimeoutOrNull(LOGOUT_REQUEST_TIMEOUT_MS) { api.logout() } }
            val remaining = previous.tokensByUserId - (userId ?: 0)
            activate(previous, SavedYaniSessions(null, remaining), null)
            val fallbackToken = remaining.values.firstOrNull()
            if (fallbackToken != null) {
                runSuspendCatching { authTokenBackup.save(fallbackToken) }
            } else {
                authTokenBackup.clear()
            }
            if (userId != null) {
                clearRemovedAccountData(userId)
            }
        }
    }

    private suspend fun clearRemovedAccountData(userId: Int) {
        documentCache.deleteByPrefix(userDocumentCachePrefix(userId))
        accountStorage.clearUserScoped(userId)
        settingsStore.clearUserAccountSettings(userId)
    }

    private suspend fun saveProfile(
        profile: YaniProfileDto,
        cachedAt: Long = System.currentTimeMillis(),
    ): YaniAccount {
        if (profile.id <= 0) return profile.toAccount()
        val entry = profile.toProfileEntry(ACCOUNT_PROFILE_KEY_CURRENT, cachedAt)
        accountStorage.saveProfile(entry)
        accountStorage.saveProfile(
            profile.toProfileEntry(
                accountProfileUserKey(profile.id),
                cachedAt,
            ),
        )
        // Возвращаем через тот же cache->domain маппер, что и при чтении из кэша, чтобы
        // свежая загрузка не расходилась с последующим чтением.
        return entry.toStoredAccount()
    }

    private suspend fun getCachedProfileOrNull(): YaniAccount? {
        val userId = settingsStore.yaniUserId.first()
        return getStoredProfile(userId)?.toStoredAccount()
    }

    private suspend fun getStoredProfile(userId: Int) =
        accountStorage.getProfile(profileStorageKey(userId))

    private fun profileStorageKey(userId: Int): String =
        if (userId > 0) accountProfileUserKey(userId) else ACCOUNT_PROFILE_KEY_CURRENT

    private fun userDocumentCachePrefix(userId: Int): String = "user:$userId:"

    private companion object {
        const val SIGN_IN_GROUP = "sign_in"
        const val SESSION_CHECK_TIMEOUT_MS = 1_500L
        const val PROFILE_HYDRATE_TIMEOUT_MS = 2_500L
        const val LOGOUT_REQUEST_TIMEOUT_MS = 5_000L
        const val SESSION_RESTORED_EVENT = "account_session_restored_from_backup"
        const val TAG = "YaniAccountRepository"
        val REJECTED_TOKEN_STATUSES = setOf(401, 403)
    }
}
