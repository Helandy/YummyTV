package su.afk.yummy.tv.external.s3mirror

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchHit
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchQuery
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.external.s3mirror.cache.S3ConditionalFileCache
import su.afk.yummy.tv.external.s3mirror.catalog.S3CatalogIndexParser
import su.afk.yummy.tv.external.s3mirror.catalog.S3CatalogQueryEngine

/**
 * Загружает компактный поисковый индекс `catalog/search-index.json` из S3/CDN-зеркала
 * (отдаётся с `Content-Encoding: gzip`, OkHttp распаковывает прозрачно),
 * кэширует его в памяти и на диске (с `ETag` + TTL) и выполняет фильтрацию/сортировку локально.
 */
class S3CatalogSearchSourceImpl(
    httpClient: S3MirrorHttpClient,
    cacheDirPath: String?,
    refreshTtlMs: Long = DEFAULT_REFRESH_TTL_MS,
    nowMs: () -> Long = ::currentEpochMillis,
) : StaticMirrorCatalogSearchSource {

    private val indexCache = S3ConditionalFileCache(
        httpClient = httpClient,
        remotePath = INDEX_PATH,
        cacheDirPath = cacheDirPath,
        cacheFileName = CACHE_FILE,
        refreshTtlMs = refreshTtlMs,
        nowMs = nowMs,
        parse = S3CatalogIndexParser::parse,
    )

    override val lastUpdatedAtSec: Long?
        get() = indexCache.lastModifiedSec

    override suspend fun search(query: StaticMirrorCatalogSearchQuery): List<StaticMirrorCatalogSearchHit>? {
        val entries = indexCache.get() ?: return null
        return withContext(Dispatchers.Default) {
            S3CatalogQueryEngine.filterAndSort(entries, query)
        }
    }

    private companion object {
        const val INDEX_PATH = "catalog/search-index.json"
        const val CACHE_FILE = "search-index.json"
        const val DEFAULT_REFRESH_TTL_MS = 6 * 60 * 60 * 1000L
    }
}
