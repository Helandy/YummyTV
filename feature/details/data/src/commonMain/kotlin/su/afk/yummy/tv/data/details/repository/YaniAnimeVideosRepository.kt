package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.core.common.anime.isReleasedAnimeStatus
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.network.yani.withMirrorTrace
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.preferences.settings.currentUserId
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.AnimeVideosCache
import su.afk.yummy.tv.core.storage.anime.isFresh
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.getOrFetchJson
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.details.mapper.ExtraVideosCachePayload
import su.afk.yummy.tv.data.details.mapper.toExtraVideosCachePayload
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeVideosCache
import su.afk.yummy.tv.data.details.utils.InFlightRequests
import su.afk.yummy.tv.data.details.utils.isFullyAired
import su.afk.yummy.tv.data.details.utils.withUserStateFrom
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeVideosRepository
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.anime.utils.dropDuplicateExtras
import su.afk.yummy.tv.domain.anime.utils.dropDuplicatesInBase
import su.afk.yummy.tv.domain.anime.utils.mergeExtraDubbings
import su.afk.yummy.tv.domain.anime.utils.retainBaseDubbings
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeVideos as toStoredAnimeVideos

private const val ANIME_VIDEOS_ONGOING_AUTH_TTL_MS = 30 * 60 * 1000L
private const val ANIME_VIDEOS_ONGOING_GUEST_TTL_MS = 6 * 60 * 60 * 1000L
private const val ANIME_VIDEOS_RELEASED_AUTH_TTL_MS = 6 * 60 * 60 * 1000L
private const val ANIME_VIDEOS_RELEASED_GUEST_TTL_MS = 24 * 60 * 60 * 1000L
private const val EXTRA_VIDEOS_TTL_MS = 60 * 60 * 1000L
private const val EXTRA_VIDEOS_TIMEOUT_MS = 8_000L
private const val EXTRA_VIDEOS_CACHE_NAMESPACE = "extra-videos"

