package su.afk.yummy.tv.external.s3mirror

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import java.io.File

/**
 * Читает предрасчитанные снапшоты `/api/availability` из S3/CDN-зеркала (`availability/...`):
 * 1. Сначала проверяет единый файл онгоингов `availability/ongoing.json` (отдаётся с `Content-Encoding: gzip`, OkHttp распаковывает прозрачно; кэшируется на диске и в памяти с ETag + TTL).
 * 2. Если `malId` нет в онгоингах, запрашивает шард завершённого тайтла `availability/<malId % 100>/<malId>.json`.
 * 3. Также читает `availability/mirrors.json`.
 */
class S3AvailabilitySourceImpl(
    private val httpClient: S3MirrorHttpClient,
    private val cacheDir: File?,
    private val refreshTtlMs: Long = DEFAULT_REFRESH_TTL_MS,
    private val nowMs: () -> Long = System::currentTimeMillis,
) : StaticMirrorAvailabilitySource {

    private data class CachedOngoing(
        val loadedAtMs: Long,
        val etag: String?,
        val map: Map<Int, String>,
    )

    private data class CachedMirrors(
        val loadedAtMs: Long,
        val map: Map<String, List<String>>,
    )

    private val ongoingMutex = Mutex()
    private val mirrorsMutex = Mutex()

    @Volatile
    private var cachedOngoing: CachedOngoing? = null

    @Volatile
    private var cachedMirrors: CachedMirrors? = null

    override suspend fun fetchAvailabilityJson(malId: Int): String? {
        if (malId <= 0) return null
        val ongoingMap = loadOngoingMap()
        ongoingMap?.get(malId)?.let { return it }

        return httpClient.fetchText("availability/${shard(malId)}/$malId.json").getOrNull()
    }

    override suspend fun fetchMirrors(): Map<String, List<String>> {
        val now = nowMs()
        cachedMirrors?.takeIf { now - it.loadedAtMs < refreshTtlMs }?.let { return it.map }
        return mirrorsMutex.withLock {
            val lockedNow = nowMs()
            cachedMirrors?.takeIf { lockedNow - it.loadedAtMs < refreshTtlMs }?.let { return@withLock it.map }
            val raw = httpClient.fetchText(MIRRORS_PATH).getOrNull() ?: return@withLock cachedMirrors?.map.orEmpty()
            val parsed = parseMirrorsJson(raw) ?: return@withLock cachedMirrors?.map.orEmpty()
            cachedMirrors = CachedMirrors(lockedNow, parsed)
            parsed
        }
    }

    private suspend fun loadOngoingMap(): Map<Int, String>? {
        val now = nowMs()
        cachedOngoing?.takeIf { now - it.loadedAtMs < refreshTtlMs }?.let { return it.map }
        return ongoingMutex.withLock {
            val lockedNow = nowMs()
            val current = cachedOngoing
            if (current != null && lockedNow - current.loadedAtMs < refreshTtlMs) {
                return@withLock current.map
            }

            val diskEtag = current?.etag ?: readCachedEtag()
            val fetched = httpClient.fetchBytesConditional(ONGOING_PATH, ifNoneMatch = diskEtag).getOrNull()
            val rawBytes: ByteArray? = when (fetched) {
                is ConditionalBytesResult.Content -> {
                    writeCachedOngoing(fetched.bytes, fetched.etag)
                    fetched.bytes
                }
                ConditionalBytesResult.NotModified -> {
                    if (current != null) {
                        cachedOngoing = current.copy(loadedAtMs = lockedNow)
                        return@withLock current.map
                    }
                    readCachedOngoing()
                }
                null -> {
                    if (current != null) return@withLock current.map
                    readCachedOngoing()
                }
            }
            if (rawBytes == null) return@withLock null
            val parsed = withContext(Dispatchers.Default) { parseOngoingJson(rawBytes.toString(Charsets.UTF_8)) } ?: return@withLock null
            val newEtag = (fetched as? ConditionalBytesResult.Content)?.etag ?: diskEtag
            cachedOngoing = CachedOngoing(loadedAtMs = lockedNow, etag = newEtag, map = parsed)
            parsed
        }
    }

    private fun readCachedOngoing(): ByteArray? =
        cacheDir?.let { File(it, CACHE_FILE) }?.takeIf { it.isFile }?.let { runCatching { it.readBytes() }.getOrNull() }

    private fun readCachedEtag(): String? =
        cacheDir?.let { File(it, ETAG_FILE) }?.takeIf { it.isFile }?.let { runCatching { it.readText().trim() }.getOrNull() }?.ifEmpty { null }

    private fun writeCachedOngoing(bytes: ByteArray, etag: String?) {
        val dir = cacheDir ?: return
        runCatching {
            dir.mkdirs()
            val target = File(dir, CACHE_FILE)
            val tmp = File(dir, "$CACHE_FILE.tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            val etagFile = File(dir, ETAG_FILE)
            if (!etag.isNullOrBlank()) etagFile.writeText(etag) else etagFile.delete()
        }
    }

    internal companion object {
        private const val ONGOING_PATH = "availability/ongoing.json"
        private const val MIRRORS_PATH = "availability/mirrors.json"
        private const val CACHE_FILE = "availability-ongoing.json"
        private const val ETAG_FILE = "availability-ongoing.etag"
        private const val DEFAULT_REFRESH_TTL_MS = 15 * 60 * 1000L

        private fun shard(malId: Int): String = (malId % 100).toString().padStart(2, '0')

        fun parseOngoingJson(rawJson: String): Map<Int, String>? = runCatching {
            val root = JSONObject(rawJson)
            val out = HashMap<Int, String>(root.length())
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val malId = key.toIntOrNull() ?: continue
                val value = root.optJSONObject(key) ?: continue
                out[malId] = value.toString()
            }
            out
        }.getOrNull()

        fun parseMirrorsJson(rawJson: String): Map<String, List<String>>? = runCatching {
            val root = JSONObject(rawJson)
            val out = HashMap<String, List<String>>(root.length())
            val keys = root.keys()
            while (keys.hasNext()) {
                val sourceId = keys.next()
                val arr = root.optJSONArray(sourceId) ?: continue
                val hosts = buildList {
                    for (i in 0 until arr.length()) {
                        arr.optString(i, "").trim().trimEnd('/').takeIf { it.isNotEmpty() }?.let { add(it) }
                    }
                }
                if (hosts.isNotEmpty()) out[sourceId] = hosts
            }
            out
        }.getOrNull()
    }
}
