package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.isFresh
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.getOrFetchJson
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.account.mapper.toFriendshipStatus
import su.afk.yummy.tv.data.account.mapper.toUserSearchItem
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.storage.mapper.toUserProfileSummary
import su.afk.yummy.tv.data.account.storage.mapper.toUserProfileSummaryCache
import su.afk.yummy.tv.domain.account.model.FriendshipStatus
import su.afk.yummy.tv.domain.account.model.UserProfileSummary
import su.afk.yummy.tv.domain.account.model.UserSearchItem
import su.afk.yummy.tv.domain.account.repository.UserDirectoryRepository

class YaniUserDirectoryRepository(
    private val api: YaniAccountApi,
    private val storage: AccountStorage,
    private val settingsStore: YaniAccountSettingsStore,
    private val documentCache: DocumentCacheStorage,
) : UserDirectoryRepository {
    override suspend fun search(query: String, limit: Int, offset: Int): List<UserSearchItem> =
        withContext(Dispatchers.IO) {
            val normalizedQuery = query.trim().lowercase()
            documentCache.getOrFetchJson(
                cacheKey = "user-search:$normalizedQuery:$limit:$offset",
                ttlMs = ACCOUNT_USER_SEARCH_TTL_MS,
            ) {
                api.searchUsers(query, limit, offset)
            }
                .filter { it.id > 0 && it.nickname.isNotBlank() }
                .map { it.toUserSearchItem() }
        }

    override suspend fun getProfileByNickname(nickname: String): UserProfileSummary =
        withContext(Dispatchers.IO) {
            val language = settingsStore.currentLanguageCode()
            offlineFirstCache(
                read = { storage.getUserProfileSummaryByNickname(nickname, language) },
                isFresh = { it.isFresh(ACCOUNT_MEDIUM_TTL_MS) },
                toDomain = { it.toUserProfileSummary() },
                fetchAndSave = {
                    val profile = api.getUserProfileByNickname(nickname).response
                    val cache = profile.toUserProfileSummaryCache(
                        userId = profile.id,
                        language = language,
                        cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                    )
                    storage.saveUserProfileSummary(cache)
                    cache
                },
            )
        }

    override suspend fun getFriendship(userId: Int, friendId: Int): FriendshipStatus =
        withContext(Dispatchers.IO) {
            api.getFriendshipStatus(userId, friendId).toFriendshipStatus()
        }

    override suspend fun addFriend(userId: Int, friendId: Int) = withContext(Dispatchers.IO) {
        api.addFriend(userId, friendId)
        invalidateFriendCaches(userId, friendId)
    }

    override suspend fun removeFriend(userId: Int, friendId: Int) = withContext(Dispatchers.IO) {
        api.removeFriend(userId, friendId)
        invalidateFriendCaches(userId, friendId)
    }

    private suspend fun invalidateFriendCaches(userId: Int, friendId: Int) {
        storage.deleteUserFriends(userId)
        storage.deleteUserFriends(friendId)
        storage.deleteUserProfileSummary(userId)
        storage.deleteUserProfileSummary(friendId)
    }
}
