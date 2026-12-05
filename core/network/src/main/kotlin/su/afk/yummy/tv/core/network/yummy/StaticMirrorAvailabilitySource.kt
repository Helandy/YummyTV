package su.afk.yummy.tv.core.network.yummy

/**
 * Опциональный источник предрасчитанных снапшотов `/api/availability` из статического S3/CDN-зеркала (`availability/...`).
 * Реализуется модулем `:external:s3mirror`; если модуль отключён, набор источников в Hilt пуст.
 */
interface StaticMirrorAvailabilitySource {
    suspend fun fetchAvailabilityJson(malId: Int): String?

    /** Базовые хосты зеркал по `sourceId` из `availability/mirrors.json`. */
    suspend fun fetchMirrors(): Map<String, List<String>> = emptyMap()
}
