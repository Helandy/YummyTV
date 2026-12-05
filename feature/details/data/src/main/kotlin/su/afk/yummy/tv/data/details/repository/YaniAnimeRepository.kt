package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeRecommendation
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationReaction
import su.afk.yummy.tv.core.model.anime.AnimeRecommendationVote
import su.afk.yummy.tv.core.model.anime.AnimeTmdbImages
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.network.yani.MirrorDataSkippedException
import su.afk.yummy.tv.core.network.yani.withMirrorTrace
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.api.AccountSessionLock
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.preferences.settings.currentUserId
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.AnimeTrailersCache
import su.afk.yummy.tv.core.storage.anime.AnimeVideosCache
import su.afk.yummy.tv.core.storage.anime.isFresh
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.getOrFetchJson
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.data.details.dto.EpisodeFlagsBackupDto
import su.afk.yummy.tv.data.details.dto.YaniAnimeDetailsDto
import su.afk.yummy.tv.data.details.dto.YaniRecommendationItemDto
import su.afk.yummy.tv.data.details.dto.YaniRecommendationsDto
import su.afk.yummy.tv.data.details.dto.YummyEpisodesDto
import su.afk.yummy.tv.data.details.mapper.AnimeRelationCachePayload
import su.afk.yummy.tv.data.details.mapper.ExtraVideosCachePayload
import su.afk.yummy.tv.data.details.mapper.applyLanguage
import su.afk.yummy.tv.data.details.mapper.toAnimeDetails
import su.afk.yummy.tv.data.details.mapper.toAnimeEpisodeInfoByNumber
import su.afk.yummy.tv.data.details.mapper.toAnimeTmdbImages
import su.afk.yummy.tv.data.details.mapper.toEpisodeFlagsByNumber
import su.afk.yummy.tv.data.details.mapper.toEpisodeFlagsDocument
import su.afk.yummy.tv.data.details.mapper.toExtraVideosCachePayload
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.storage.mapper.toAccountUserRatingEntry
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeDetailsCache
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeRecommendationsCache
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeRecommendationsWithReactions
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeTrailersCache
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeVideosCache
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeWatchProgress
import su.afk.yummy.tv.data.details.utils.isFullyAired
import su.afk.yummy.tv.data.details.utils.isMinimal
import su.afk.yummy.tv.data.details.utils.withUserStateFrom
import su.afk.yummy.tv.domain.anime.model.AnimeRelation
import su.afk.yummy.tv.domain.anime.model.AnimeRelationKind
import su.afk.yummy.tv.domain.anime.model.AnimeRelationReference
import su.afk.yummy.tv.domain.anime.model.StudioUrlUnavailableException
import su.afk.yummy.tv.domain.anime.repository.AnimeRepository
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.anime.utils.dropDuplicateExtras
import su.afk.yummy.tv.domain.anime.utils.mergeExtraDubbings
import su.afk.yummy.tv.domain.anime.utils.retainBaseDubbings
import java.util.concurrent.ConcurrentHashMap
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeDetails as toStoredAnimeDetails
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeRecommendations as toStoredAnimeRecommendations
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeTrailers as toStoredAnimeTrailers
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeVideos as toStoredAnimeVideos

private const val ANIME_DETAILS_TTL_MS = 24 * 60 * 60 * 1000L
private const val ANIME_VIDEOS_TTL_MS = 5 * 60 * 1000L
private const val MIRROR_MINIMAL_DETAILS_TTL_MS = 10 * 60 * 1000L
private const val EXTRA_VIDEOS_TTL_MS = 5 * 60 * 1000L
private const val EXTRA_VIDEOS_TIMEOUT_MS = 8_000L
private const val EXTRA_VIDEOS_CACHE_NAMESPACE = "extra-videos"
private const val ANIME_PUBLIC_EXTRAS_TTL_MS = 6 * 60 * 60 * 1000L
private const val ANIME_RELATION_TTL_MS = 24 * 60 * 60 * 1000L
private const val ANIME_PERSONAL_RECOMMENDATIONS_TTL_MS = 5 * 60 * 1000L
private const val ANIME_RECOMMENDATIONS_CACHE_NAMESPACE = "anime-recommendations"

