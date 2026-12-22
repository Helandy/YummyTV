package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.KeyedMutex
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.isFresh
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.storage.mapper.YaniUserStatsDtoBundle
import su.afk.yummy.tv.data.account.storage.mapper.toUserStatsCache
import su.afk.yummy.tv.domain.account.model.UserStats
import su.afk.yummy.tv.domain.account.repository.UserStatsRepository
import su.afk.yummy.tv.data.account.storage.mapper.toUserStats as toStoredUserStats

class YaniUserStatsRepository(
    private val api: YaniAccountApi,
    private val accountStorage: AccountStorage,
    private val settingsStore: YaniAccountSettingsStore,
) : UserStatsRepository {
    private val fetchLocks = KeyedMutex<Int>()

    override suspend fun getUserStats(userId: Int): UserStats = withContext(Dispatchers.IO) {
        val languageCode = settingsStore.currentLanguageCode()
        val cached = accountStorage.getUserStats(userId, languageCode)
        if (cached != null && cached.isFresh(ACCOUNT_STATS_TTL_MS)) {
            return@withContext cached.toStoredUserStats()
        }
        fetchLocks.withLock(userId) {
            offlineFirstCache(
                read = { accountStorage.getUserStats(userId, languageCode) },
                isFresh = { it.isFresh(ACCOUNT_STATS_TTL_MS) },
                toDomain = { it.toStoredUserStats() },
                fetchAndSave = { fetchUserStats(userId, languageCode) },
            )
        }
    }

    override suspend fun getCachedUserStats(userId: Int): UserStats? = withContext(Dispatchers.IO) {
        accountStorage.getUserStats(userId, settingsStore.currentLanguageCode())?.toStoredUserStats()
    }

    private suspend fun fetchUserStats(userId: Int, languageCode: String) =
        coroutineScope {
            val genres = async { api.getUserStatsGenres(userId) }
            val ratings = async { api.getUserStatsRatings(userId) }
            val lists = async { api.getUserStatsLists(userId) }
            val types = async { api.getUserStatsTypes(userId) }

            val cache = YaniUserStatsDtoBundle(
                genres = genres.await(),
                ratings = ratings.await(),
                lists = lists.await(),
                types = types.await(),
            ).toUserStatsCache(
                userId = userId,
                language = languageCode,
                cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
            accountStorage.saveUserStats(cache)
            cache
        }
}
