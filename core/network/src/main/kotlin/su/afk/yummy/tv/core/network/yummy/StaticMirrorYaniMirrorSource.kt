package su.afk.yummy.tv.core.network.yummy

/**
 * Опциональный источник статических снимков `/api/yani` и `/episode-flags` из S3/CDN-зеркала (`catalog/...`, `tenrai/...`).
 * Реализуется модулем `:external:s3mirror`; если модуль отключён, набор источников в Hilt пуст.
 */
interface StaticMirrorYaniMirrorSource {
    val lastUpdatedAtSec: Long? get() = null

    suspend fun fetchMirrorJson(path: String): String?
}
