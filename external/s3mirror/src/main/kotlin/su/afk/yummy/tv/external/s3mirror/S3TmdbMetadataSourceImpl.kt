package su.afk.yummy.tv.external.s3mirror

import su.afk.yummy.tv.core.network.yummy.StaticMirrorTmdbMetadataSource

/**
 * Загружает объединённый JSON метаданных TMDB (`tmdb/<shard>/<malId>.json`) из S3/CDN-зеркала.
 */
class S3TmdbMetadataSourceImpl(
    private val httpClient: S3MirrorHttpClient,
) : StaticMirrorTmdbMetadataSource {

    override suspend fun fetchEpisodesJson(malId: Int): String? {
        if (malId <= 0) return null
        return httpClient.fetchText("tmdb/${shardOf(malId)}/$malId.json").getOrNull()
    }
}
