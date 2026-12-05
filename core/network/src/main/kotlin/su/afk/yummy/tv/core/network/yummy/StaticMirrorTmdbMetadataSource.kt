package su.afk.yummy.tv.core.network.yummy

/**
 * Опциональный источник статических JSON-снимков TMDB (`tmdb/<shard>/<malId>.json`) из S3/CDN-зеркала.
 * Реализуется модулем `:external:s3mirror`; если модуль отключён, набор источников в Hilt пуст.
 */
interface StaticMirrorTmdbMetadataSource {
    suspend fun fetchEpisodesJson(malId: Int): String?
}