internal class YaniAnimeVideosRepository(
    private val api: YaniAnimeApi,
    private val animeStorage: AnimeStorage,
    private val settingsStore: YaniAccountSettingsStore,
    private val documentCache: DocumentCacheStorage,
    private val extraVideoRepositories: Set<ExtraVideoRepository>,
    private val detailsRepository: AnimeDetailsRepository,
    private val detailsScope: CoroutineScope,
) : AnimeVideosRepository {
    private val videosInFlight = InFlightRequests<String, AnimeVideosCache>()

    override suspend fun getAnimeVideos(
        animeId: Int,
        extraSourceIds: Set<String>?,
    ): List<AnimeVideo> = withContext(Dispatchers.IO) {
        val languageCode = settingsStore.currentLanguageCode()
        withExtraVideos(
            animeId = animeId,
            allowNetwork = true,
            extraSourceIds = extraSourceIds,
        ) { loadBaseVideos(animeId, languageCode) }
    }

    override fun observeAnimeVideos(animeId: Int): Flow<List<AnimeVideo>> =
        progressiveEpisodes(
            primary = { loadBaseVideos(animeId, settingsStore.currentLanguageCode()) },
            additional = { fetchExtraVideos(animeId, allowNetwork = true, forceExtras = false) },
            merge = ::mergeExtraVideos,
        ).flowOn(Dispatchers.IO)

    override suspend fun refreshAnimeVideos(
        animeId: Int,
        extraSourceIds: Set<String>?,
    ): List<AnimeVideo> = withContext(Dispatchers.IO) {
        val languageCode = settingsStore.currentLanguageCode()
        withExtraVideos(
            animeId = animeId,
            allowNetwork = true,
            forceExtras = true,
            extraSourceIds = extraSourceIds,
        ) {
            offlineFirstCache(
                forceRefresh = true,
                read = { animeStorage.getVideos(animeId, languageCode) },
                isFresh = { false },
                toDomain = { it.toStoredAnimeVideos() },
                fetchAndSave = { fetchVideosFromNetwork(animeId, languageCode) },
            )
        }
    }

    override suspend fun fetchAnimeVideos(animeId: Int): List<AnimeVideo> = withContext(Dispatchers.IO) {
        withExtraVideos(animeId, allowNetwork = true, forceExtras = true) {
            fetchVideosFromNetwork(animeId, settingsStore.currentLanguageCode()).toStoredAnimeVideos()
        }
    }

    override suspend fun getCachedAnimeVideos(animeId: Int): List<AnimeVideo>? = withContext(Dispatchers.IO) {
        val base = animeStorage.getVideos(animeId, settingsStore.currentLanguageCode())
            ?.toStoredAnimeVideos()
            ?: return@withContext null
        withExtraVideos(animeId, allowNetwork = false) { base }
    }

    private suspend fun loadBaseVideos(animeId: Int, languageCode: String): List<AnimeVideo> {
        val stored = animeStorage.getVideos(animeId, languageCode)
        if (stored != null && stored.isFresh(resolveVideosTtlMs(animeId))) {
            return stored.toStoredAnimeVideos()
        }
        return runSuspendCatching {
            fetchVideosFromNetwork(animeId, languageCode).toStoredAnimeVideos()
        }.getOrElse { error ->
            stored?.toStoredAnimeVideos() ?: throw error
        }
    }

    /**
     * Завершённые тайтлы почти не получают новых серий, поэтому их список видео кэшируется заметно
     * дольше онгоингов; для гостей (без серверного прогресса и подписок) TTL ещё шире.
     */
    private suspend fun resolveVideosTtlMs(animeId: Int): Long {
        val cachedDetails = runSuspendCatching { detailsRepository.getCachedAnimeDetails(animeId) }.getOrNull()
        val released = cachedDetails != null &&
            (cachedDetails.status.isReleasedAnimeStatus() || cachedDetails.episodes.isFullyAired())
        val signedIn = settingsStore.currentUserId() > 0
        return when {
            released && signedIn -> ANIME_VIDEOS_RELEASED_AUTH_TTL_MS
            released -> ANIME_VIDEOS_RELEASED_GUEST_TTL_MS
            signedIn -> ANIME_VIDEOS_ONGOING_AUTH_TTL_MS
            else -> ANIME_VIDEOS_ONGOING_GUEST_TTL_MS
        }
    }

    /**
     * Видео подключаемых модулей-источников. В кэш Yani не попадают: набор живёт только в памяти.
     * Сбой модуля не ломает основную выдачу. Модули опрашиваются одновременно друг с другом
     * и параллельно с основным запросом Yani; склейка с основной выдачей идёт после обоих.
     */
    private suspend fun withExtraVideos(
        animeId: Int,
        allowNetwork: Boolean,
        forceExtras: Boolean = false,
        extraSourceIds: Set<String>? = null,
        loadBase: suspend () -> List<AnimeVideo>,
    ): List<AnimeVideo> {
        val repositories = selectExtraRepositories(extraSourceIds)
        if (repositories.isEmpty()) return loadBase()
        val (base, fetched) = coroutineScope {
            val extras = async {
                fetchExtraVideos(
                    animeId = animeId,
                    allowNetwork = allowNetwork,
                    forceExtras = forceExtras,
                    repositories = repositories,
                )
            }
            val base = loadBase()
            base to extras.await()
        }
        return mergeExtraVideos(base, fetched)
    }

    private fun selectExtraRepositories(
        extraSourceIds: Set<String>?,
    ): Collection<ExtraVideoRepository> = when {
        extraSourceIds == null -> extraVideoRepositories
        extraSourceIds.isEmpty() -> emptyList()
        else -> extraVideoRepositories.filter { it.sourceId in extraSourceIds }
    }

    private fun mergeExtraVideos(
        base: List<AnimeVideo>,
        fetched: List<Pair<ExtraVideoRepository, List<AnimeVideo>>>,
    ): List<AnimeVideo> {
        // Стабильная сортировка: при равном приоритете порядок источников прежний.
        val extras = dropDuplicateExtras(
            fetched.sortedByDescending { (repository, _) -> repository.priority }
                .map { (repository, videos) ->
                    val merged = mergeExtraDubbings(base, videos)
                    val matched = if (repository.requiresMatchingDubbing) retainBaseDubbings(base, merged) else merged
                    if (repository.dropDuplicatesInBase) dropDuplicatesInBase(base, matched) else matched
                },
        )
        return if (extras.isEmpty()) base else base + extras
    }

    private suspend fun fetchExtraVideos(
        animeId: Int,
        allowNetwork: Boolean,
        forceExtras: Boolean,
        repositories: Collection<ExtraVideoRepository> = extraVideoRepositories,
    ): List<Pair<ExtraVideoRepository, List<AnimeVideo>>> {
        val details = runSuspendCatching {
            if (allowNetwork) {
                detailsRepository.getAnimeDetails(animeId, forceRefresh = false)
            } else {
                detailsRepository.getCachedAnimeDetails(animeId)
            }
        }.getOrNull() ?: return emptyList()
        return coroutineScope {
            repositories.map { repository ->
                async {
                    repository to runSuspendCatching {
                        withTimeoutOrNull(EXTRA_VIDEOS_TIMEOUT_MS) {
                            cachedExtraVideos(animeId, repository, details, forceRefresh = forceExtras)
                        }
                    }.getOrNull().orEmpty()
                }
            }.awaitAll()
        }
    }

    /**
     * Видео одного модуля через Room-кэш [EXTRA_VIDEOS_TTL_MS]: свежая запись отдаётся без сети.
     * Ошибка модуля не кэшируется (при ошибке отдаётся просроченная запись, если она есть),
     * поэтому сбой не залипает на время TTL; успешный пустой ответ кэшируется.
     */
    private suspend fun cachedExtraVideos(
        animeId: Int,
        repository: ExtraVideoRepository,
        details: AnimeDetails,
        forceRefresh: Boolean,
    ): List<AnimeVideo> = documentCache.getOrFetchJson<ExtraVideosCachePayload>(
        cacheKey = extraVideosCacheKey(animeId, repository, settingsStore.currentLanguageCode()) +
            repository.cacheKeySuffix(),
        ttlMs = EXTRA_VIDEOS_TTL_MS,
        forceRefresh = forceRefresh,
    ) {
        repository.videos(details).toExtraVideosCachePayload()
    }.toDomain()

    private fun extraVideosCacheKey(
        animeId: Int,
        repository: ExtraVideoRepository,
        language: String,
    ): String = "$EXTRA_VIDEOS_CACHE_NAMESPACE:$language:$animeId:${repository.sourceId}"

    /**
     * Список видео длинных тайтлов весит мегабайты, а просят его одновременно экран деталей, экран серий и
     * обновление после входа. Загрузка общая: пока она идёт, остальные ждут её же результат. Она живёт в своём
     * скоупе, поэтому отмена одного ожидающего не обрывает запрос для остальных.
     */
    private suspend fun fetchVideosFromNetwork(
        animeId: Int,
        languageCode: String,
    ): AnimeVideosCache {
        // Ответ зависит от авторизации (поле `subscribed`, серверный прогресс): запрос, начатый до входа или
        // выхода, чужому состоянию отдавать нельзя.
        val ownerId = settingsStore.currentUserId()
        val key = "$animeId:$languageCode:$ownerId"
        val deferred = videosInFlight.getOrCreateInFlight(key) {
            detailsScope.async {
                val (dto, fromMirror) = withMirrorTrace { api.getAnimeVideos(animeId) }
                // Маппинг тысяч видео — вычисления, а не IO: отдаём его пулу Default.
                val mapped = withContext(Dispatchers.Default) {
                    dto.response.toAnimeVideosCache(
                        animeId = animeId,
                        language = languageCode,
                        cachedAt = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                    )
                }
                // Копия не знает серверный прогресс и подписки: для тех же видео они остаются из сохранённого списка.
                AccountSessionLock.mutex.withLock {
                    if (settingsStore.currentUserId() != ownerId) return@withLock mapped
                    val cache = if (fromMirror) {
                        mapped.withUserStateFrom(animeStorage.getVideos(animeId, languageCode))
                    } else {
                        mapped
                    }
                    animeStorage.saveVideos(cache)
                    cache
                }
            }
        }
        return deferred.await()
    }
}
