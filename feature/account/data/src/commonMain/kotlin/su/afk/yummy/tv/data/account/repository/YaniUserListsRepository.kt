package su.afk.yummy.tv.data.account.repository

import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.preferences.settings.currentUserId
import su.afk.yummy.tv.core.network.yani.MirrorDataSkippedException
import su.afk.yummy.tv.core.storage.account.AccountAnimeListStateEntry
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.account.AccountUserListCache
import su.afk.yummy.tv.core.storage.account.isFresh
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.storage.mapper.toAnimeListStateEntry
import su.afk.yummy.tv.data.account.storage.mapper.toMergedUserListItems
import su.afk.yummy.tv.data.account.storage.mapper.toUpdatedAnimeListStateEntry
import su.afk.yummy.tv.data.account.storage.mapper.toUserListCache
import su.afk.yummy.tv.data.account.storage.mapper.toUserListItems
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.account.model.UserAnimeListsHiddenException
import su.afk.yummy.tv.domain.account.model.UserAnimeListItem
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.data.account.storage.mapper.toUserListItem as toStoredUserListItem

/** Пустой ответ при стольких и более сохранённых записях в списках считается сбоем, а не очисткой пользователем. */
private const val SUSPICIOUS_EMPTY_LISTS_THRESHOLD = 10
private const val FAVORITES_LIST_ID = 4
private val ALL_LIST_IDS = UserAnimeList.entries.map(UserAnimeList::id) + FAVORITES_LIST_ID

