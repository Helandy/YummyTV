package su.afk.yummy.tv.source.anime4k.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kApiException
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kEpisode
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kFile
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kLookup
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kStreams
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kTarget
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kTitle
import su.afk.yummy.tv.source.anime4k.domain.repository.Anime4kRepository
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import su.afk.yummy.tv.source.availability.domain.model.SourceAvailability
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase

/**
 * Читает наличие 4K-озвучек и прямые ссылки на видеофайлы из общего `availability` (статический S3-снапшот).
 * Если S3-зеркало не настроено, [findTitle] возвращает `null` без ошибок.
 */

internal class AvailabilityAnime4kRepository(private val findSourceAvailability: FindSourceAvailabilityUseCase) :
    Anime4kRepository {

    private data class StreamKey(
        val malId: Int,
        val episode: String,
        val team: String,
    )

    private val cacheMutex = Mutex()
    private val streamsCache = mutableMapOf<StreamKey, Anime4kStreams>()

    override suspend fun getTitle(lookup: Anime4kLookup): Anime4kTitle? {
        val source = findSourceAvailability(
            SOURCE_ID,
            AvailabilityLookup(
                title = lookup.title,
                otherTitles = lookup.otherTitles,
                malId = lookup.malId,
                year = lookup.year,
                type = lookup.type,
                episodes = lookup.episodes,
            ),
        ) ?: return null
        return indexAndMapTitle(lookup.malId, source)
    }

    override suspend fun getStreams(target: Anime4kTarget): Anime4kStreams {
        val key = StreamKey(target.malId, target.episode, target.team)
        cacheMutex.withLock { streamsCache[key] }?.let { return it }

        val source = findSourceAvailability(
            SOURCE_ID,
            AvailabilityLookup(
                malId = target.malId,
                title = "",
                otherTitles = emptyList(),
                year = null,
                type = null,
                episodes = null,
            ),
        ) ?: throw Anime4kApiException.NotFound()
        indexAndMapTitle(target.malId, source)
        return cacheMutex.withLock { streamsCache[key] } ?: throw Anime4kApiException.NotFound()
    }

    private suspend fun indexAndMapTitle(
        malId: Int,
        source: SourceAvailability,
    ): Anime4kTitle? {
        if (source.variants.isEmpty()) return null
        val referer = source.url
        val dubbingsByEpisode = LinkedHashMap<String, MutableList<String>>()
        val indexed = LinkedHashMap<StreamKey, Anime4kStreams>()
        var allPossible = true

        for (variant in source.variants) {
            val team = variant.title?.takeIf { it.isNotBlank() } ?: variant.key
            if (!variant.isPossible) allPossible = false
            for (ep in variant.episodes) {
                val epNumber = ep.label?.takeIf { it.isNotBlank() } ?: ep.number.toString()
                if (ep.files.isEmpty()) continue
                val files = ep.files.map { Anime4kFile(quality = it.quality, bitrate = 0, url = it.url) }
                indexed[StreamKey(malId, epNumber, team)] = Anime4kStreams(referer = referer, files = files)
                dubbingsByEpisode.getOrPut(epNumber) { mutableListOf() }.add(team)
            }
        }
        cacheMutex.withLock { streamsCache.putAll(indexed) }

        val episodes = dubbingsByEpisode.map { (number, teams) ->
            Anime4kEpisode(number = number, season = DEFAULT_SEASON, dubbings = teams.distinct())
        }
        if (episodes.isEmpty()) return null
        return Anime4kTitle(malId = malId, episodes = episodes, isPossible = allPossible)
    }

    private companion object {
        const val SOURCE_ID = "anime4k"
        const val DEFAULT_SEASON = "1"
    }
}
