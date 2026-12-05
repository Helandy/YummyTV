package su.afk.yummy.tv.external.s3mirror

import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource

/**
 * Загружает статические JSON-снимки `/api/yani` (`catalog/...`) и `/episode-flags` (`tenrai/...`) из S3/CDN-зеркала.
 */
class S3YaniMirrorSourceImpl(
    private val httpClient: S3MirrorHttpClient,
) : StaticMirrorYaniMirrorSource {

    override suspend fun fetchMirrorJson(path: String): String? {
        val relative = resolveRelativePath(path) ?: return null
        return httpClient.fetchText(relative).getOrNull()
    }

    internal fun resolveRelativePath(mirrorPath: String): String? {
        val clean = mirrorPath.substringBefore('?').trimEnd('/')
        EPISODE_FLAGS_RE.matchEntire(clean)?.let { m ->
            val malId = m.groupValues[1].toLongOrNull() ?: return null
            return "tenrai/${shard(malId)}/$malId.json"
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
            if (clean == "/yani/anime/genres") return "anime/genres.json"
            if (clean == "/yani/anime/schedule") return "anime/schedule.json"

            ANIME_DETAILS_RE.matchEntire(clean)?.let { m ->
                val id = m.groupValues[1].toLongOrNull() ?: return null
                return "anime/details/${shard(id)}/$id.json"
            }
            ANIME_SUB_RE.matchEntire(clean)?.let { m ->
                val id = m.groupValues[1].toLongOrNull() ?: return null
                val kind = m.groupValues[2]
                return "anime/$kind/${shard(id)}/$id.json"
            }
            ANIME_GENRE_RE.matchEntire(clean)?.let { m ->
                return "anime/genres/${m.groupValues[1]}.json"
            }
            ANIME_STUDIO_RE.matchEntire(clean)?.let { m ->
                return "anime/studio/${m.groupValues[1]}.json"
            }
            DIRECTOR_RE.matchEntire(clean)?.let { m ->
                return "director/${m.groupValues[1]}.json"
            }
            return null
        }

        private fun shard(id: Long): String = (id % 100).toString().padStart(2, '0')
    }
}