class YaniUserListsRepository(
    private val api: YaniAccountApi,
    private val accountStorage: AccountStorage,
    private val settingsStore: YaniAccountSettingsStore,
) : UserListsRepository {

    override suspend fun getAllUserLists(
        userId: Int,
        forceRefresh: Boolean,
    ): List<UserAnimeListItem> =
        withContext(Dispatchers.IO) {
            val languageCode = settingsStore.currentLanguageCode()
            offlineFirstCache(
                forceRefresh = forceRefresh,
                // Только полный набор списков (все ALL_LIST_IDS) считается валидным кэшем —
                // частичный набор ведёт себя как "кэша нет" и во fresh-, и в fallback-ветке.
                read = {
                    ALL_LIST_IDS.mapNotNull { listId ->
                        accountStorage.getUserList(userId, listId, languageCode)
                    }.takeIf { it.size == ALL_LIST_IDS.size }
                },
                isFresh = { it.all { entry -> entry.isFresh(ACCOUNT_SHORT_TTL_MS) } },
                toDomain = { it.toMergedUserListItems(FAVORITES_LIST_ID) },
                fetchAndSave = { fetchAllUserLists(userId, languageCode) },
            )
        }

    override suspend fun getUserList(
        userId: Int,
        list: UserAnimeList,
        forceRefresh: Boolean,
    ): List<UserAnimeListItem> =
        withContext(Dispatchers.IO) {
            getUserList(userId, list.id, forceRefresh)
        }

    override suspend fun getUserFavorites(
        userId: Int,
        forceRefresh: Boolean,
    ): List<UserAnimeListItem> =
        withContext(Dispatchers.IO) {
            getUserList(userId, FAVORITES_LIST_ID, forceRefresh)
        }

    override suspend fun hasCachedUserLists(userId: Int): Boolean =
        withContext(Dispatchers.IO) {
            accountStorage.hasUserListCache(userId)
        }

    override suspend fun getAnimeListState(animeId: Int, forceRefresh: Boolean): UserAnimeListItem? =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            if (userId <= 0) return@withContext null

            if (!forceRefresh) {
                accountStorage.getAnimeListState(userId, animeId)
                    ?.takeIf { it.isFresh(ANIME_LIST_STATE_TTL_MS) }
                    ?.let { return@withContext it.toStoredUserListItem() }

                deriveAnimeListStateFromCachedUserLists(userId, animeId)
                    ?.let { return@withContext it.toStoredUserListItem() }
            }

            offlineFirstCache(
                forceRefresh = forceRefresh,
                read = { accountStorage.getAnimeListState(userId, animeId) },
                isFresh = { it.isFresh(ANIME_LIST_STATE_TTL_MS) },
                toDomain = { it.toStoredUserListItem() },
                fetchAndSave = { fetchAnimeListState(userId, animeId) },
            )
        }

    /**
     * Если полный кэш пользовательских списков (`GET /users/{id}/lists`) свежий и не инвалидирован,
     * статус любого тайтла (в каком списке и в избранном ли) выводится локально без `GET /anime/{id}/list`.
     */
    private suspend fun deriveAnimeListStateFromCachedUserLists(
        userId: Int,
        animeId: Int,
    ): AccountAnimeListStateEntry? {
        val languageCode = settingsStore.currentLanguageCode()
        val caches = ALL_LIST_IDS.map { listId ->
            accountStorage.getUserList(userId, listId, languageCode) ?: return null
        }
        if (caches.any { !it.isFresh(ANIME_LIST_STATE_TTL_MS) }) return null
        val listId = caches.firstOrNull { cache ->
            cache.entry.listId != FAVORITES_LIST_ID && cache.items.any { it.animeId == animeId }
        }?.entry?.listId
        val isFavorite = caches.firstOrNull { it.entry.listId == FAVORITES_LIST_ID }
            ?.items
            ?.any { it.animeId == animeId } == true
        val entry = AccountAnimeListStateEntry(
            userId = userId,
            animeId = animeId,
            listId = listId,
            isFavorite = isFavorite,
            cachedAt = caches.minOf { it.entry.cachedAt },
        )
        accountStorage.saveAnimeListState(entry)
        return entry
    }

    override suspend fun setAnimeList(animeId: Int, list: UserAnimeList) =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            api.setAnimeList(animeId, list.id)
            updateCachedListState(userId, animeId, listId = list.id, updateList = true)
            invalidateUserLists(userId)
            accountStorage.invalidateListStats(animeId)
        }

    override suspend fun removeAnimeList(animeId: Int) = withContext(Dispatchers.IO) {
        val userId = settingsStore.currentUserId()
        api.removeAnimeList(animeId)
        updateCachedListState(userId, animeId, listId = null, updateList = true)
        invalidateUserLists(userId)
        accountStorage.invalidateListStats(animeId)
    }

    override suspend fun setFavorite(animeId: Int, favorite: Boolean) =
        withContext(Dispatchers.IO) {
            val userId = settingsStore.currentUserId()
            if (favorite) {
                api.setFavorite(animeId)
            } else {
                api.removeFavorite(animeId)
            }
            updateCachedListState(userId, animeId, isFavorite = favorite)
            invalidateUserLists(userId)
        }

    private suspend fun getUserList(
        userId: Int,
        listId: Int,
        forceRefresh: Boolean,
    ): List<UserAnimeListItem> {
        val languageCode = settingsStore.currentLanguageCode()
        return offlineFirstCache(
            forceRefresh = forceRefresh,
            read = { accountStorage.getUserList(userId, listId, languageCode) },
            isFresh = { it.isFresh(ACCOUNT_SHORT_TTL_MS) },
            toDomain = { it.toUserListItems() },
            fetchAndSave = { fetchUserList(userId, listId, languageCode) },
        )
    }

    private suspend fun fetchUserList(
        userId: Int,
        listId: Int,
        languageCode: String,
    ): AccountUserListCache {
        val cache = rethrowHiddenLists(userId) { api.getUserList(userId, listId) }.toUserListCache(
            userId = userId,
            listId = listId,
            language = languageCode,
            cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
        )
        accountStorage.saveUserList(cache)
        return cache
    }

    private suspend fun fetchAllUserLists(
        userId: Int,
        languageCode: String,
    ): List<AccountUserListCache> {
        val response = rethrowHiddenLists(userId) { api.getAllUserLists(userId) }
        val cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val caches = ALL_LIST_IDS.map { listId ->
            response.filter { item ->
                if (listId == FAVORITES_LIST_ID) {
                    item.user?.list?.isFav == true
                } else {
                    item.user?.list?.list?.id == listId
                }
            }.toUserListCache(
                userId = userId,
                listId = listId,
                language = languageCode,
                cachedAt = cachedAt,
            )
        }
        // Сервер не отдаёт пустые списки пользователю, у которого они были: пустой набор поверх накопленного похож на сбой, и
        // принимать его нельзя (иначе принудительная синхронизация библиотеки удалила бы и локальные записи).
        if (caches.none { it.items.isNotEmpty() }) {
            val stored = ALL_LIST_IDS.sumOf { listId -> accountStorage.getUserList(userId, listId, languageCode)?.items?.size ?: 0 }
            if (stored >= SUSPICIOUS_EMPTY_LISTS_THRESHOLD) throw MirrorDataSkippedException()
        }
        accountStorage.saveUserLists(caches)
        return caches
    }

    private suspend fun fetchAnimeListState(userId: Int, animeId: Int): AccountAnimeListStateEntry {
        val state = api.getAnimeListState(animeId)
        val entry = state.toAnimeListStateEntry(
            userId = userId,
            animeId = animeId,
            cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
        )
        accountStorage.saveAnimeListState(entry)
        return entry
    }

    private suspend fun updateCachedListState(
        userId: Int,
        animeId: Int,
        listId: Int? = null,
        updateList: Boolean = false,
        isFavorite: Boolean? = null,
    ) {
        val cached = accountStorage.getAnimeListState(userId, animeId)
        accountStorage.saveAnimeListState(
            cached.toUpdatedAnimeListStateEntry(
                userId = userId,
                animeId = animeId,
                listId = listId,
                updateList = updateList,
                isFavorite = isFavorite,
                cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
            )
        )
    }

    private suspend fun invalidateUserLists(userId: Int) {
        if (userId > 0) {
            accountStorage.markUserListsStale(userId)
        }
    }

    /**
     * Скрытые списки сервер отдаёт как 401: `error_code` 2 «Доступ запрещён» (только друзьям / никому)
     * или 1 «необходимо авторизоваться» (только авторизованным). Сессию это не трогает — токен не
     * отзывается, — поэтому переводим в доменное «списки скрыты», а не в общую ошибку. Свои списки
     * от себя не скрыть: там 401 — настоящая ошибка авторизации, её не подменяем.
     */
    private suspend fun <T> rethrowHiddenLists(userId: Int, block: suspend () -> T): T =
        try {
            block()
        } catch (error: ClientRequestException) {
            val status = error.response.status
            val isAccessDenied = status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden
            if (isAccessDenied && userId != settingsStore.currentUserId()) {
                throw UserAnimeListsHiddenException()
            }
            throw error
        }
}
