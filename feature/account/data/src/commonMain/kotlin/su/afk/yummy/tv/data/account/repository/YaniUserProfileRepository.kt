package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.KeyedMutex
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.isFresh
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.storage.mapper.toUserProfileSummary
import su.afk.yummy.tv.data.account.storage.mapper.toUserProfileSummaryCache
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.domain.account.repository.UserProfileRepository

class YaniUserProfileRepository(
    private val api: YaniAccountApi,
    private val accountStorage: AccountStorage,
    private val settingsStore: YaniAccountSettingsStore,
) : UserProfileRepository {
    private val fetchLocks = KeyedMutex<Int>()

    override suspend fun getUserProfileSummary(userId: Int): UserProfileSummary =
        withContext(Dispatchers.IO) {
            val languageCode = settingsStore.currentLanguageCode()
            val cached = accountStorage.getUserProfileSummary(userId, languageCode)
            if (cached != null && cached.isFresh(ACCOUNT_MEDIUM_TTL_MS)) {
                return@withContext cached.toUserProfileSummary()
            }
            fetchLocks.withLock(userId) {
                offlineFirstCache(
                    read = { accountStorage.getUserProfileSummary(userId, languageCode) },
                    isFresh = { it.isFresh(ACCOUNT_MEDIUM_TTL_MS) },
                    toDomain = { it.toUserProfileSummary() },
                    fetchAndSave = {
                        val cache = api.getUserProfile(userId).response.toUserProfileSummaryCache(
                            userId = userId,
                            language = languageCode,
                            cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                        )
                        accountStorage.saveUserProfileSummary(cache)
                        cache
                    },
                )
            }
        }

    override suspend fun getCachedUserProfileSummary(userId: Int): UserProfileSummary? =
        withContext(Dispatchers.IO) {
            accountStorage.getUserProfileSummary(userId, settingsStore.currentLanguageCode())
                ?.toUserProfileSummary()
        }
}