// v2: документ содержит кадры TMDB (previewUrl, stills). v3: у записей, чьи серии в TMDB идут сквозной нумерацией с другой
// записью, сервер больше не отдаёт чужие серии (раньше у 3-го сезона лежали кадры, названия и описания 1-го).
// v4: запрос нёс смещение серий предыдущих сезонов франшизы (?offset=), оно входило в ключ.
// v5: смещение считает сервер, ключ без него.
private const val ANIME_EPISODE_INFO_CACHE_NAMESPACE = "anime-episode-info-v5"
private const val ANIME_EPISODE_INFO_TTL_MS = 7 * 24 * 60 * 60 * 1000L

// v4: документ — только пометки (EpisodeFlagsBackupDto), независимо от источника.
private const val MAL_EPISODES_CACHE_NAMESPACE = "anime-mal-episodes-v4"
private const val ANIME_EPISODE_FLAGS_FINISHED_TTL_MS = 7 * 24 * 60 * 60 * 1000L
private const val ANIME_EPISODE_FLAGS_ONGOING_TTL_MS = 7 * 24 * 60 * 60 * 1000L

// Резерв с нашего API кэшируется недолго и отдельно: как только Tenrai оживёт, снова берутся его данные.
private const val MAL_EPISODES_BACKUP_CACHE_NAMESPACE = "anime-mal-episodes-backup-v1"
private const val ANIME_EPISODE_FLAGS_BACKUP_TTL_MS = 24 * 60 * 60 * 1000L

