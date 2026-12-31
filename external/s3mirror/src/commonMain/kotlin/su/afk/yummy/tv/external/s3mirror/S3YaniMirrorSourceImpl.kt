package su.afk.yummy.tv.external.s3mirror

import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource

/**
 * Загружает статические JSON-снимки `/api/yani` (`catalog/...`) и `/episode-flags` (`tenrai/...`) из S3/CDN-зеркала.
 */
class S3YaniMirrorSourceImpl(private val httpClient: S3MirrorHttpClient) : StaticMirrorYaniMirrorSource {

    override suspend fun fetchMirrorJson(path: String): String? {
        val relative = resolveRelativePath(path) ?: return null
        return httpClient.fetchText(relative).getOrNull()
    }

    internal fun resolveRelativePath(mirrorPath: String): String? {
        val clean = mirrorPath.substringBefore('?').trimEnd('/')
        EPISODE_FLAGS_RE.matchEntire(clean)?.let { m ->
            val malId = m.groupValues[1].toLongOrNull() ?: return null
            return "tenrai/${shardOf(malId)}/$malId.json"
        }
        val catalogRel = toRelativeCatalogPath(mirrorPath) ?: return null
        return "catalog/$catalogRel"
    }

    internal companion object {
        private val ANIME_DETAILS_RE = Regex("^/yani/anime/(\\d+)$")
        private val ANIME_SUB_RE = Regex("^/yani/anime/(\\d+)/(videos|recommendations|trailers)$")
        private val ANIME_GENRE_RE = Regex("^/yani/anime/genres/(\\d+)$")
        private val ANIME_STUDIO_RE = Regex("^/yani/anime/studio/([A-Za-z0-9_-]+)$")
        private val DIRECTOR_RE = Regex("^/yani/director/(\\d+)$")
        private val EPISODE_FLAGS_RE = Regex("^/episode-flags/(\\d+)$")

        fun toRelativeCatalogPath(mirrorPath: String): String? {
            val clean = mirrorPath.substringBefore('?').trimEnd('/')
            return when (clean) {
                "/yani/feed" -> "feed.json"
                "/yani/anime/genres" -> "anime/genres.json"
                "/yani/anime/schedule" -> "anime/schedule.json"
                else -> matchDynamicCatalogPath(clean)
            }
        }

        private fun matchDynamicCatalogPath(clean: String): String? =
            ANIME_DETAILS_RE.matchEntire(clean)?.groupValues?.get(1)?.toLongOrNull()
                ?.let { id -> "anime/details/${shardOf(id)}/$id.json" }
                ?: ANIME_SUB_RE.matchEntire(clean)?.let { m ->
                    m.groupValues[1].toLongOrNull()?.let { id -> "anime/${m.groupValues[2]}/${shardOf(id)}/$id.json" }
                }
                ?: ANIME_GENRE_RE.matchEntire(clean)?.let { m -> "anime/genres/${m.groupValues[1]}.json" }
                ?: ANIME_STUDIO_RE.matchEntire(clean)?.let { m -> "anime/studio/${m.groupValues[1]}.json" }
                ?: DIRECTOR_RE.matchEntire(clean)?.let { m -> "director/${m.groupValues[1]}.json" }
    }
}
