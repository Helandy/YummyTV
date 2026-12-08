package su.afk.yummy.tv.data.details.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.model.anime.AnimeTrailer
import su.afk.yummy.tv.core.network.yani.MirrorDataSkippedException
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.anime.AnimeTrailersCache
import su.afk.yummy.tv.core.storage.anime.isFresh
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.document.getOrFetchJson
import su.afk.yummy.tv.core.storage.offlinefirst.offlineFirstCache
import su.afk.yummy.tv.data.details.mapper.AnimeRelationCachePayload
import su.afk.yummy.tv.data.details.network.YaniAnimeApi
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeTrailersCache
import su.afk.yummy.tv.domain.anime.model.AnimeRelation
import su.afk.yummy.tv.domain.anime.model.AnimeRelationKind
import su.afk.yummy.tv.domain.anime.model.AnimeRelationReference
import su.afk.yummy.tv.domain.anime.model.StudioUrlUnavailableException
import su.afk.yummy.tv.domain.anime.repository.AnimeTrailersRelationsRepository
import javax.inject.Inject
import javax.inject.Singleton
import su.afk.yummy.tv.data.details.storage.mapper.toAnimeTrailers as toStoredAnimeTrailers

private const val ANIME_PUBLIC_EXTRAS_TTL_MS = 6 * 60 * 60 * 1000L
private const val ANIME_RELATION_TTL_MS = 24 * 60 * 60 * 1000L

@Singleton
internal class YaniAnimeTrailersRelationsRepository @Inject constructor(
    private val api: YaniAnimeApi,
    private val animeStorage: AnimeStorage,
    private val settingsStore: YaniAccountSettingsStore,
    private val documentCache: DocumentCacheStorage,
) : AnimeTrailersRelationsRepository {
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

    override suspend fun getAnimeRelation(reference: AnimeRelationReference): AnimeRelation =
        withContext(Dispatchers.IO) {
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
                anime = api.getRelatedAnime(reference.kind, director.id ?: reference.id).response,
            )
        }

        AnimeRelationKind.GENRE -> {
            val genre = api.getGenre(reference.id).response
            AnimeRelationCachePayload(
                genre = genre,
                anime = api.getRelatedAnime(reference.kind, genre.id ?: reference.id).response,
            )
        }
    }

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
}
