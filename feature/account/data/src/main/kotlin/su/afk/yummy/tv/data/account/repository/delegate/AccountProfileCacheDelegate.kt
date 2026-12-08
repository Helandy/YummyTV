package su.afk.yummy.tv.data.account.repository.delegate

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.account.ACCOUNT_PROFILE_KEY_CURRENT
import su.afk.yummy.tv.core.storage.account.AccountProfileEntry
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.accountProfileUserKey
import su.afk.yummy.tv.data.account.dto.profile.YaniProfileDto
import su.afk.yummy.tv.data.account.mapper.toAccount
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.storage.mapper.toProfileEntry
import su.afk.yummy.tv.domain.account.model.YaniAccount
import javax.inject.Inject
import javax.inject.Singleton
import su.afk.yummy.tv.data.account.storage.mapper.toAccount as toStoredAccount

@Singleton
internal class AccountProfileCacheDelegate @Inject constructor(
    private val api: YaniAccountApi,
    private val settingsStore: YaniAccountSettingsStore,
    private val accountStorage: AccountStorage,
    private val analyticsTracker: AnalyticsTracker,
) {
    suspend fun accountFor(userId: Int): YaniAccount =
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

    suspend fun projectAccount(account: YaniAccount?) {
        if (account == null) {
            settingsStore.clearYaniAccount()
        } else {
            settingsStore.setYaniAccount(account.id, account.nickname, account.avatarUrl)
        }
    }

    /** Кэш профиля не критичен для входа — он всё равно перечитается через `getProfile`. */
    suspend fun saveProfileAfterSignIn(profile: YaniProfileDto): YaniAccount =
        runSuspendCatching {
            saveProfile(profile)
        }.getOrElse { error ->
            analyticsTracker.reportError("Sign-in profile cache write failed", error, SIGN_IN_GROUP)
            profile.toAccount()
        }

    suspend fun saveProfile(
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

    suspend fun saveSavedAccountProfile(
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

    suspend fun hydrateMissingProfiles(missingTokens: List<Pair<Int, String>>): List<YaniProfileDto> =
        coroutineScope {
            missingTokens.map { (userId, token) ->
                async {
                    withTimeoutOrNull(PROFILE_HYDRATE_TIMEOUT_MS) {
                        runSuspendCatching { api.getProfile(token) }.getOrNull()
                    }?.takeIf { it.id == userId }
                }
            }.awaitAll().filterNotNull()
        }

    suspend fun getCachedProfileOrNull(): YaniAccount? {
        val userId = settingsStore.yaniUserId.first()
        return getStoredProfile(userId)?.toStoredAccount()
    }

    suspend fun getStoredProfile(userId: Int): AccountProfileEntry? =
        accountStorage.getProfile(profileStorageKey(userId))

    private fun profileStorageKey(userId: Int): String =
        if (userId > 0) accountProfileUserKey(userId) else ACCOUNT_PROFILE_KEY_CURRENT

    private companion object {
        const val SIGN_IN_GROUP = "sign_in"
        const val PROFILE_HYDRATE_TIMEOUT_MS = 2_500L
    }
}