class YaniAnimeRepository(
    private val api: YaniAnimeApi,
    private val animeStorage: AnimeStorage,
    private val accountStorage: AccountStorage,
    private val settingsStore: YaniAccountSettingsStore,
    private val watchProgressStore: WatchProgressStorage,
    private val documentCache: DocumentCacheStorage,
    private val extraVideoRepositories: Set<@JvmSuppressWildcards ExtraVideoRepository> = emptySet(),
    private val episodeFlagsSources: Set<@JvmSuppressWildcards EpisodeFlagsSource> = emptySet(),
    private val staticMirrorTmdbSources: Set<@JvmSuppressWildcards StaticMirrorTmdbMetadataSource> = emptySet(),
    private val staticMirrorCatalogSources: Set<@JvmSuppressWildcards StaticMirrorYaniMirrorSource> = emptySet(),
) : AnimeRepository {

    private val malEpisodesLocks = ConcurrentHashMap<Int, Mutex>()
    private val detailsInFlight = ConcurrentHashMap<String, Deferred<AnimeDetails>>()
    private val videosInFlight = ConcurrentHashMap<String, Deferred<AnimeVideosCache>>()
    private val detailsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun getAnimeDetails(animeId: Int, forceRefresh: Boolean): AnimeDetails = withContext(Dispatchers.IO) {
        val languageCode = settingsStore.currentLanguageCode()
        val stored = animeStorage.getDetails(animeId, languageCode)
        if (!forceRefresh && stored?.isFresh(ANIME_DETAILS_TTL_MS) == true) {
            return@withContext stored.toStoredAnimeDetails()
        }

        runSuspendCatching {
            fetchDetailsShared(animeId, languageCode)
        }.getOrElse { error ->
            stored?.toStoredAnimeDetails()
                ?: throw error
        }
    }

    /**
     * Детали одного тайтла на холодном кэше просят одновременно экран, видео, кадры серий и превью, и каждый шёл бы
     * в сеть отдельным запросом. Загрузка общая: пока она идёт, остальные ждут её же результат. Она живёт в своём
     * скоупе, поэтому отмена одного ожидающего не обрывает запрос для остальных.
     */
    private suspend fun fetchDetailsShared(animeId: Int, languageCode: String): AnimeDetails {
        val key = "$animeId:$languageCode"
        val deferred = detailsInFlight.getOrCreateInFlight(key) {
            detailsScope.async { fetchDetailsFromNetwork(animeId, languageCode) }
        }
        return deferred.await()
    }

    override suspend fun getCachedAnimeDetails(animeId: Int): AnimeDetails? =
        withContext(Dispatchers.IO) {
            animeStorage.getDetails(animeId, settingsStore.currentLanguageCode())
                ?.toStoredAnimeDetails()
        }

    override suspend fun getAnimeVideos(animeId: Int): List<AnimeVideo> =
        withContext(Dispatchers.IO) {
            val languageCode = settingsStore.currentLanguageCode()
            withExtraVideos(animeId, allowNetwork = true) { loadBaseVideos(animeId, languageCode) }
        }

    override fun observeAnimeVideos(animeId: Int): Flow<List<AnimeVideo>> = flow {
        coroutineScope {
            val languageCode = settingsStore.currentLanguageCode()
            val extras = async { fetchExtraVideos(animeId, allowNetwork = true, forceExtras = false) }
            val base = loadBaseVideos(animeId, languageCode)
            emit(base)
            if (extraVideoRepositories.isNotEmpty()) {
                val merged = mergeExtraVideos(base, extras.await())
                if (merged.size != base.size) emit(merged)
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun loadBaseVideos(animeId: Int, languageCode: String): List<AnimeVideo> =
        offlineFirstCache(
            read = { animeStorage.getVideos(animeId, languageCode) },
            isFresh = { it.isFresh(ANIME_VIDEOS_TTL_MS) },
            toDomain = { it.toStoredAnimeVideos() },
            fetchAndSave = { fetchVideosFromNetwork(animeId, languageCode) },
        )

    override suspend fun refreshAnimeVideos(
        animeId: Int,
        extraSourceIds: Set<String>?,
    ): List<AnimeVideo> =
        withContext(Dispatchers.IO) {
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
                    isFresh = { it.isFresh(ANIME_VIDEOS_TTL_MS) },
                    toDomain = { it.toStoredAnimeVideos() },
                    fetchAndSave = { fetchVideosFromNetwork(animeId, languageCode) },
                )
            }
        }

    override suspend fun fetchAnimeVideos(animeId: Int): List<AnimeVideo> =
        withContext(Dispatchers.IO) {
            withExtraVideos(animeId, allowNetwork = true, forceExtras = true) {
                fetchVideosFromNetwork(animeId, settingsStore.currentLanguageCode()).toStoredAnimeVideos()
            }
        }

    override suspend fun getCachedAnimeVideos(animeId: Int): List<AnimeVideo>? =
        withContext(Dispatchers.IO) {
            val base = animeStorage.getVideos(animeId, settingsStore.currentLanguageCode())
                ?.toStoredAnimeVideos()
                ?: return@withContext null
            withExtraVideos(animeId, allowNetwork = false) { base }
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
                    if (repository.requiresMatchingDubbing) retainBaseDubbings(base, merged) else merged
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
            if (allowNetwork) getAnimeDetails(animeId) else getCachedAnimeDetails(animeId)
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

    override suspend fun getAnimeRecommendations(
        animeId: Int,
        fromAi: Boolean,
    ): List<AnimeRecommendation> =
        withContext(Dispatchers.IO) {
            val languageCode = settingsStore.currentLanguageCode()
            val stored = animeStorage.getRecommendations(animeId, languageCode, fromAi)
            runSuspendCatching {
                val userId = settingsStore.yaniUserId.first().coerceAtLeast(0)
                val response = documentCache.getOrFetchJson<YaniRecommendationsDto>(
                    cacheKey = recommendationCacheKey(
                        userId = userId,
                        language = languageCode,
                        animeId = animeId,
                        fromAi = fromAi,
                    ),
                    ttlMs = if (fromAi) {
                        ANIME_PUBLIC_EXTRAS_TTL_MS
                    } else {
                        ANIME_PERSONAL_RECOMMENDATIONS_TTL_MS
                    },
                    fetch = {
                        api.getAnimeRecommendations(animeId, fromAi).also { dto ->
                            // Пустой ответ не заменяет сохранённые рекомендации (в документ-кэш он тоже не попадает).
                            if (dto.response.isEmpty() && stored?.recommendations?.isNotEmpty() == true) {
                                throw MirrorDataSkippedException()
                            }
                            saveRecommendationsContent(
                                animeId = animeId,
                                languageCode = languageCode,
                                fromAi = fromAi,
                                response = dto.response,
                            )
                        }
                    },
                ).response
                response.toAnimeRecommendationsWithReactions(
                    animeId = animeId,
                    language = languageCode,
                    fromAi = fromAi,
                    cachedAt = System.currentTimeMillis(),
                )
            }.getOrElse { error ->
                stored?.toStoredAnimeRecommendations()
                    ?: emptyList()
            }
        }

    override suspend fun setAnimeRecommendationIgnored(animeId: Int, ignored: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            val response = if (ignored) {
                api.ignoreAnimeRecommendation(animeId)
            } else {
                api.restoreAnimeRecommendation(animeId)
            }
            response.response.also { updated ->
                if (updated) {
                    invalidateRecommendationCache()
                    // Единая точка правды для всех экранов: главная фильтрует ленту по этому набору.
                    settingsStore.setRecommendationHidden(animeId, ignored)
                }
            }
        }

    override suspend fun voteAnimeRecommendation(
        animeId: Int,
        similarAnimeId: Int,
        vote: AnimeRecommendationVote,
    ): AnimeRecommendationReaction = withContext(Dispatchers.IO) {
        val response = if (vote == AnimeRecommendationVote.NONE) {
            api.deleteAnimeRecommendationVote(animeId, similarAnimeId)
        } else {
            api.voteAnimeRecommendation(animeId, similarAnimeId, vote.apiValue)
        }.response
        invalidateRecommendationCache()
        AnimeRecommendationReaction(
            likes = response.likes,
            dislikes = response.dislikes,
            vote = AnimeRecommendationVote.fromApi(response.vote),
        )
    }

    override suspend fun getAnimeEpisodeInfo(animeId: Int): Map<String, AnimeEpisodeInfo> =
        withContext(Dispatchers.IO) {
            runSuspendCatching {
                loadYummyEpisodes(animeId)?.toAnimeEpisodeInfoByNumber().orEmpty()
            }.getOrElse {
                // Названия серий — необязательная надстройка: экран должен работать и без них.
                emptyMap()
            }
        }

    override suspend fun getAnimeTmdbImages(animeId: Int): AnimeTmdbImages =
        withContext(Dispatchers.IO) {
            runSuspendCatching {
                loadYummyEpisodes(animeId)?.toAnimeTmdbImages() ?: AnimeTmdbImages()
            }.getOrElse {
                // Картинки TMDB — необязательная надстройка: экран работает и со своими.
                AnimeTmdbImages()
            }
        }

    override suspend fun getAnimeEpisodeFrames(animeId: Int, forceRefresh: Boolean): AnimeEpisodeFrames =
        (if (forceRefresh) loadYummyEpisodes(animeId, forceRefresh = true)?.toAnimeTmdbImages() ?: AnimeTmdbImages() else getAnimeTmdbImages(animeId)).let {
            AnimeEpisodeFrames(
                tmdbStillUrls = it.firstEpisodeStillUrls,
                tmdbStillMirrorUrls = it.firstEpisodeStillMirrorUrls,
            )
        }

    /**
     * Один документ YummyTV API на тайтл: из него берутся и названия серий, и картинки TMDB. Смещение серий франшизы,
     * которую TMDB хранит сквозной нумерацией (3-й сезон «Монолога фармацевта» начинается с 37-й серии), сервер
     * считает сам, клиент его не присылает.
     */
    private suspend fun loadYummyEpisodes(animeId: Int, forceRefresh: Boolean = false): YummyEpisodesDto? {
        val details = getAnimeDetails(animeId)
        val malId = details.malId ?: return null
        val language = settingsStore.currentLanguageCode()
        return documentCache.getOrFetchJson<YummyEpisodesDto>(
            // Язык в ключе: смена языка интерфейса не должна показывать описания в старом
            cacheKey = "$ANIME_EPISODE_INFO_CACHE_NAMESPACE:$malId:$language",
            ttlMs = ANIME_EPISODE_INFO_TTL_MS,
            forceRefresh = forceRefresh,
            fetch = { fetchYummyEpisodes(malId, language) },
        )
    }

    private suspend fun fetchYummyEpisodes(malId: Int, language: String): YummyEpisodesDto {
        val staticSource = staticMirrorTmdbSources.firstOrNull()
            ?: return YummyEpisodesDto(malId = malId)
        return fetchFromStaticMirror(staticSource, malId, language)
            ?: YummyEpisodesDto(malId = malId)
    }

    private suspend fun fetchFromStaticMirror(
        source: StaticMirrorTmdbMetadataSource,
        malId: Int,
        language: String,
    ): YummyEpisodesDto? {
        val raw = source.fetchEpisodesJson(malId) ?: return null
        val dto = runCatching { staticMirrorJson.decodeFromString<YummyEpisodesDto>(raw) }.getOrNull() ?: return null
        return dto.applyLanguage(language)
    }

    override fun observeAnimeEpisodeFlags(animeId: Int): Flow<Map<String, EpisodeFlags>> = channelFlow {
        // Пометки — необязательная надстройка: экран должен работать и без них.
        val flags = loadEpisodeFlags(animeId) { firstPage -> send(firstPage) }
        send(flags.orEmpty())
    }

    /**
     * Пометки серий тайтла по MyAnimeList id. Пометки одного тайтла просит один и тот же
     * экран одновременно, поэтому загрузки одного тайтла идут по очереди — второй вызов уже читает кэш; разные тайтлы
     * друг друга не ждут (скорость запросов ограничивает сам источник). [onFirstPage] вызывается, только если этот вызов
     * сам качает длинный список с сети. Нет внешнего источника (модуль не подключён) или он не ответил — резерв на нашем API.
     */
    private suspend fun loadEpisodeFlags(
        animeId: Int,
        onFirstPage: suspend (Map<String, EpisodeFlags>) -> Unit = {},
    ): Map<String, EpisodeFlags>? =
        withContext(Dispatchers.IO) {
            runSuspendCatching {
                val details = getAnimeDetails(animeId)
                val malId = details.malId ?: return@withContext null
                // Статус в ключе: когда тайтл дошёл до последней серии, неполный кэш идущего не залёживается на полгода.
                val finished = details.episodes.isFullyAired()
                malEpisodesLocks.getOrPut(malId) { Mutex() }.withLock {
                    val source = episodeFlagsSources.firstOrNull() ?: return@withLock loadBackupFlags(malId)
                    try {
                        documentCache.getOrFetchJson<EpisodeFlagsBackupDto>(
                            cacheKey = "$MAL_EPISODES_CACHE_NAMESPACE:$malId:${if (finished) "finished" else "ongoing"}",
                            ttlMs = if (finished) ANIME_EPISODE_FLAGS_FINISHED_TTL_MS else ANIME_EPISODE_FLAGS_ONGOING_TTL_MS,
                            fetch = { source.getEpisodeFlags(malId, onFirstPage).toEpisodeFlagsDocument(malId) },
                        ).toEpisodeFlagsByNumber()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Источник не ответил (и свежего кэша нет): пометки берём из резерва на нашем API.
                        loadBackupFlags(malId)
                    }
                }
            }.getOrNull()
        }

    /** Пометки из копии на YummyTV API / S3-зеркале (без картинок серий). */
    private suspend fun loadBackupFlags(malId: Int): Map<String, EpisodeFlags> =
        documentCache.getOrFetchJson<EpisodeFlagsBackupDto>(
            cacheKey = "$MAL_EPISODES_BACKUP_CACHE_NAMESPACE:$malId",
            ttlMs = ANIME_EPISODE_FLAGS_BACKUP_TTL_MS,
            fetch = { fetchBackupFlags(malId) },
        ).toEpisodeFlagsByNumber()

    private suspend fun fetchBackupFlags(malId: Int): EpisodeFlagsBackupDto {
        val staticMirror = staticMirrorCatalogSources.firstOrNull()
            ?: error("Static mirror is not configured")
        return fetchBackupFlagsFromStaticMirror(staticMirror, malId)
            ?: error("Static mirror: для MAL $malId резерва флагов нет")
    }

    private suspend fun fetchBackupFlagsFromStaticMirror(
        source: StaticMirrorYaniMirrorSource,
        malId: Int,
    ): EpisodeFlagsBackupDto? {
        val raw = source.fetchMirrorJson("/episode-flags/$malId") ?: return null
        return runCatching { staticMirrorJson.decodeFromString<EpisodeFlagsBackupDto>(raw) }.getOrNull()
    }

    override suspend fun getAnimeTrailers(animeId: Int, forceRefresh: Boolean): List<AnimeTrailer> =
        withContext(Dispatchers.IO) {
            val languageCode = settingsStore.currentLanguageCode()
            offlineFirstCache(
                forceRefresh = forceRefresh,
                read = { animeStorage.getTrailers(animeId, languageCode) },
                isFresh = { it.isFresh(ANIME_PUBLIC_EXTRAS_TTL_MS) },
                toDomain = { it.toStoredAnimeTrailers() },
                fetchAndSave = { fetchTrailersFromNetwork(animeId, languageCode) },
                onMissing = { error -> if (forceRefresh) throw error else emptyList() },
            )
        }

    override suspend fun getAnimeRelation(
        reference: AnimeRelationReference,
    ): AnimeRelation = withContext(Dispatchers.IO) {
        val language = settingsStore.currentLanguageCode()
        val referenceKey = when (reference.kind) {
            AnimeRelationKind.STUDIO ->
                reference.url
                    ?.substringBefore('?')
                    ?.trimEnd('/')
                    ?.substringAfterLast('/')
                    ?.takeIf { it.isNotBlank() }
                    ?: throw StudioUrlUnavailableException()

            else -> reference.id.toString()
        }
        documentCache.getOrFetchJson<AnimeRelationCachePayload>(
            cacheKey = "anime-relation:$language:${reference.kind.name}:$referenceKey",
            ttlMs = ANIME_RELATION_TTL_MS,
            fetch = { fetchAnimeRelation(reference, referenceKey) },
        ).toDomain()
    }

    private suspend fun fetchAnimeRelation(
        reference: AnimeRelationReference,
        referenceKey: String,
    ): AnimeRelationCachePayload = when (reference.kind) {
        AnimeRelationKind.STUDIO -> {
            val studio = api.getStudio(referenceKey).response
            val id = studio.id ?: reference.id
            AnimeRelationCachePayload(
                studio = studio,
                anime = api.getRelatedAnime(reference.kind, id).response,
            )
        }

        AnimeRelationKind.DIRECTOR -> {
            val director = api.getDirector(reference.id).response
            AnimeRelationCachePayload(
                director = director,
                anime = api.getRelatedAnime(
                    reference.kind,
                    director.id ?: reference.id,
                ).response,
            )
        }

        AnimeRelationKind.GENRE -> {
            val genre = api.getGenre(reference.id).response
            AnimeRelationCachePayload(
                genre = genre,
                anime = api.getRelatedAnime(
                    reference.kind,
                    genre.id ?: reference.id,
                ).response,
            )
        }
    }

    override fun observeWatchProgress(animeId: Int): Flow<List<AnimeWatchProgress>> =
        watchProgressStore.observeByAnimeId(animeId)
            .map { entries -> entries.map { it.toAnimeWatchProgress() } }
            .distinctUntilChanged()

    private suspend fun fetchDetailsFromNetwork(
        animeId: Int,
        languageCode: String,
    ): AnimeDetails {
        val (rawDto, fromMirror) = withMirrorTrace { api.getAnimeDetails(animeId) }
        val dto = rawDto.applyLanguage(languageCode)
        val now = System.currentTimeMillis()
        // Минимальная карточка копии считается свежей недолго: скоро снова пробуем yani или копию уже с полными деталями.
        val cache = dto.toAnimeDetailsCache(language = languageCode, cachedAt = now)
        if (fromMirror && cache != null && cache.isMinimal()) {
            // Копия беднее сохранённого: оставляем полную карточку (вызывающий отдаёт её как при сетевой ошибке).
            val stored = animeStorage.getDetails(animeId, languageCode)
            if (stored != null && !stored.isMinimal()) throw MirrorDataSkippedException()
        }
        val cachedAt = if (fromMirror && cache?.isMinimal() == true) now - ANIME_DETAILS_TTL_MS + MIRROR_MINIMAL_DETAILS_TTL_MS else now
        // Если удалось сохранить в кэш — возвращаем результат через тот же cache->domain
        // маппер, что и при чтении из кэша, чтобы свежая загрузка не расходилась с ним.
        val result = cache?.let {
            val toSave = it.copy(entry = it.entry.copy(cachedAt = cachedAt))
            animeStorage.saveDetails(toSave)
            toSave.toStoredAnimeDetails()
        } ?: dto.toAnimeDetails()
        // У копии нет поля `user`: оценка пользователя из неё затёрла бы сохранённую.
        if (!fromMirror) saveUserRatingFromDetails(dto, animeId, now)
        return result
    }

    private suspend fun saveUserRatingFromDetails(
        dto: YaniAnimeDetailsDto,
        animeId: Int,
        cachedAt: Long,
    ) {
        val userId = settingsStore.yaniUserId.first()
        if (userId <= 0 || dto.response.animeId == null) return

        accountStorage.saveUserRating(
            dto.response.user?.rating?.toInt()?.takeIf { it in 1..10 }.toAccountUserRatingEntry(
                userId = userId,
                animeId = animeId,
                cachedAt = cachedAt,
            ),
        )
    }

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
                        cachedAt = System.currentTimeMillis(),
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

    private suspend fun saveRecommendationsContent(
        animeId: Int,
        languageCode: String,
        fromAi: Boolean,
        response: List<YaniRecommendationItemDto>,
    ) {
        val cache =
            response.toAnimeRecommendationsCache(
                animeId = animeId,
                language = languageCode,
                fromAi = fromAi,
                cachedAt = System.currentTimeMillis(),
            )
        animeStorage.saveRecommendations(cache)
    }

    private suspend fun invalidateRecommendationCache() {
        // Инвалидируем рекомендации только текущего пользователя (по всем anime), а не всех.
        val userId = settingsStore.yaniUserId.first().coerceAtLeast(0)
        documentCache.deleteByPrefix("user:$userId:$ANIME_RECOMMENDATIONS_CACHE_NAMESPACE:")
    }

    private fun extraVideosCacheKey(
        animeId: Int,
        repository: ExtraVideoRepository,
        language: String,
    ): String = "$EXTRA_VIDEOS_CACHE_NAMESPACE:$language:$animeId:${repository.sourceId}"

    private fun recommendationCacheKey(
        userId: Int,
        language: String,
        animeId: Int,
        fromAi: Boolean,
    ): String = recommendationCachePrefix(userId, language, animeId) + fromAi

    private fun recommendationCachePrefix(
        userId: Int,
        language: String,
        animeId: Int,
    ): String = "user:$userId:$ANIME_RECOMMENDATIONS_CACHE_NAMESPACE:$language:$animeId:"

    private suspend fun fetchTrailersFromNetwork(
        animeId: Int,
        languageCode: String,
    ): AnimeTrailersCache {
        val cache = api.getAnimeTrailers(animeId).response.toAnimeTrailersCache(
            animeId = animeId,
            language = languageCode,
            cachedAt = System.currentTimeMillis(),
        )
        // Пустой список не заменяет сохранённые трейлеры.
        if (cache.trailers.isEmpty() && animeStorage.getTrailers(animeId, languageCode)?.trailers?.isNotEmpty() == true) {
            throw MirrorDataSkippedException()
        }
        animeStorage.saveTrailers(cache)
        return cache
    }

    private companion object {
        val staticMirrorJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}
