package su.afk.yummy.tv.source.availability.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.source.availability.data.dto.AvailabilityResponseDto
import su.afk.yummy.tv.source.availability.data.mapper.AvailabilityMapper
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityAnswer
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import su.afk.yummy.tv.source.availability.domain.repository.AvailabilityRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Каждый балансер спрашивает наличие отдельно, а S3-снапшот содержит данные по всем источникам сразу, поэтому запросы
 * по одному тайтлу сливаются: первый читает статическое зеркало, остальные ждут его под замком и берут готовый ответ.
 * Если модуль `:external:s3mirror` отключён или URL не задан, возвращается пустой ответ без ошибок.
 */
@Singleton
internal class AvailabilityRepositoryImpl @Inject constructor(
    private val staticMirrorSources: Set<@JvmSuppressWildcards StaticMirrorAvailabilitySource>,
) : AvailabilityRepository {

    private data class Cached(val answer: AvailabilityAnswer, val fetchedAtMs: Long)

    private val cache = ConcurrentHashMap<String, Cached>()
    private val locks = ConcurrentHashMap<String, Mutex>()

    override suspend fun find(lookup: AvailabilityLookup): AvailabilityAnswer {
        val key = cacheKey(lookup)
        fresh(key)?.let { return it }
        return locks.getOrPut(key) { Mutex() }.withLock {
            fresh(key)?.let { return@withLock it }
            val answer = fetch(lookup)
            if (answer.failedSourceIds.isEmpty()) cache[key] = Cached(answer, System.currentTimeMillis())
            answer
        }
    }

    private suspend fun fetch(lookup: AvailabilityLookup): AvailabilityAnswer {
        val staticMirror = staticMirrorSources.firstOrNull() ?: return EMPTY_ANSWER
        val malId = lookup.malId?.takeIf { it > 0 } ?: return EMPTY_ANSWER
        return fetchFromStaticMirror(staticMirror, malId) ?: EMPTY_ANSWER
    }

    private suspend fun fetchFromStaticMirror(source: StaticMirrorAvailabilitySource, malId: Int): AvailabilityAnswer? {
        val raw = source.fetchAvailabilityJson(malId) ?: return null
        val dto = runCatching { YaniApiJson.decodeFromString<AvailabilityResponseDto>(raw) }.getOrNull() ?: return null
        val answer = AvailabilityMapper.toAnswer(dto)
        val needsAnimebesstMirrors = answer.sources.any { it.sourceId == ANIMEBESST_SOURCE_ID && it.mirrors.isEmpty() && it.key.isNotBlank() }
        if (!needsAnimebesstMirrors) return answer
        val mirrorsBySource = source.fetchMirrors()
        val abHosts = mirrorsBySource[ANIMEBESST_SOURCE_ID].orEmpty()
        if (abHosts.isEmpty()) return answer
        return answer.copy(
            sources = answer.sources.map { src ->
                if (src.sourceId == ANIMEBESST_SOURCE_ID && src.mirrors.isEmpty() && src.key.isNotBlank()) {
                    src.copy(mirrors = abHosts.map { host -> "${host.trimEnd('/')}/anime1-online/${src.key}.html" })
                } else {
                    src
                }
            },
        )
    }

    private fun fresh(key: String): AvailabilityAnswer? =
        cache[key]?.takeIf { (System.currentTimeMillis() - it.fetchedAtMs) in 0L until TTL_MS }?.answer

    private fun cacheKey(lookup: AvailabilityLookup): String = lookup.malId?.let { "mal:$it" } ?: "title:${lookup.title}|${lookup.year}"

    private companion object {
        const val TTL_MS = 6 * 60 * 60 * 1000L
        const val ANIMEBESST_SOURCE_ID = "animebesst"
        val EMPTY_ANSWER = AvailabilityAnswer(sources = emptyList(), failedSourceIds = emptySet())
    }
}
