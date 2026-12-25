// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.data.player.repository

import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.common.player.ResolveProgress
import su.afk.yummy.tv.core.common.player.isExtraSourceUrl
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.feature.player.extractor.PlayerStreamExtractor

internal class DefaultPlayerStreamRepository(
    private val extractors: Set<PlayerStreamExtractor>,
) : PlayerStreamRepository {

    private val cacheLock = PlayerDataLock()
    private val resolveCache = LinkedHashMap<String, CachedStream>()

    override suspend fun resolve(request: PlayerStreamRequest): PlayerStreamResolveResult {
        val url = request.iframeUrl
        val extractor = extractors.firstOrNull { it.supports(url) }
            ?: return PlayerStreamResolveResult.Unsupported
        // Источники модулей (`source://`) сами решают, когда нужен новый доступ: ссылку в общий кэш не кладём.
        if (url.isExtraSourceUrl()) return extractWithProgress(extractor, request)

        val cacheKey = "$url|${request.autoQualityLabel}"
        if (!request.forceRefresh) {
            cachedStream(cacheKey)?.let { return it }
        }

        val result = extractWithProgress(extractor, request)
        if (result is PlayerStreamResolveResult.Stream) {
            rememberStream(cacheKey, result)
        }
        return result
    }

    /**
     * Экстракторы без собственных шагов (Rutube, Sibnet, VK, источники `source://`…) получают шаги от
     * сетевого плагина: он читает [ResolveProgress] из контекста корутины.
     */
    private suspend fun extractWithProgress(
        extractor: PlayerStreamExtractor,
        request: PlayerStreamRequest,
    ): PlayerStreamResolveResult =
        withContext(
            ResolveProgress(
                onStatus = request.onStatus,
                onDetail = request.onDetail,
                emitsSteps = !extractor.reportsOwnProgress,
            ),
        ) { extractor.extract(request) }

    // Ключ включает autoQualityLabel, поэтому удаляется весь набор записей источника.
    override fun invalidateResolveCache(iframeUrl: String) {
        val keyPrefix = "$iframeUrl|"
        cacheLock.withLock {
            resolveCache.keys.removeAll { it.startsWith(keyPrefix) }
        }
    }

    override fun releaseStreamSessions() {
        extractors.filter { it.releaseSession() }.forEach { extractor ->
            cacheLock.withLock {
                resolveCache.keys.removeAll { key -> extractor.supports(key.substringBeforeLast('|')) }
            }
        }
    }

    private fun cachedStream(key: String): PlayerStreamResolveResult.Stream? =
        cacheLock.withLock {
            val cached = resolveCache.remove(key) ?: return@withLock null
            if (currentEpochMillis() - cached.resolvedAt > RESOLVE_CACHE_TTL_MS) {
                null
            } else {
                resolveCache[key] = cached
                cached.stream
            }
        }

    private fun rememberStream(key: String, stream: PlayerStreamResolveResult.Stream) {
        cacheLock.withLock {
            resolveCache.remove(key)
            resolveCache[key] = CachedStream(stream, currentEpochMillis())
            while (resolveCache.size > RESOLVE_CACHE_MAX_ENTRIES) {
                val eldest = resolveCache.keys.firstOrNull() ?: break
                resolveCache.remove(eldest)
            }
        }
    }

    private data class CachedStream(
        val stream: PlayerStreamResolveResult.Stream,
        val resolvedAt: Long,
    )

    private companion object {
        // Ссылки на стримы подписанные и протухают, поэтому TTL короткий: достаточно,
        // чтобы не репарсить iframe при смене качества или повторном входе в плеер.
        const val RESOLVE_CACHE_TTL_MS = 3 * 60 * 1000L
        const val RESOLVE_CACHE_MAX_ENTRIES = 8
    }
}
