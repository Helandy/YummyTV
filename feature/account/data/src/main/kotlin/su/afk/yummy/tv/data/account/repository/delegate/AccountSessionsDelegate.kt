package su.afk.yummy.tv.data.account.repository.delegate

import io.ktor.client.plugins.ClientRequestException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.storage.account.ACCOUNT_PROFILE_KEY_CURRENT
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.accountProfileUserKey
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.dto.profile.YaniProfileDto
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.storage.mapper.toMigratedProfileEntry
import su.afk.yummy.tv.domain.account.model.AccountSession
import su.afk.yummy.tv.domain.account.model.YaniAccount
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class AccountSessionsDelegate @Inject constructor(
    private val api: YaniAccountApi,
    private val settingsStore: YaniAccountSettingsStore,
    private val yaniAuthPreferences: YaniAuthPreferences,
    private val accountStorage: AccountStorage,
    private val documentCache: DocumentCacheStorage,
    private val animeStorage: AnimeStorage,
    private val authTokenBackup: AuthTokenBackup,
    private val pendingMutationFlusher: PendingMutationFlusher,
    private val profileCache: AccountProfileCacheDelegate,
) {
    fun observeSession(): Flow<AccountSession> =
        combine(yaniAuthPreferences.activeSession, settingsStore.projectedYaniUserId) { session, legacyId ->
            AccountSession(
                isAuthorized = session.token.isNotBlank(),
                userId = if (session.token.isBlank()) 0 else session.userId ?: legacyId,
            )
        }.distinctUntilChanged().flowOn(Dispatchers.IO)

    suspend fun getSession(): AccountSession = observeSession().first()

    suspend fun saveSignIn(profile: YaniProfileDto, token: String): YaniAccount {
        val previous = readOrMigrateSessions()
        val account = profileCache.saveProfileAfterSignIn(profile)
        activate(previous, SavedYaniSessions(account.id, previous.tokensByUserId + (account.id to token)), account)
        runSuspendCatching { authTokenBackup.save(token) }
        return account
    }

    suspend fun getSavedAccounts(): List<YaniAccount> = withContext(Dispatchers.IO) {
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
                return@withContext sessions.tokensByUserId.keys.map { profileCache.accountFor(it) }
            }
            missing
        }

        val hydrated = profileCache.hydrateMissingProfiles(missingTokens)

        AccountSessionLock.mutex.withLock {
            val sessions = readOrMigrateSessions()
            if (hydrated.isNotEmpty()) {
                val now = System.currentTimeMillis()
                hydrated.forEach { profile ->
                    if (profile.id in sessions.tokensByUserId) {
                        runSuspendCatching {
                            profileCache.saveSavedAccountProfile(
                                profile = profile,
                                isActive = sessions.activeUserId == profile.id,
                                cachedAt = now,
                            )
                        }
                    }
                }
            }
            reconcileSettings(sessions)
            sessions.tokensByUserId.keys.map { profileCache.accountFor(it) }
        }
    }

    suspend fun selectSavedAccount(userId: Int) = withContext(Dispatchers.IO) {
        AccountSessionLock.mutex.withLock {
            val sessions = readOrMigrateSessions()
            require(userId in sessions.tokensByUserId)
            if (sessions.activeUserId != userId) {
                activate(sessions, SavedYaniSessions(userId, sessions.tokensByUserId), profileCache.accountFor(userId))
                runSuspendCatching { authTokenBackup.save(sessions.tokensByUserId.getValue(userId)) }
            }
        }
    }

    suspend fun isSavedAccountRejected(userId: Int): Boolean = withContext(Dispatchers.IO) {
        val token = yaniAuthPreferences.readSavedSessions()?.tokensByUserId?.get(userId)
            ?: return@withContext false
        withTimeoutOrNull(SESSION_CHECK_TIMEOUT_MS) {
            runSuspendCatching { api.getProfile(token) }
                .exceptionOrNull()
                ?.let { it is ClientRequestException && it.response.status.value in REJECTED_TOKEN_STATUSES }
                ?: false
        } ?: false
    }

    suspend fun removeSavedAccount(userId: Int) = withContext(Dispatchers.IO) {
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

    suspend fun logout() = withContext(Dispatchers.IO) {
        val requestedUser = getSession().userId
        runSuspendCatching { withTimeoutOrNull(LOGOUT_REQUEST_TIMEOUT_MS) { pendingMutationFlusher.flush() } }
        AccountSessionLock.mutex.withLock {
            val previous = readOrMigrateSessions()
            val userId = previous.activeUserId
            if ((userId ?: 0) != requestedUser) return@withLock
            performLogoutLocked(previous, userId)
        }
    }

    /** При восстановлении после остановки процесса реестр определяет владельца настроек. */
    suspend fun reconcileSettings(sessions: SavedYaniSessions) {
        val id = sessions.activeUserId
        if (settingsStore.projectedYaniUserId.first() == (id ?: 0)) return
        if (id == null && yaniAuthPreferences.readSavedSessions() == null) return
        profileCache.projectAccount(id?.let { profileCache.accountFor(it) })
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
                    ?: profileCache.accountFor(id).toMigratedProfileEntry(key)
                accountStorage.saveProfile(legacyProfile)
            }
            SavedYaniSessions(id, mapOf(id to token)).also { yaniAuthPreferences.writeSavedSessions(it) }
        } else {
            SavedYaniSessions(null, emptyMap())
        }
    }

    /** Выполняет короткую смену сессии даже если экран входа уже ушёл из композиции. */
    private suspend fun activate(previous: SavedYaniSessions, next: SavedYaniSessions, account: YaniAccount?) =
        withContext(NonCancellable) {
            val changed = previous.activeUserId != next.activeUserId
            if (changed) animeStorage.expireAllVideos()
            val oldAccount = previous.activeUserId?.let { profileCache.accountFor(it) }
            try {
                if (changed) settingsStore.clearYaniAccount()
                profileCache.projectAccount(account)
                yaniAuthPreferences.writeSavedSessions(next)
            } catch (error: Exception) {
                runSuspendCatching { profileCache.projectAccount(oldAccount) }
                throw error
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
        documentCache.deleteByPrefix("user:$userId:")
        accountStorage.clearUserScoped(userId)
        settingsStore.clearUserAccountSettings(userId)
    }

    internal companion object {
        const val SESSION_CHECK_TIMEOUT_MS = 1_500L
        const val LOGOUT_REQUEST_TIMEOUT_MS = 5_000L
        val REJECTED_TOKEN_STATUSES = setOf(401, 403)
    }
}
