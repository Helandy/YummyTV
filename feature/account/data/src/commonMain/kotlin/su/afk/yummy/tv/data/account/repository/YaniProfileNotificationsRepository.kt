package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.preferences.settings.currentUserId
import su.afk.yummy.tv.core.storage.account.AccountNotificationAnimeEntry
import su.afk.yummy.tv.core.storage.account.AccountNotificationCountsCache
import su.afk.yummy.tv.core.storage.account.AccountNotificationsPageCache
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.isFresh
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.storage.mapper.toNotificationAnimeEntry
import su.afk.yummy.tv.data.account.storage.mapper.toNotificationCounts
import su.afk.yummy.tv.data.account.storage.mapper.toNotificationCountsCache
import su.afk.yummy.tv.data.account.storage.mapper.toNotifications
import su.afk.yummy.tv.data.account.storage.mapper.toNotificationsPageCache
import su.afk.yummy.tv.data.account.storage.mapper.toUnreadNotificationCounts
import su.afk.yummy.tv.domain.account.model.NotificationCount
import su.afk.yummy.tv.domain.account.model.ProfileNotification
import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository

class YaniProfileNotificationsRepository(
    private val api: YaniAccountApi,
    private val accountStorage: AccountStorage,
    private val settingsStore: YaniAccountSettingsStore,
) : ProfileNotificationsRepository {
    /**
     * Первая страница уведомлений (`limit=50, offset=0`) и счётчики непрочитанных строятся из
     * одного и того же ответа сервера. Мьютекс схлопывает одновременные запросы от `MainViewModel`,
     * `AccountViewModel` и `NotificationsViewModel` в один сетевой вызов.
     */
    private val firstPageMutex = Mutex()
    private val invalidationVersion = MutableStateFlow(0L)

    override suspend fun getNotifications(limit: Int, offset: Int): List<ProfileNotification> =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            val languageCode = settingsStore.currentLanguageCode()
            if (userId > 0 && offset == 0 && limit == FIRST_PAGE_SIZE) {
                val cached = accountStorage.getNotifications(userId, languageCode, limit, offset)
                if (cached != null && cached.isFresh(ACCOUNT_NOTIFICATIONS_TTL_MS)) {
                    return@withContext cached.toNotifications()
                }
                firstPageMutex.withLock {
                    offlineFirstCache(
                        read = { accountStorage.getNotifications(userId, languageCode, limit, offset) },
                        isFresh = { it.isFresh(ACCOUNT_NOTIFICATIONS_TTL_MS) },
                        toDomain = { it.toNotifications() },
                        fetchAndSave = { fetchFirstPageAndCounts(userId, languageCode).first },
                    )
                }
            } else {
                getNotificationsPage(userId, languageCode, limit, offset)
            }
        }

    override suspend fun getCachedNotifications(limit: Int): List<ProfileNotification>? =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            if (userId <= 0) return@withContext null
            accountStorage.getNotifications(userId, settingsStore.currentLanguageCode(), limit, 0)
                ?.toNotifications()
        }

    override suspend fun getNotificationCounts(): List<NotificationCount> =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            if (userId <= 0) return@withContext emptyList()
            val cached = accountStorage.getNotificationCounts(userId)
            if (cached != null && cached.isFresh(ACCOUNT_NOTIFICATIONS_TTL_MS)) {
                return@withContext cached.toNotificationCounts()
            }
            val languageCode = settingsStore.currentLanguageCode()
            firstPageMutex.withLock {
                offlineFirstCache(
                    read = { accountStorage.getNotificationCounts(userId) },
                    isFresh = { it.isFresh(ACCOUNT_NOTIFICATIONS_TTL_MS) },
                    toDomain = { it.toNotificationCounts() },
                    fetchAndSave = { fetchFirstPageAndCounts(userId, languageCode).second },
                )
            }
        }

    override suspend fun resolveAnimeIdBySlug(slug: String): Int? =
        withContext(Dispatchers.IO) {
            offlineFirstCache(
                read = { accountStorage.getNotificationAnime(slug) },
                isFresh = { entry ->
                    val ttl = if (entry.animeId != null) NOTIFICATION_SLUG_TTL_MS else ACCOUNT_LONG_TTL_MS
                    entry.isFresh(ttl)
                },
                toDomain = { it.animeId },
                fetchAndSave = { fetchNotificationAnime(slug) },
            )
        }

    override suspend fun markNotificationRead(id: Int): Boolean =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            api.markNotificationRead(id).also {
                invalidateNotifications(userId)
            }
        }

    override suspend fun markAllNotificationsRead(): Boolean =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            api.markAllNotificationsRead().also {
                invalidateNotifications(userId)
            }
        }

    override suspend fun deleteNotification(id: Int): Boolean =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            api.deleteNotification(id).also {
                invalidateNotifications(userId)
            }
        }

    override suspend fun deleteAllNotifications(): Boolean =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            api.deleteAllNotifications().also {
                invalidateNotifications(userId)
            }
        }

    private suspend fun getNotificationsPage(
        userId: Int,
        languageCode: String,
        limit: Int,
        offset: Int,
    ): List<ProfileNotification> = offlineFirstCache(
        read = { accountStorage.getNotifications(userId, languageCode, limit, offset) },
        isFresh = { it.isFresh(ACCOUNT_NOTIFICATIONS_TTL_MS) },
        toDomain = { it.toNotifications() },
        fetchAndSave = { fetchNotifications(userId, languageCode, limit, offset) },
    )

    private suspend fun fetchNotifications(
        userId: Int,
        languageCode: String,
        limit: Int,
        offset: Int,
    ): AccountNotificationsPageCache {
        val cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val cache = api.getNotifications(limit = limit, offset = offset).toNotificationsPageCache(
            userId = userId,
            language = languageCode,
            limit = limit,
            offset = offset,
            cachedAt = cachedAt,
        )
        accountStorage.saveNotifications(
            cache,
            prunePagesCachedBefore = cachedAt - ACCOUNT_PAGE_CACHE_RETENTION_MS,
        )
        return cache
    }

    /** Загружает первую страницу ленты и одним ответом обновляет кэш и списка, и счётчиков непрочитанных. */
    private suspend fun fetchFirstPageAndCounts(
        userId: Int,
        languageCode: String,
    ): Pair<AccountNotificationsPageCache, AccountNotificationCountsCache> {
        val versionBeforeFetch = invalidationVersion.value
        val dtos = api.getNotifications(limit = FIRST_PAGE_SIZE, offset = 0)
        val cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val pageCache = dtos.toNotificationsPageCache(
            userId = userId,
            language = languageCode,
            limit = FIRST_PAGE_SIZE,
            offset = 0,
            cachedAt = cachedAt,
        )
        val countsCache = dtos.toUnreadNotificationCounts().toNotificationCountsCache(
            userId = userId,
            cachedAt = cachedAt,
        )
        if (invalidationVersion.value == versionBeforeFetch) {
            accountStorage.saveNotifications(
                pageCache,
                prunePagesCachedBefore = cachedAt - ACCOUNT_PAGE_CACHE_RETENTION_MS,
            )
            accountStorage.saveNotificationCounts(countsCache)
        }
        return pageCache to countsCache
    }

    private suspend fun fetchNotificationAnime(slug: String): AccountNotificationAnimeEntry {
        val entry = api.getNotificationAnimeId(slug)
            .toNotificationAnimeEntry(
                slug = slug,
                cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
        accountStorage.saveNotificationAnime(entry)
        return entry
    }

    private suspend fun invalidateNotifications(userId: Int) {
        if (userId <= 0) return
        invalidationVersion.update { it + 1 }
        accountStorage.deleteNotifications(userId)
        accountStorage.deleteNotificationCounts(userId)
    }

    private companion object {
        const val FIRST_PAGE_SIZE = 50
    }
}
