package su.afk.yummy.tv.external.s3mirror.cache

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.external.s3mirror.ConditionalBytesResult
import su.afk.yummy.tv.external.s3mirror.S3MirrorHttpClient
import java.io.File

/**
 * Общий двухуровневый (память + диск) кэш для крупных JSON-снапшотов S3/CDN-зеркала
 * с поддержкой `If-None-Match` / `ETag`, TTL (устойчивым к откату системных часов) и
 * холодным чтением с диска без лишнего сетевого запроса, пока TTL не истёк.
 */
internal class S3ConditionalFileCache<T>(
    private val httpClient: S3MirrorHttpClient,
    private val remotePath: String,
    private val cacheDir: File?,
    private val cacheFileName: String,
    private val refreshTtlMs: Long,
    private val nowMs: () -> Long = System::currentTimeMillis,
    private val parse: (String) -> T?,
) {
    private data class MemoryEntry<T>(
        val loadedAtMs: Long,
        val etag: String?,
        val lastModifiedSec: Long?,
        val value: T,
    )

    private val mutex = Mutex()

    @Volatile
    private var memory: MemoryEntry<T>? = null

    val lastModifiedSec: Long?
        get() = memory?.lastModifiedSec

    suspend fun get(): T? {
        val now = nowMs()
        memory?.takeIf { isFresh(it.loadedAtMs, now) }?.let { return it.value }

        return mutex.withLock {
            val lockedNow = nowMs()
            val current = memory
            if (current != null && isFresh(current.loadedAtMs, lockedNow)) {
                return@withLock current.value
            }

            // Холодный старт: если дисковый кэш ещё в пределах TTL, читаем локально без сетевого запроса.
            if (current == null) {
                val diskCheckedAt = readCheckedAtMs()
                if (diskCheckedAt != null && isFresh(diskCheckedAt, lockedNow)) {
                    val diskBytes = readCachedBytes()
                    if (diskBytes != null) {
                        val parsed = decode(diskBytes)
                        if (parsed != null) {
                            memory = MemoryEntry(
                                loadedAtMs = diskCheckedAt,
                                etag = readCachedEtag(),
                                lastModifiedSec = null,
                                value = parsed,
                            )
                            return@withLock parsed
                        }
                    }
                }
            }

            val diskEtag = current?.etag ?: readCachedEtag()
            val fetched = httpClient.fetchBytesConditional(remotePath, ifNoneMatch = diskEtag).getOrNull()
            val rawBytes: ByteArray? = when (fetched) {
                is ConditionalBytesResult.Content -> {
                    writeCached(fetched.bytes, fetched.etag, lockedNow)
                    fetched.bytes
                }

                ConditionalBytesResult.NotModified -> {
                    writeCheckedAtMs(lockedNow)
                    if (current != null) {
                        memory = current.copy(loadedAtMs = lockedNow)
                        return@withLock current.value
                    }
                    readCachedBytes()
                }

                null -> {
                    if (current != null) return@withLock current.value
                    readCachedBytes()
                }
            }
            if (rawBytes == null) return@withLock null
            val parsed = decode(rawBytes) ?: return@withLock null
            val content = fetched as? ConditionalBytesResult.Content
            memory = MemoryEntry(
                loadedAtMs = lockedNow,
                etag = content?.etag ?: diskEtag,
                lastModifiedSec = content?.lastModifiedSec ?: current?.lastModifiedSec,
                value = parsed,
            )
            parsed
        }
    }

    private fun isFresh(loadedAtMs: Long, now: Long): Boolean =
        (now - loadedAtMs) in 0L until refreshTtlMs

    private suspend fun decode(bytes: ByteArray): T? = withContext(Dispatchers.Default) {
        runCatching { parse(bytes.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private fun dataFile(): File? = cacheDir?.let { File(it, cacheFileName) }
    private fun etagFile(): File? = cacheDir?.let { File(it, "$cacheFileName.etag") }
    private fun checkedAtFile(): File? = cacheDir?.let { File(it, "$cacheFileName.checked") }

    private fun readCachedBytes(): ByteArray? =
        dataFile()?.takeIf { it.isFile }?.let { runCatching { it.readBytes() }.getOrNull() }

    private fun readCachedEtag(): String? =
        etagFile()?.takeIf { it.isFile }?.let { runCatching { it.readText().trim() }.getOrNull() }?.ifEmpty { null }

    private fun readCheckedAtMs(): Long? =
        checkedAtFile()?.takeIf { it.isFile }?.let { runCatching { it.readText().trim().toLongOrNull() }.getOrNull() }

    private fun writeCheckedAtMs(timestampMs: Long) {
        val dir = cacheDir ?: return
        runCatching {
            dir.mkdirs()
            checkedAtFile()?.writeText(timestampMs.toString())
        }.getOrNull()
    }

    private fun writeCached(bytes: ByteArray, etag: String?, checkedAtMs: Long) {
        val dir = cacheDir ?: return
        runCatching {
            dir.mkdirs()
            val target = File(dir, cacheFileName)
            val tmp = File(dir, "$cacheFileName.tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            etagFile()?.let { file ->
                if (!etag.isNullOrBlank()) file.writeText(etag) else file.delete()
            }
            checkedAtFile()?.writeText(checkedAtMs.toString())
        }.getOrNull()
    }
}
