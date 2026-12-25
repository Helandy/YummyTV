package su.afk.yummy.tv.external.s3mirror

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.external.s3mirror.cache.S3ConditionalFileCache

/**
 * Читает предрасчитанные снапшоты `/api/availability` из S3/CDN-зеркала (`availability/...`):
 * 1. Сначала проверяет единый файл онгоингов `availability/ongoing.json` (память + диск, `ETag` + TTL).
 * 2. Если `malId` нет в онгоингах, запрашивает шард завершённого тайтла `availability/<malId % 100>/<malId>.json`.
 * 3. Читает `availability/mirrors.json` через тот же условный дисковый кэш.
 */
class S3AvailabilitySourceImpl(
    private val httpClient: S3MirrorHttpClient,
    cacheDirPath: String?,
    refreshTtlMs: Long = DEFAULT_REFRESH_TTL_MS,
    nowMs: () -> Long = ::currentEpochMillis,
) : StaticMirrorAvailabilitySource {

    private val ongoingCache = S3ConditionalFileCache(
        httpClient = httpClient,
        remotePath = ONGOING_PATH,
        cacheDirPath = cacheDirPath,
        cacheFileName = ONGOING_CACHE_FILE,
        refreshTtlMs = refreshTtlMs,
        nowMs = nowMs,
        parse = ::parseOngoingJson,
    )

    private val mirrorsCache = S3ConditionalFileCache(
        httpClient = httpClient,
        remotePath = MIRRORS_PATH,
        cacheDirPath = cacheDirPath,
        cacheFileName = MIRRORS_CACHE_FILE,
        refreshTtlMs = refreshTtlMs,
        nowMs = nowMs,
        parse = ::parseMirrorsJson,
    )

    override suspend fun fetchAvailabilityJson(malId: Int): String? {
        if (malId <= 0) return null
        ongoingCache.get()?.get(malId)?.let { return it }
        return httpClient.fetchText("availability/${shardOf(malId)}/$malId.json").getOrNull()
    }

    override suspend fun fetchMirrors(): Map<String, List<String>> =
        mirrorsCache.get().orEmpty()

    internal companion object {
        private const val ONGOING_PATH = "availability/ongoing.json"
        private const val MIRRORS_PATH = "availability/mirrors.json"
        private const val ONGOING_CACHE_FILE = "availability-ongoing.json"
        private const val MIRRORS_CACHE_FILE = "availability-mirrors.json"
        private const val DEFAULT_REFRESH_TTL_MS = 6 * 60 * 60 * 1000L

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun parseOngoingJson(rawJson: String): Map<Int, String>? = runCatching {
            val root = json.parseToJsonElement(rawJson) as? JsonObject ?: return@runCatching null
            buildMap<Int, String>(root.size) {
                for ((key, value) in root) {
                    val malId = key.toIntOrNull() ?: continue
                    if (value is JsonObject) put(malId, value.toString())
                }
            }
        }.getOrNull()

        fun parseMirrorsJson(rawJson: String): Map<String, List<String>>? = runCatching {
            val root = json.parseToJsonElement(rawJson) as? JsonObject ?: return@runCatching null
            buildMap<String, List<String>>(root.size) {
                for ((sourceId, value) in root) {
                    val arr = value as? JsonArray ?: continue
                    val hosts = arr.mapNotNull { elem ->
                        (elem as? JsonPrimitive)?.contentOrNull?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
                    }
                    if (hosts.isNotEmpty()) put(sourceId, hosts)
                }
            }
        }.getOrNull()
    }
}
