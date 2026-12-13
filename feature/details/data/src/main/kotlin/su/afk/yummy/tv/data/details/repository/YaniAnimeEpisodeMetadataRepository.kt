package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeFrames
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeSubtitleTarget
import su.afk.yummy.tv.core.model.anime.AnimeTmdbImages
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.getOrFetchJson
import su.afk.yummy.tv.data.details.dto.EpisodeFlagsBackupDto
import su.afk.yummy.tv.data.details.dto.YummyEpisodesDto
import su.afk.yummy.tv.data.details.mapper.applyLanguage
import su.afk.yummy.tv.data.details.mapper.toAnimeEpisodeInfoByNumber
import su.afk.yummy.tv.data.details.mapper.toAnimeTmdbImages
import su.afk.yummy.tv.data.details.mapper.toEpisodeFlagsByNumber
import su.afk.yummy.tv.data.details.mapper.toEpisodeFlagsDocument
import su.afk.yummy.tv.data.details.utils.isFullyAired
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeEpisodeMetadataRepository
import su.afk.yummy.tv.domain.anime.repository.EpisodeFlagsSource
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

// v6: добавлен фолбэк на en для отсутствующих названий и описаний серий.
private const val ANIME_EPISODE_INFO_CACHE_NAMESPACE = "anime-episode-info-v6"
private const val ANIME_EPISODE_INFO_TTL_MS = 7 * 24 * 60 * 60 * 1000L

// v4: документ — только пометки (EpisodeFlagsBackupDto), независимо от источника.
private const val MAL_EPISODES_CACHE_NAMESPACE = "anime-mal-episodes-v4"
private const val ANIME_EPISODE_FLAGS_FINISHED_TTL_MS = 7 * 24 * 60 * 60 * 1000L
private const val ANIME_EPISODE_FLAGS_ONGOING_TTL_MS = 7 * 24 * 60 * 60 * 1000L

// Резерв с нашего API кэшируется недолго и отдельно: как только Tenrai оживёт, снова берутся его данные.
private const val MAL_EPISODES_BACKUP_CACHE_NAMESPACE = "anime-mal-episodes-backup-v1"
private const val ANIME_EPISODE_FLAGS_BACKUP_TTL_MS = 24 * 60 * 60 * 1000L

@Singleton
internal class YaniAnimeEpisodeMetadataRepository @Inject constructor(
    private val settingsStore: YaniAccountSettingsStore,
    private val documentCache: DocumentCacheStorage,
    private val episodeFlagsSources: Set<@JvmSuppressWildcards EpisodeFlagsSource>,
    private val staticMirrorTmdbSources: Set<@JvmSuppressWildcards StaticMirrorTmdbMetadataSource>,
    private val staticMirrorCatalogSources: Set<@JvmSuppressWildcards StaticMirrorYaniMirrorSource>,
    private val detailsRepository: AnimeDetailsRepository,
) : AnimeEpisodeMetadataRepository {
    private val malEpisodesLocks = ConcurrentHashMap<Int, Mutex>()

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

    override suspend fun getAnimeEpisodeFrames(animeId: Int, forceRefresh: Boolean): AnimeEpisodeFrames {
        val images = if (forceRefresh) {
            loadYummyEpisodes(animeId, forceRefresh = true)?.toAnimeTmdbImages() ?: AnimeTmdbImages()
        } else {
            getAnimeTmdbImages(animeId)
        }
        return AnimeEpisodeFrames(
            tmdbStillUrls = images.firstEpisodeStillUrls,
            tmdbStillMirrorUrls = images.firstEpisodeStillMirrorUrls,
        )
    }

    override fun observeAnimeEpisodeFlags(animeId: Int): Flow<Map<String, EpisodeFlags>> = channelFlow {
        // Пометки — необязательная надстройка: экран должен работать и без них.
        val flags = loadEpisodeFlags(animeId) { firstPage -> send(firstPage) }
        send(flags.orEmpty())
    }

    override suspend fun getAnimeSubtitleTarget(animeId: Int): AnimeSubtitleTarget? =
        withContext(Dispatchers.IO) {
            runSuspendCatching {
                val dto = loadYummyEpisodes(animeId) ?: return@runSuspendCatching null
                AnimeSubtitleTarget(
                    imdbId = dto.imdbId?.trim()?.takeIf { it.startsWith("tt") },
                    seasonNumber = dto.seasonNumber?.takeIf { it > 0 },
                    episodeOffset = (dto.episodeOffset ?: 0).coerceAtLeast(0),
                )
            }.getOrNull()
        }

    /**
     * Один документ YummyTV API на тайтл: из него берутся и названия серий, и картинки TMDB.
     */
    private suspend fun loadYummyEpisodes(animeId: Int, forceRefresh: Boolean = false): YummyEpisodesDto? {
        val details = detailsRepository.getAnimeDetails(animeId, forceRefresh = false)
        val malId = details.malId ?: return null
        val language = settingsStore.currentLanguageCode()
        return documentCache.getOrFetchJson<YummyEpisodesDto>(
            // Язык в ключе: смена языка интерфейса не должна показывать описания в старом.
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

    /**
     * Пометки серий тайтла по MyAnimeList id. Пометки одного тайтла просит один и тот же
     * экран одновременно, поэтому загрузки одного тайтла идут по очереди — второй вызов уже читает кэш.
     */
    private suspend fun loadEpisodeFlags(
        animeId: Int,
        onFirstPage: suspend (Map<String, EpisodeFlags>) -> Unit = {},
    ): Map<String, EpisodeFlags>? = withContext(Dispatchers.IO) {
        runSuspendCatching {
            val details = detailsRepository.getAnimeDetails(animeId, forceRefresh = false)
            val malId = details.malId ?: return@withContext null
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

    private companion object {
        val staticMirrorJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}
